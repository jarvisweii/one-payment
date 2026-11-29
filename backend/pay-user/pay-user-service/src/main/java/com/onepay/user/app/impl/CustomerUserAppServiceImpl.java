package com.onepay.user.app.impl;

import com.onepay.common.page.PageResult;
import com.onepay.user.app.CustomerUserAppService;
import com.onepay.user.app.converter.CustomerUserCmdConverter;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.service.CustomerUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 普通用户应用服务实现（app 层编排）：事务边界、Cmd → Do 转换（converter）、
 * 领域服务委托。业务规则全部在领域服务中。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserAppServiceImpl implements CustomerUserAppService {

    private final CustomerUserService customerUserService;
    private final CustomerUserCmdConverter cmdConverter;

    @Override
    public PageResult<CustomerUserDo> page(CustomerUserPageQuery query) {
        return customerUserService.page(query.page(), query.size(),
                new com.onepay.user.domain.repository.CustomerUserPageQuery(
                        query.username(), query.name(), query.status(), query.merchantNo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo create(CustomerUserCreateCmd cmd) {
        return customerUserService.register(cmdConverter.toDo(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo update(CustomerUserUpdateCmd cmd) {
        return customerUserService.update(cmdConverter.toDo(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo toggleStatus(Integer userNo) {
        CustomerUserDo target = new CustomerUserDo();
        target.setUserNo(userNo);
        return customerUserService.toggleStatus(target);
    }
}

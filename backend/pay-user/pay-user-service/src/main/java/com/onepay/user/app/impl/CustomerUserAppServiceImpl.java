package com.onepay.user.app.impl;

import com.onepay.user.app.CustomerUserAppService;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.CustomerUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 普通用户应用服务实现（app 层编排）：事务边界，业务实现委托领域服务
 * {@link CustomerUserService}；出参为领域对象 Do，前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserAppServiceImpl implements CustomerUserAppService {

    private final CustomerUserService customerUserService;

    @Override
    public PageResult<CustomerUserDo> page(CustomerUserPageQuery query) {
        return customerUserService.page(query.page(), query.size(),
                new com.onepay.user.domain.repository.CustomerUserPageQuery(
                        query.username(), query.name(), query.status(), query.merchantNo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo create(CustomerUserCreateCmd cmd) {
        return customerUserService.create(cmd.username(), cmd.name(), cmd.phone(),
                cmd.email(), cmd.merchantNo(), cmd.remark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo update(CustomerUserUpdateCmd cmd) {
        return customerUserService.update(cmd.userNo(), cmd.name(), cmd.phone(),
                cmd.email(), cmd.remark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo toggleStatus(Integer userNo) {
        return customerUserService.toggleStatus(userNo);
    }
}

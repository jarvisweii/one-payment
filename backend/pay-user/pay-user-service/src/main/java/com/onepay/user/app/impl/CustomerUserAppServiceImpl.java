package com.onepay.user.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.CustomerUserAppService;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.repository.PageResult;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 普通用户应用服务实现（app 层编排）：事务、user_no 生成，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link CustomerUserDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserAppServiceImpl implements CustomerUserAppService {

    private final CustomerUserRepository customerUserRepository;

    @Override
    public PageResult<CustomerUserDo> page(CustomerUserPageQuery query) {
        return customerUserRepository.page(query.page(), query.size(),
                new com.onepay.user.domain.repository.CustomerUserPageQuery(query.username(), query.name(), query.status(), query.merchantNo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo create(CustomerUserCreateCmd cmd) {
        CustomerUserDo customerUser = CustomerUserDo.create(generateUserNo(),
                cmd.username(), cmd.name(), cmd.phone(),
                cmd.email(), cmd.merchantNo(), cmd.remark());
        customerUserRepository.save(customerUser);
        return customerUser;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo update(CustomerUserUpdateCmd cmd) {
        CustomerUserDo customerUser = requireUser(cmd.userNo());
        customerUser.edit(cmd.name(), cmd.phone(), cmd.email(), cmd.remark());
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserDo toggleStatus(Integer userNo) {
        CustomerUserDo customerUser = requireUser(userNo);
        customerUser.toggleStatus();
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    private CustomerUserDo requireUser(Integer userNo) {
        return customerUserRepository.findByUserNo(userNo)
                .orElseThrow(() -> new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));
    }

    /**
     * 用户编号：纯数字随机数（1..999999999，int 安全，语义同 t_merchant.merchant_no），撞库则重新生成。
     */
    private Integer generateUserNo() {
        while (true) {
            int userNo = ThreadLocalRandom.current().nextInt(1_000_000_000);
            if (customerUserRepository.findByUserNo(userNo).isEmpty()) {
                return userNo;
            }
        }
    }
}

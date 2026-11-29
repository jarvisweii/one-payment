package com.onepay.user.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.service.CustomerUserService;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 普通用户领域服务实现：承载业务规则（字段校验、默认值、编号生成、状态迁移）与读写编排。
 * <p>本类是 domain 层唯一的 Spring 豁免点之一（@Service 注册、注入领域仓储接口）。</p>
 */
@Service
@RequiredArgsConstructor
public class CustomerUserServiceImpl implements CustomerUserService {

    private final CustomerUserRepository customerUserRepository;

    @Override
    public CustomerUserDo register(CustomerUserDo customerUser) {
        if (customerUser.getUsername() == null || customerUser.getUsername().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户名不能为空");
        }
        validateName(customerUser.getName());
        if (customerUser.getMerchantNo() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "所属商户编号不能为空");
        }
        customerUser.setUserNo(generateUserNo());
        customerUser.setPhone(customerUser.getPhone() == null ? "" : customerUser.getPhone());
        customerUser.setEmail(customerUser.getEmail() == null ? "" : customerUser.getEmail());
        customerUser.setRemark(customerUser.getRemark() == null ? "" : customerUser.getRemark());
        customerUser.setStatus(CustomerUserStatus.NORMAL);
        customerUserRepository.save(customerUser);
        return customerUser;
    }

    @Override
    public CustomerUserDo update(CustomerUserDo input) {
        CustomerUserDo customerUser = requireByUserNo(input.getUserNo());
        validateName(input.getName());
        customerUser.setName(input.getName());
        customerUser.setPhone(input.getPhone() == null ? "" : input.getPhone());
        customerUser.setEmail(input.getEmail() == null ? "" : input.getEmail());
        customerUser.setRemark(input.getRemark() == null ? "" : input.getRemark());
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    @Override
    public CustomerUserDo toggleStatus(CustomerUserDo input) {
        CustomerUserDo customerUser = requireByUserNo(input.getUserNo());
        customerUser.setStatus(customerUser.getStatus() == CustomerUserStatus.NORMAL
                ? CustomerUserStatus.FROZEN : CustomerUserStatus.NORMAL);
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    @Override
    public CustomerUserDo requireByUserNo(Integer userNo) {
        return customerUserRepository.findByUserNo(userNo)
                .orElseThrow(() -> new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));
    }

    @Override
    public PageResult<CustomerUserDo> page(int page, int size, CustomerUserPageQuery query) {
        return customerUserRepository.page(page, size, query);
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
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

package com.onepay.user.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.CustomerUserService;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 普通用户领域服务实现：注入领域仓储接口，编排编号生成与落库。
 * <p>本类是 domain 层唯一的 Spring 豁免点之一（@Service 注册、注入领域仓储接口）。</p>
 */
@Service
@RequiredArgsConstructor
public class CustomerUserServiceImpl implements CustomerUserService {

    private final CustomerUserRepository customerUserRepository;

    @Override
    public CustomerUserDo register(CustomerUserDo customerUser) {
        customerUser.assignUserNo(generateUserNo());
        customerUserRepository.save(customerUser);
        return customerUser;
    }

    @Override
    public CustomerUserDo update(CustomerUserDo customerUser) {
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    @Override
    public CustomerUserDo toggleStatus(CustomerUserDo customerUser) {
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

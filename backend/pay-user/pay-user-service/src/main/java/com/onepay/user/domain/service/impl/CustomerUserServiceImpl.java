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
 * 普通用户领域服务：承载业务实现（userNo 生成与撞库重试、定位、仓储编排），
 * app 层经本服务操作普通用户聚合，不直接依赖仓储。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserServiceImpl implements CustomerUserService {

    private final CustomerUserRepository customerUserRepository;

    /**
     * 新增普通用户：生成 userNo（撞库重试）→ 领域工厂校验 → 落库。
     */
    public CustomerUserDo create(String username, String name, String phone, String email,
                                 Integer merchantNo, String remark) {
        CustomerUserDo customerUser = CustomerUserDo.create(generateUserNo(),
                username, name, phone, email, merchantNo, remark);
        customerUserRepository.save(customerUser);
        return customerUser;
    }

    /**
     * 编辑普通用户：定位 → 领域行为校验 → 同步落库。
     */
    public CustomerUserDo update(Integer userNo, String name, String phone, String email, String remark) {
        CustomerUserDo customerUser = requireByUserNo(userNo);
        customerUser.edit(name, phone, email, remark);
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    /**
     * 正常 / 冻结切换。
     */
    public CustomerUserDo toggleStatus(Integer userNo) {
        CustomerUserDo customerUser = requireByUserNo(userNo);
        customerUser.toggleStatus();
        customerUserRepository.update(customerUser);
        return customerUser;
    }

    /**
     * 按用户编号加载普通用户（不存在抛 7101）。
     */
    public CustomerUserDo requireByUserNo(Integer userNo) {
        return customerUserRepository.findByUserNo(userNo)
                .orElseThrow(() -> new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));
    }

    /**
     * 分页查询普通用户（过滤 / 排序细节由仓储承载）。
     */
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

package com.onepay.user.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.Page;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.adapter.vo.CustomerUserVo;
import com.onepay.user.app.CustomerUserService;
import com.onepay.user.app.converter.CustomerUserVoConverter;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 普通用户服务实现（app 层编排）：事务、user_no 生成、出参组装，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link CustomerUserDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserServiceImpl implements CustomerUserService {

    private final CustomerUserRepository customerUserRepository;
    private final CustomerUserVoConverter dtoConverter;

    @Override
    public Page<CustomerUserVo> page(CustomerUserPageQueryDto request) {
        var query = new CustomerUserPageQuery(
                request.getUsername(),
                request.getName(),
                request.getStatus(),
                request.getMerchantNo());
        var result = customerUserRepository.page(request.getPage(), request.getSize(), query);
        List<CustomerUserVo> list = result.records().stream()
                .map(dtoConverter::toVo)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.total(), list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserVo create(CustomerUserCreateReqDto request) {
        CustomerUserDo customerUser = CustomerUserDo.create(generateUserNo(),
                request.getUsername(), request.getName(), request.getPhone(),
                request.getEmail(), request.getMerchantNo(), request.getRemark());
        customerUserRepository.save(customerUser);
        return dtoConverter.toVo(customerUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserVo update(Integer userNo, CustomerUserUpdateReqDto request) {
        CustomerUserDo customerUser = requireUser(userNo);
        customerUser.edit(request.getName(), request.getPhone(), request.getEmail(), request.getRemark());
        customerUserRepository.update(customerUser);
        return dtoConverter.toVo(customerUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserVo toggleStatus(Integer userNo) {
        CustomerUserDo customerUser = requireUser(userNo);
        customerUser.toggleStatus();
        customerUserRepository.update(customerUser);
        return dtoConverter.toVo(customerUser);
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

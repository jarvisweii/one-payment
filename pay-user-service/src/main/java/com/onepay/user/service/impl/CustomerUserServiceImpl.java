package com.onepay.user.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.Page;
import com.onepay.user.common.enums.UserErrorCode;
import com.onepay.user.converter.CustomerUserDtoConverter;
import com.onepay.user.converter.CustomerUserEntityConverter;
import com.onepay.user.domain.CustomerUser;
import com.onepay.user.dto.CustomerUserCreateReqDTO;
import com.onepay.user.dto.CustomerUserPageQueryReqDTO;
import com.onepay.user.dto.CustomerUserRespDTO;
import com.onepay.user.dto.CustomerUserUpdateReqDTO;
import com.onepay.user.persistence.entity.UserEntity;
import com.onepay.user.persistence.repository.CustomerUserPageQuery;
import com.onepay.user.persistence.repository.CustomerUserRepository;
import com.onepay.user.service.CustomerUserService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 普通用户服务实现：编排（事务、user_no 生成、对象转换），不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link CustomerUser} 的静态工厂与行为方法。
 */
@Service
@RequiredArgsConstructor
public class CustomerUserServiceImpl implements CustomerUserService {

    private final CustomerUserRepository customerUserRepository;
    private final CustomerUserEntityConverter entityConverter;
    private final CustomerUserDtoConverter dtoConverter;

    @Override
    public Page<CustomerUserRespDTO> page(CustomerUserPageQueryReqDTO request) {
        var query = new CustomerUserPageQuery(
                request.getUsername(),
                request.getName(),
                request.getStatus(),
                request.getMerchantNo());
        var result = customerUserRepository.page(request.getPage(), request.getSize(), query);
        List<CustomerUserRespDTO> list = result.getRecords().stream()
                .map(dtoConverter::toDTO)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.getTotal(), list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserRespDTO create(CustomerUserCreateReqDTO request) {
        CustomerUser customerUser = request.toDomain(generateUserNo());
        UserEntity entity = entityConverter.toEntity(customerUser);
        customerUserRepository.save(entity);
        return dtoConverter.toDTO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserRespDTO update(Long id, CustomerUserUpdateReqDTO request) {
        UserEntity entity = requireEntity(id);
        CustomerUser customerUser = entityConverter.fromEntity(entity);
        customerUser.edit(request.getName(), request.getPhone(), request.getEmail(), request.getRemark());
        entityConverter.updateEntity(customerUser, entity);
        customerUserRepository.update(entity);
        return dtoConverter.toDTO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerUserRespDTO toggleStatus(Long id) {
        UserEntity entity = requireEntity(id);
        CustomerUser customerUser = entityConverter.fromEntity(entity);
        customerUser.toggleStatus();
        entityConverter.updateEntity(customerUser, entity);
        customerUserRepository.update(entity);
        return dtoConverter.toDTO(entity);
    }

    private UserEntity requireEntity(Long id) {
        return customerUserRepository.findById(id)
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

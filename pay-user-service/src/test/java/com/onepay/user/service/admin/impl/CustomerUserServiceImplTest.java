package com.onepay.user.service.admin.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.exception.BusinessException;
import com.onepay.user.common.enums.CustomerUserStatus;
import com.onepay.user.common.enums.UserErrorCode;
import com.onepay.user.converter.CustomerUserDtoConverter;
import com.onepay.user.converter.CustomerUserDtoConverterImpl;
import com.onepay.user.converter.CustomerUserEntityConverter;
import com.onepay.user.converter.CustomerUserEntityConverterImpl;
import com.onepay.user.dto.CustomerUserCreateReqDTO;
import com.onepay.user.dto.CustomerUserPageQueryReqDTO;
import com.onepay.user.persistence.entity.UserEntity;
import com.onepay.user.persistence.repository.CustomerUserPageQuery;
import com.onepay.user.persistence.repository.CustomerUserRepository;
import com.onepay.user.service.impl.CustomerUserServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerUserServiceImplTest {

    @Mock
    private CustomerUserRepository customerUserRepository;

    @Spy
    private CustomerUserEntityConverter entityConverter = new CustomerUserEntityConverterImpl();

    @Spy
    private CustomerUserDtoConverter dtoConverter = new CustomerUserDtoConverterImpl();

    @InjectMocks
    private CustomerUserServiceImpl service;

    private UserEntity entity(long id, int userNo, int status) {
        UserEntity e = new UserEntity();
        e.setId(id);
        e.setUserNo(userNo);
        e.setUsername("nick01");
        e.setName("张三");
        e.setPhone("13800000000");
        e.setEmail("a@b.com");
        e.setStatus(status);
        e.setMerchantNo(100);
        e.setRemark("");
        e.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return e;
    }

    private CustomerUserCreateReqDTO createReq() {
        CustomerUserCreateReqDTO req = new CustomerUserCreateReqDTO();
        req.setUsername("nick01");
        req.setName("张三");
        req.setPhone("13800000000");
        req.setEmail("a@b.com");
        req.setMerchantNo(100);
        req.setRemark("");
        return req;
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersAndMapRecords() {
        Page<UserEntity> mpPage = new Page<>(1, 10);
        mpPage.setRecords(List.of(entity(1L, 123456789, 1)));
        mpPage.setTotal(1);
        when(customerUserRepository.page(anyLong(), anyLong(), any())).thenReturn(mpPage);

        CustomerUserPageQueryReqDTO request = new CustomerUserPageQueryReqDTO();
        request.setPage(1);
        request.setSize(10);
        request.setUsername("nick");
        request.setName("张");
        request.setStatus(1);
        request.setMerchantNo(100);

        var result = service.page(request);

        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getPageSize()).isEqualTo(10);
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getUserNo()).isEqualTo(123456789);
        assertThat(result.getList().get(0).getStatusDesc()).isEqualTo("正常");
        ArgumentCaptor<CustomerUserPageQuery> captor = ArgumentCaptor.forClass(CustomerUserPageQuery.class);
        verify(customerUserRepository).page(anyLong(), anyLong(), captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("nick");
        assertThat(captor.getValue().name()).isEqualTo("张");
        assertThat(captor.getValue().status()).isEqualTo(1);
        assertThat(captor.getValue().merchantNo()).isEqualTo(100);
    }

    // ==================== create ====================

    @Test
    void createShouldGenerateNumericUserNoAndSave() {
        when(customerUserRepository.findByUserNo(anyInt())).thenReturn(Optional.empty());

        var resp = service.create(createReq());

        assertThat(resp.getUserNo()).isPositive();
        assertThat(resp.getUserNo()).isLessThan(1_000_000_000);
        assertThat(resp.getStatusDesc()).isEqualTo("正常");
        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(customerUserRepository).save(captor.capture());
        assertThat(captor.getValue().getUserNo()).isPositive();
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(100);
        assertThat(captor.getValue().getStatus()).isEqualTo(CustomerUserStatus.NORMAL.getCode());
    }

    @Test
    void createShouldRetryWhenUserNoCollides() {
        // 第一次撞库、第二次成功：编排层必须重试生成
        when(customerUserRepository.findByUserNo(anyInt()))
                .thenReturn(Optional.of(entity(1L, 1, 1)))
                .thenReturn(Optional.empty());

        service.create(createReq());

        verify(customerUserRepository).save(any(UserEntity.class));
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldEditEditableFieldsOnly() {
        when(customerUserRepository.findById(1L)).thenReturn(Optional.of(entity(1L, 123456789, 1)));

        var req = new com.onepay.user.dto.CustomerUserUpdateReqDTO();
        req.setName("王五");
        req.setPhone("13900000000");
        req.setEmail("w@b.com");
        req.setRemark("新备注");

        var resp = service.update(1L, req);

        assertThat(resp.getName()).isEqualTo("王五");
        assertThat(resp.getRemark()).isEqualTo("新备注");
        // 不可变字段不变
        assertThat(resp.getUserNo()).isEqualTo(123456789);
        assertThat(resp.getUsername()).isEqualTo("nick01");
        assertThat(resp.getMerchantNo()).isEqualTo(100);
        verify(customerUserRepository).update(any(UserEntity.class));
    }

    @Test
    void updateShouldFail7101WhenNotFound() {
        when(customerUserRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(9L, new com.onepay.user.dto.CustomerUserUpdateReqDTO()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void toggleStatusShouldFlipToFrozen() {
        when(customerUserRepository.findById(1L)).thenReturn(Optional.of(entity(1L, 123456789, 1)));

        var resp = service.toggleStatus(1L);

        assertThat(resp.getStatusDesc()).isEqualTo("冻结");
        verify(customerUserRepository).update(any(UserEntity.class));
    }

    @Test
    void toggleStatusShouldFail7101WhenNotFound() {
        when(customerUserRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.toggleStatus(9L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }
}

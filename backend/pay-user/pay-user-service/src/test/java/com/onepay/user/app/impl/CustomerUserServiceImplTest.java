package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.app.converter.CustomerUserVoConverter;
import com.onepay.user.app.converter.CustomerUserVoConverterImpl;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.repository.PageResult;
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

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private CustomerUserVoConverter dtoConverter = new CustomerUserVoConverterImpl();

    @InjectMocks
    private CustomerUserServiceImpl service;

    private CustomerUserDo user(int userNo, int status) {
        return CustomerUserDo.restore(1L, userNo, "nick01", "张三", "13800000000", "a@b.com",
                CustomerUserStatus.fromCode(status), 100, "",
                LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private CustomerUserCreateReqDto createReq() {
        CustomerUserCreateReqDto req = new CustomerUserCreateReqDto();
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
        when(customerUserRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        CustomerUserPageQueryDto request = new CustomerUserPageQueryDto();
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
        ArgumentCaptor<CustomerUserDo> captor = ArgumentCaptor.forClass(CustomerUserDo.class);
        verify(customerUserRepository).save(captor.capture());
        assertThat(captor.getValue().getUserNo()).isPositive();
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(100);
        assertThat(captor.getValue().getStatus().getCode()).isEqualTo(CustomerUserStatus.NORMAL.getCode());
    }

    @Test
    void createShouldRetryWhenUserNoCollides() {
        // 第一次撞库、第二次成功：编排层必须重试生成
        when(customerUserRepository.findByUserNo(anyInt()))
                .thenReturn(Optional.of(user(1, 1)))
                .thenReturn(Optional.empty());

        service.create(createReq());

        verify(customerUserRepository).save(any(CustomerUserDo.class));
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldEditEditableFieldsOnly() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(user(123456789, 1)));

        var req = new CustomerUserUpdateReqDto();
        req.setName("王五");
        req.setPhone("13900000000");
        req.setEmail("w@b.com");
        req.setRemark("新备注");

        var resp = service.update(123456789, req);

        assertThat(resp.getName()).isEqualTo("王五");
        assertThat(resp.getRemark()).isEqualTo("新备注");
        // 不可变字段不变
        assertThat(resp.getUserNo()).isEqualTo(123456789);
        assertThat(resp.getUsername()).isEqualTo("nick01");
        assertThat(resp.getMerchantNo()).isEqualTo(100);
        verify(customerUserRepository).update(any(CustomerUserDo.class));
    }

    @Test
    void updateShouldFail7101WhenNotFound() {
        when(customerUserRepository.findByUserNo(999999998)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999999998, new CustomerUserUpdateReqDto()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void toggleStatusShouldFlipToFrozen() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(user(123456789, 1)));

        var resp = service.toggleStatus(123456789);

        assertThat(resp.getStatusDesc()).isEqualTo("冻结");
        verify(customerUserRepository).update(any(CustomerUserDo.class));
    }

    @Test
    void toggleStatusShouldFail7101WhenNotFound() {
        when(customerUserRepository.findByUserNo(999999998)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.toggleStatus(999999998))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }
}

package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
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
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerUserAppServiceImplTest {

    @Mock
    private CustomerUserRepository customerUserRepository;

    @InjectMocks
    private CustomerUserAppServiceImpl service;

    private CustomerUserDo user(int userNo, int status) {
        return CustomerUserDo.restore(1L, userNo, "nick01", "张三", "13800000000", "a@b.com",
                CustomerUserStatus.fromCode(status), 100, "",
                LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private CustomerUserCreateCmd createCmd() {
        return new CustomerUserCreateCmd("nick01", "张三", "13800000000", "a@b.com", 100, "");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersToRepository() {
        when(customerUserRepository.page(eq(1L), eq(10L), any(CustomerUserPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        var result = service.page(new com.onepay.user.app.model.CustomerUserPageQuery(1, 10, "nick", "张", 1, 100));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getUserNo()).isEqualTo(123456789);
        assertThat(result.records().get(0).getStatus().getDesc()).isEqualTo("正常");
        ArgumentCaptor<CustomerUserPageQuery> captor = ArgumentCaptor.forClass(CustomerUserPageQuery.class);
        verify(customerUserRepository).page(eq(1L), eq(10L), captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("nick");
        assertThat(captor.getValue().merchantNo()).isEqualTo(100);
    }

    // ==================== create ====================

    @Test
    void createShouldGenerateNumericUserNoAndSave() {
        when(customerUserRepository.findByUserNo(anyInt())).thenReturn(Optional.empty());

        CustomerUserDo customerUser = service.create(createCmd());

        assertThat(customerUser.getUserNo()).isPositive();
        assertThat(customerUser.getUserNo()).isLessThan(1_000_000_000);
        assertThat(customerUser.getStatus().getDesc()).isEqualTo("正常");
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

        service.create(createCmd());

        verify(customerUserRepository).save(any(CustomerUserDo.class));
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldEditEditableFieldsOnly() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(user(123456789, 1)));

        var resp = service.update(new CustomerUserUpdateCmd(123456789, "王五", "13900000000", "w@b.com", "新备注"));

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

        assertThatThrownBy(() -> service.update(new CustomerUserUpdateCmd(999999998, "王五", "13900000000", "w@b.com", "新备注")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void toggleStatusShouldFlipToFrozen() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(user(123456789, 1)));

        var resp = service.toggleStatus(123456789);

        assertThat(resp.getStatus().getDesc()).isEqualTo("冻结");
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

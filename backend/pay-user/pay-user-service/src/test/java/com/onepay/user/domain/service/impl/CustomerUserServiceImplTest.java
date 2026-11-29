package com.onepay.user.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 普通用户领域服务测试：业务规则（字段校验、默认值、userNo 撞库重试、
 * 定位 7101、状态迁移）的唯一守护点。
 */
@ExtendWith(MockitoExtension.class)
class CustomerUserServiceImplTest {

    @Mock
    private CustomerUserRepository customerUserRepository;

    @InjectMocks
    private CustomerUserServiceImpl service;

    private CustomerUserDo draft() {
        CustomerUserDo user = new CustomerUserDo();
        user.setUsername("nick01");
        user.setName("张三");
        user.setPhone("13800000000");
        user.setEmail("a@b.com");
        user.setMerchantNo(100);
        user.setRemark("");
        return user;
    }

    private CustomerUserDo stored(int userNo, int status) {
        CustomerUserDo user = new CustomerUserDo();
        user.setId(1L);
        user.setUserNo(userNo);
        user.setUsername("nick01");
        user.setName("张三");
        user.setPhone("13800000000");
        user.setEmail("a@b.com");
        user.setStatus(CustomerUserStatus.fromCode(status));
        user.setMerchantNo(100);
        user.setRemark("");
        return user;
    }

    // ==================== register ====================

    @Test
    void registerShouldGenerateUserNoWithCollisionRetryAndNormalize() {
        when(customerUserRepository.findByUserNo(anyInt()))
                .thenReturn(Optional.of(stored(1, 1)))
                .thenReturn(Optional.empty());
        CustomerUserDo draft = draft();
        draft.setPhone(null);
        draft.setRemark(null);

        CustomerUserDo user = service.register(draft);

        assertThat(user.getUserNo()).isPositive();
        assertThat(user.getUserNo()).isLessThan(1_000_000_000);
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
        assertThat(user.getPhone()).isEmpty();
        assertThat(user.getRemark()).isEmpty();
        verify(customerUserRepository).save(user);
    }

    @Test
    void registerShouldRejectMissingRequiredFields() {
        CustomerUserDo noName = draft();
        noName.setName(" ");
        assertThatThrownBy(() -> service.register(noName))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);

        CustomerUserDo noUsername = draft();
        noUsername.setUsername(" ");
        assertThatThrownBy(() -> service.register(noUsername))
                .isInstanceOf(BusinessException.class);

        CustomerUserDo noMerchant = draft();
        noMerchant.setMerchantNo(null);
        assertThatThrownBy(() -> service.register(noMerchant))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldApplyEditableFields() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(stored(123456789, 1)));
        CustomerUserDo input = new CustomerUserDo();
        input.setUserNo(123456789);
        input.setName("王五");
        input.setPhone("13900000000");
        input.setEmail("w@b.com");
        input.setRemark("新备注");

        CustomerUserDo user = service.update(input);

        assertThat(user.getName()).isEqualTo("王五");
        assertThat(user.getRemark()).isEqualTo("新备注");
        verify(customerUserRepository).update(user);
    }

    @Test
    void updateShouldFail7101WhenMissing() {
        when(customerUserRepository.findByUserNo(999999998)).thenReturn(Optional.empty());
        CustomerUserDo input = new CustomerUserDo();
        input.setUserNo(999999998);
        input.setName("王五");

        assertThatThrownBy(() -> service.update(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void toggleStatusShouldFlipToFrozen() {
        when(customerUserRepository.findByUserNo(123456789)).thenReturn(Optional.of(stored(123456789, 1)));
        CustomerUserDo input = new CustomerUserDo();
        input.setUserNo(123456789);

        CustomerUserDo user = service.toggleStatus(input);

        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        verify(customerUserRepository).update(user);
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToRepository() {
        var query = new CustomerUserPageQuery("nick", "张", 1, 100);
        when(customerUserRepository.page(eq(1L), eq(10L), eq(query)))
                .thenReturn(PageResult.of(1, List.of(stored(123456789, 1))));

        var result = service.page(1, 10, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUserNo()).isEqualTo(123456789);
    }
}

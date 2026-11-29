package com.onepay.user.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.repository.PageResult;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 普通用户领域服务测试：mock 仓储，覆盖 userNo 生成撞库重试、定位（7101）与 Do 入参落库。
 */
@ExtendWith(MockitoExtension.class)
class CustomerUserServiceImplTest {

    @Mock
    private CustomerUserRepository customerUserRepository;

    @InjectMocks
    private CustomerUserServiceImpl service;

    private CustomerUserDo user(int userNo, int status) {
        return CustomerUserDo.restore(1L, userNo, "nick01", "张三", "13800000000", "a@b.com",
                CustomerUserStatus.fromCode(status), 100, "", null, null);
    }

    @Test
    void registerShouldGenerateUserNoWithCollisionRetryAndSave() {
        // 第一次撞库、第二次成功：领域服务必须重试生成
        when(customerUserRepository.findByUserNo(anyInt()))
                .thenReturn(Optional.of(user(1, 1)))
                .thenReturn(Optional.empty());
        CustomerUserDo draft = CustomerUserDo.create("nick01", "张三", "13800000000",
                "a@b.com", 100, "");

        CustomerUserDo result = service.register(draft);

        assertThat(result.getUserNo()).isPositive();
        assertThat(result.getUserNo()).isLessThan(1_000_000_000);
        assertThat(result.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
        verify(customerUserRepository).save(draft);
    }

    @Test
    void updateShouldPersistGivenDomainObject() {
        CustomerUserDo user = user(123456789, 1);
        user.edit("王五", "13900000000", "w@b.com", "新备注");

        service.update(user);

        verify(customerUserRepository).update(user);
    }

    @Test
    void toggleStatusShouldPersistGivenDomainObject() {
        CustomerUserDo user = user(123456789, 1);
        user.toggleStatus();

        service.toggleStatus(user);

        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        verify(customerUserRepository).update(user);
    }

    @Test
    void requireByUserNoShouldFail7101WhenMissing() {
        when(customerUserRepository.findByUserNo(999999998)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireByUserNo(999999998))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void pageShouldDelegateToRepository() {
        var query = new CustomerUserPageQuery("nick", "张", 1, 100);
        when(customerUserRepository.page(eq(1L), eq(10L), eq(query)))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        var result = service.page(1, 10, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUserNo()).isEqualTo(123456789);
    }
}

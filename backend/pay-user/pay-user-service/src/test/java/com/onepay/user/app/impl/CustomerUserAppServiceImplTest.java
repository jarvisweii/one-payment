package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.CustomerUserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 普通用户应用服务测试（app 层）：验证对领域服务的委托与参数透传。
 * 业务实现（userNo 生成、定位、状态迁移）由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class CustomerUserAppServiceImplTest {

    @Mock
    private CustomerUserService customerUserService;

    @InjectMocks
    private CustomerUserAppServiceImpl service;

    private CustomerUserDo user(int userNo, int status) {
        return CustomerUserDo.restore(1L, userNo, "nick01", "张三", "13800000000", "a@b.com",
                CustomerUserStatus.fromCode(status), 100, "", null, null);
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.CustomerUserPageQuery("nick", "张", 1, 100);
        when(customerUserService.page(1, 10, domainQuery))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        var result = service.page(new CustomerUserPageQuery(1, 10, "nick", "张", 1, 100));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUserNo()).isEqualTo(123456789);
        verify(customerUserService).page(1, 10, domainQuery);
    }

    // ==================== create ====================

    @Test
    void createShouldDelegateToDomainService() {
        var created = user(123456789, 1);
        when(customerUserService.create("nick01", "张三", "13800000000", "a@b.com", 100, ""))
                .thenReturn(created);

        CustomerUserDo customerUser = service.create(
                new CustomerUserCreateCmd("nick01", "张三", "13800000000", "a@b.com", 100, ""));

        assertThat(customerUser).isSameAs(created);
        verify(customerUserService).create("nick01", "张三", "13800000000", "a@b.com", 100, "");
    }

    // ==================== update ====================

    @Test
    void updateShouldDelegateToDomainService() {
        when(customerUserService.update(123456789, "王五", "13900000000", "w@b.com", "新备注"))
                .thenReturn(user(123456789, 1));

        var resp = service.update(new CustomerUserUpdateCmd(123456789, "王五", "13900000000", "w@b.com", "新备注"));

        assertThat(resp.getUsername()).isEqualTo("nick01");
        verify(customerUserService).update(123456789, "王五", "13900000000", "w@b.com", "新备注");
    }

    @Test
    void updateShouldPropagate7101FromDomainService() {
        when(customerUserService.update(999999998, "王五", "13900000000", "w@b.com", "新备注"))
                .thenThrow(new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(
                new CustomerUserUpdateCmd(999999998, "王五", "13900000000", "w@b.com", "新备注")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldDelegateToDomainService() {
        when(customerUserService.toggleStatus(123456789)).thenReturn(user(123456789, 0));

        var resp = service.toggleStatus(123456789);

        assertThat(resp.getStatus().getDesc()).isEqualTo("冻结");
        verify(customerUserService).toggleStatus(123456789);
    }

    @Test
    void toggleStatusShouldPropagate7101FromDomainService() {
        when(customerUserService.toggleStatus(999999998))
                .thenThrow(new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.toggleStatus(999999998))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }
}

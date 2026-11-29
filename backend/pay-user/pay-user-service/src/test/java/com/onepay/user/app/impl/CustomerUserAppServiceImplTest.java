package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 普通用户应用服务测试（app 层）：验证 Cmd → Do 组装、领域行为调度与委托。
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

    @Test
    void createShouldAssembleDraftAndRegister() {
        when(customerUserService.register(any(CustomerUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(new CustomerUserCreateCmd("nick01", "张三", "13800000000",
                "a@b.com", 100, ""));

        ArgumentCaptor<CustomerUserDo> captor = ArgumentCaptor.forClass(CustomerUserDo.class);
        verify(customerUserService).register(captor.capture());
        CustomerUserDo draft = captor.getValue();
        assertThat(draft.getUsername()).isEqualTo("nick01");
        assertThat(draft.getUserNo()).isNull(); // 编号由领域服务登记时生成
        assertThat(draft.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
    }

    @Test
    void updateShouldLoadEditAndDelegate() {
        when(customerUserService.requireByUserNo(123456789)).thenReturn(user(123456789, 1));
        when(customerUserService.update(any(CustomerUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = service.update(new CustomerUserUpdateCmd(123456789, "王五",
                "13900000000", "w@b.com", "新备注"));

        assertThat(result.getName()).isEqualTo("王五");
        verify(customerUserService).update(result);
    }

    @Test
    void updateShouldPropagate7101FromDomainService() {
        when(customerUserService.requireByUserNo(999999998))
                .thenThrow(new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new CustomerUserUpdateCmd(999999998, "王五",
                "13900000000", "w@b.com", "新备注")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
        verify(customerUserService, never()).update(any());
    }

    @Test
    void toggleStatusShouldLoadToggleAndDelegate() {
        when(customerUserService.requireByUserNo(123456789)).thenReturn(user(123456789, 1));
        when(customerUserService.toggleStatus(any(CustomerUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = service.toggleStatus(123456789);

        assertThat(result.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        verify(customerUserService).toggleStatus(result);
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.CustomerUserPageQuery("nick", "张", 1, 100);
        when(customerUserService.page(1, 10, domainQuery))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        var result = service.page(new CustomerUserPageQuery(1, 10, "nick", "张", 1, 100));

        assertThat(result.total()).isEqualTo(1);
        verify(customerUserService).page(1, 10, domainQuery);
    }
}

package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.PageResult;
import com.onepay.user.app.converter.CustomerUserCmdConverter;
import com.onepay.user.app.converter.CustomerUserCmdConverterImpl;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.service.CustomerUserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 普通用户应用服务测试（app 层）：验证 Cmd → Do 转换（converter）与领域服务委托。
 * 业务规则由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class CustomerUserAppServiceImplTest {

    @Mock
    private CustomerUserService customerUserService;

    /**
     * converter 为纯映射逻辑，用真实实例（Spy）而非 Mock
     */
    @Spy
    private CustomerUserCmdConverter cmdConverter = new CustomerUserCmdConverterImpl();

    @InjectMocks
    private CustomerUserAppServiceImpl service;

    private CustomerUserDo stored(int userNo, int status) {
        CustomerUserDo user = new CustomerUserDo();
        user.setUserNo(userNo);
        user.setUsername("nick01");
        user.setName("张三");
        user.setStatus(CustomerUserStatus.fromCode(status));
        user.setMerchantNo(100);
        return user;
    }

    @Test
    void createShouldConvertCmdAndRegister() {
        when(customerUserService.register(any(CustomerUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(new CustomerUserCreateCmd("nick01", "张三", "13800000000",
                "a@b.com", 100, ""));

        ArgumentCaptor<CustomerUserDo> captor = ArgumentCaptor.forClass(CustomerUserDo.class);
        verify(customerUserService).register(captor.capture());
        CustomerUserDo draft = captor.getValue();
        assertThat(draft.getUsername()).isEqualTo("nick01");
        assertThat(draft.getMerchantNo()).isEqualTo(100);
        // 编号与状态由领域服务赋值
        assertThat(draft.getUserNo()).isNull();
        assertThat(draft.getStatus()).isNull();
    }

    @Test
    void updateShouldConvertCmdAndDelegate() {
        when(customerUserService.update(any(CustomerUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(new CustomerUserUpdateCmd(123456789, "王五", "13900000000", "w@b.com", "新备注"));

        ArgumentCaptor<CustomerUserDo> captor = ArgumentCaptor.forClass(CustomerUserDo.class);
        verify(customerUserService).update(captor.capture());
        assertThat(captor.getValue().getUserNo()).isEqualTo(123456789);
        assertThat(captor.getValue().getName()).isEqualTo("王五");
    }

    @Test
    void updateShouldPropagate7101FromDomainService() {
        when(customerUserService.update(any(CustomerUserDo.class)))
                .thenThrow(new BusinessException(UserErrorCode.CUSTOMER_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new CustomerUserUpdateCmd(
                999999998, "王五", "13900000000", "w@b.com", "新备注")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.CUSTOMER_USER_NOT_FOUND);
    }

    @Test
    void toggleStatusShouldBuildDoWithUserNoAndDelegate() {
        when(customerUserService.toggleStatus(any(CustomerUserDo.class))).thenReturn(stored(123456789, 0));

        var result = service.toggleStatus(123456789);

        assertThat(result.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        ArgumentCaptor<CustomerUserDo> captor = ArgumentCaptor.forClass(CustomerUserDo.class);
        verify(customerUserService).toggleStatus(captor.capture());
        assertThat(captor.getValue().getUserNo()).isEqualTo(123456789);
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.CustomerUserPageQuery("nick", "张", 1, 100);
        when(customerUserService.page(1, 10, domainQuery))
                .thenReturn(PageResult.of(1, List.of(stored(123456789, 1))));

        var result = service.page(new CustomerUserPageQuery(1, 10, "nick", "张", 1, 100));

        assertThat(result.total()).isEqualTo(1);
        verify(customerUserService).page(1, 10, domainQuery);
    }
}

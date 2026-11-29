package com.onepay.user.service.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.common.enums.CustomerUserStatus;
import com.onepay.user.domain.CustomerUser;
import org.junit.jupiter.api.Test;

/**
 * CustomerUser 领域测试：不 mock、不连库，覆盖创建校验/默认值/编辑/启停。
 */
class CustomerUserTest {

    private CustomerUser create() {
        return CustomerUser.create(123456789, "nick01", "张三", "13800000000", "a@b.com", 100, "备注");
    }

    // ==================== create ====================

    @Test
    void createShouldSetDefaultsAndValues() {
        CustomerUser user = create();

        assertThat(user.getUserNo()).isEqualTo(123456789);
        assertThat(user.getUsername()).isEqualTo("nick01");
        assertThat(user.getName()).isEqualTo("张三");
        assertThat(user.getPhone()).isEqualTo("13800000000");
        assertThat(user.getEmail()).isEqualTo("a@b.com");
        assertThat(user.getMerchantNo()).isEqualTo(100);
        assertThat(user.getRemark()).isEqualTo("备注");
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
    }

    @Test
    void createShouldDefaultEmptyOptionalFields() {
        CustomerUser user = CustomerUser.create(1, "nick02", "李四", null, null, 200, null);

        assertThat(user.getPhone()).isEmpty();
        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getRemark()).isEmpty();
    }

    @Test
    void createShouldFailWhenUserNoNull() {
        assertThatThrownBy(() -> CustomerUser.create(null, "nick03", "李四", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenUsernameBlank() {
        assertThatThrownBy(() -> CustomerUser.create(2, "", "李四", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenNameBlank() {
        assertThatThrownBy(() -> CustomerUser.create(3, "nick04", " ", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenMerchantNoNull() {
        assertThatThrownBy(() -> CustomerUser.create(4, "nick05", "李四", null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== edit ====================

    @Test
    void editShouldChangeEditableFieldsOnly() {
        CustomerUser user = create();
        user.edit("王五", "13900000000", null, "");

        assertThat(user.getName()).isEqualTo("王五");
        assertThat(user.getPhone()).isEqualTo("13900000000");
        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getRemark()).isEmpty();
        // 不可变字段不变
        assertThat(user.getUserNo()).isEqualTo(123456789);
        assertThat(user.getUsername()).isEqualTo("nick01");
        assertThat(user.getMerchantNo()).isEqualTo(100);
    }

    @Test
    void editShouldFailWhenNameBlank() {
        CustomerUser user = create();
        assertThatThrownBy(() -> user.edit(" ", null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipNormalAndFrozen() {
        CustomerUser user = create();
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
    }
}

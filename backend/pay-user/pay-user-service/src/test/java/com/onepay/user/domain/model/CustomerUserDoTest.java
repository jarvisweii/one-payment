package com.onepay.user.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.domain.enums.CustomerUserStatus;
import org.junit.jupiter.api.Test;

/**
 * CustomerUserDo 领域测试：不 mock、不连库，覆盖创建校验/默认值/编辑/启停。
 */
class CustomerUserDoTest {

    private CustomerUserDo create() {
        CustomerUserDo user = CustomerUserDo.create("nick01", "张三", "13800000000", "a@b.com", 100, "备注");
        user.assignUserNo(123456789);
        return user;
    }

    // ==================== create ====================

    @Test
    void createShouldSetDefaultsAndValues() {
        CustomerUserDo user = create();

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
        CustomerUserDo user = CustomerUserDo.create("nick02", "李四", null, null, 200, null);

        assertThat(user.getPhone()).isEmpty();
        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getRemark()).isEmpty();
    }

    @Test
    void createShouldFailWhenUserNoNull() {
        assertThatThrownBy(() -> CustomerUserDo.create(" ", "李四", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenUsernameBlank() {
        assertThatThrownBy(() -> CustomerUserDo.create("", "李四", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenNameBlank() {
        assertThatThrownBy(() -> CustomerUserDo.create("nick04", " ", null, null, 100, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenMerchantNoNull() {
        assertThatThrownBy(() -> CustomerUserDo.create("nick05", "李四", null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== edit ====================

    @Test
    void editShouldChangeEditableFieldsOnly() {
        CustomerUserDo user = create();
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
        CustomerUserDo user = create();
        assertThatThrownBy(() -> user.edit(" ", null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipNormalAndFrozen() {
        CustomerUserDo user = create();
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.FROZEN);
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(CustomerUserStatus.NORMAL);
    }

    @Test
    void draftShouldLeaveUserNoNullUntilAssigned() {
        CustomerUserDo draft = CustomerUserDo.create("nick06", "王五", null, null, 100, null);
        assertThat(draft.getUserNo()).isNull();

        draft.assignUserNo(987654321);
        assertThat(draft.getUserNo()).isEqualTo(987654321);
    }

    @Test
    void assignUserNoShouldRejectNull() {
        CustomerUserDo draft = CustomerUserDo.create("nick07", "王五", null, null, 100, null);
        assertThatThrownBy(() -> draft.assignUserNo(null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }
}

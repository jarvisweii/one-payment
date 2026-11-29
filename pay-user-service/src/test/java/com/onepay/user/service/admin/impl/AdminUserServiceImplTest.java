package com.onepay.user.service.admin.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.exception.BusinessException;
import com.onepay.user.common.enums.AdminRole;
import com.onepay.user.common.enums.AdminUserStatus;
import com.onepay.user.common.enums.UserErrorCode;
import com.onepay.user.converter.AdminUserDtoConverter;
import com.onepay.user.converter.AdminUserDtoConverterImpl;
import com.onepay.user.converter.AdminUserEntityConverter;
import com.onepay.user.converter.AdminUserEntityConverterImpl;
import com.onepay.user.dto.AdminUserCreateReqDTO;
import com.onepay.user.dto.AdminUserPageQueryReqDTO;
import com.onepay.user.dto.AdminUserResetPasswordReqDTO;
import com.onepay.user.dto.AdminUserRespDTO;
import com.onepay.user.persistence.entity.AdminUserEntity;
import com.onepay.user.persistence.repository.AdminUserPageQuery;
import com.onepay.user.persistence.repository.AdminUserRepository;
import com.onepay.user.service.impl.AdminUserServiceImpl;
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
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private AdminUserEntityConverter entityConverter = new AdminUserEntityConverterImpl();

    @Spy
    private AdminUserDtoConverter dtoConverter = new AdminUserDtoConverterImpl();

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserServiceImpl service;

    private AdminUserEntity entity(long id, String username, int status) {
        AdminUserEntity e = new AdminUserEntity();
        e.setId(id);
        e.setUsername(username);
        e.setName("张三");
        e.setRole(AdminRole.OPERATOR.getCode());
        e.setEmail("a@b.com");
        e.setPhone("13800000000");
        e.setPasswordHash("$2a$10hash");
        e.setStatus(status);
        e.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return e;
    }

    private AdminUserCreateReqDTO createReq() {
        AdminUserCreateReqDTO req = new AdminUserCreateReqDTO();
        req.setUsername("op001");
        req.setName("张三");
        req.setRole(AdminRole.OPERATOR.getCode());
        req.setEmail("a@b.com");
        req.setPhone("13800000000");
        req.setPassword("secret123");
        return req;
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersAndMapRecords() {
        Page<AdminUserEntity> mpPage = new Page<>(2, 5);
        mpPage.setRecords(List.of(entity(1L, "op001", 1)));
        mpPage.setTotal(1);
        when(adminUserRepository.page(anyLong(), anyLong(), any())).thenReturn(mpPage);

        AdminUserPageQueryReqDTO request = new AdminUserPageQueryReqDTO();
        request.setPage(2);
        request.setSize(5);
        request.setUsername("op");
        request.setName("张");
        request.setRole(AdminRole.OPERATOR.getCode());
        request.setStatus(1);

        var result = service.page(request);

        assertThat(result.getPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(5);
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getRoleDesc()).isEqualTo("运营");
        assertThat(result.getList().get(0).getStatusDesc()).isEqualTo("启用");
        ArgumentCaptor<AdminUserPageQuery> captor = ArgumentCaptor.forClass(AdminUserPageQuery.class);
        verify(adminUserRepository).page(anyLong(), anyLong(), captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("op");
        assertThat(captor.getValue().name()).isEqualTo("张");
        assertThat(captor.getValue().role()).isEqualTo(2);
        assertThat(captor.getValue().status()).isEqualTo(1);
    }

    // ==================== create ====================

    @Test
    void createShouldHashPasswordAndSave() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");

        AdminUserRespDTO resp = service.create(createReq());

        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRoleDesc()).isEqualTo("运营");
        assertThat(resp.getStatusDesc()).isEqualTo("启用");
        ArgumentCaptor<AdminUserEntity> captor = ArgumentCaptor.forClass(AdminUserEntity.class);
        verify(adminUserRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10encoded");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("secret123");
        assertThat(captor.getValue().getRole()).isEqualTo(AdminRole.OPERATOR.getCode());
        assertThat(captor.getValue().getStatus()).isEqualTo(AdminUserStatus.ENABLED.getCode());
    }

    @Test
    void createShouldFail7001WhenUsernameExists() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createReq()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    // ==================== update ====================

    @Test
    void updateShouldEditNameEmailPhoneAndKeepImmutableFields() {
        when(adminUserRepository.findById(1L)).thenReturn(Optional.of(entity(1L, "op001", 1)));

        var req = new com.onepay.user.dto.AdminUserUpdateReqDTO();
        req.setName("王五");
        req.setEmail("w@b.com");
        req.setPhone("13900000000");

        var resp = service.update(1L, req);

        assertThat(resp.getName()).isEqualTo("王五");
        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRole()).isEqualTo(AdminRole.OPERATOR.getCode());
        verify(adminUserRepository).update(any(AdminUserEntity.class));
    }

    @Test
    void updateShouldFail7002WhenNotFound() {
        when(adminUserRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(9L, new com.onepay.user.dto.AdminUserUpdateReqDTO()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipToDisabled() {
        when(adminUserRepository.findById(1L)).thenReturn(Optional.of(entity(1L, "op001", 1)));

        var resp = service.toggleStatus(1L);

        assertThat(resp.getStatusDesc()).isEqualTo("禁用");
        verify(adminUserRepository).update(any(AdminUserEntity.class));
    }

    @Test
    void toggleStatusShouldFail7003ForSuperAdmin() {
        when(adminUserRepository.findById(2L)).thenReturn(Optional.of(entity(2L, "admin", 1)));

        assertThatThrownBy(() -> service.toggleStatus(2L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        verify(adminUserRepository, never()).update(any());
    }

    // ==================== resetPassword ====================

    @Test
    void resetPasswordShouldStoreHashedPassword() {
        when(adminUserRepository.findById(1L)).thenReturn(Optional.of(entity(1L, "op001", 1)));
        when(passwordEncoder.encode("newpass1")).thenReturn("$2a$10newhash");

        var req = new AdminUserResetPasswordReqDTO();
        req.setNewPassword("newpass1");
        service.resetPassword(1L, req);

        ArgumentCaptor<AdminUserEntity> captor = ArgumentCaptor.forClass(AdminUserEntity.class);
        verify(adminUserRepository).update(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10newhash");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("newpass1");
    }

    @Test
    void resetPasswordShouldFail7002WhenNotFound() {
        when(adminUserRepository.findById(9L)).thenReturn(Optional.empty());

        var req = new AdminUserResetPasswordReqDTO();
        req.setNewPassword("newpass1");
        assertThatThrownBy(() -> service.resetPassword(9L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
        verify(passwordEncoder, never()).encode(anyString());
    }
}

package com.onepay.user.adapter.converter;

import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import org.mapstruct.Mapper;

/**
 * 管理端用户入站转换器（adapter 层）：HTTP 契约 Dto → app 层 Cmd / Query。
 * <p>原始密码透传至 Cmd，BCrypt 哈希由 app 编排层完成；参数校验已由 JSR-380 在 controller 完成。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserDtoConverter {

    /**
     * 新增管理端用户请求 → 创建命令
     */
    AdminUserCreateCmd toCmd(AdminUserCreateReqDto dto);

    /**
     * 编辑请求 → 编辑命令（路径定位用户）
     */
    AdminUserUpdateCmd toCmd(AdminUserUpdateReqDto dto, String username);

    /**
     * 重置密码请求 → 重置命令（路径定位用户）
     */
    AdminUserResetPasswordCmd toCmd(AdminUserResetPasswordDto dto, String username);

    /**
     * 分页查询请求 → app 层查询
     */
    AdminUserPageQuery toQuery(AdminUserPageQueryDto dto);
}

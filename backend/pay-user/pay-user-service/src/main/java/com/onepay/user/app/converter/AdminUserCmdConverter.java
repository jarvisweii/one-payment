package com.onepay.user.app.converter;

import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.model.AdminUserDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 管理端用户入站转换器（app 层）：Cmd → 领域对象 Do。
 * <p>领域对象为数据载体，MapStruct 直接映射；密码哈希由 app 编排层写入，不在命令中映射；
 * 业务校验与默认值由领域服务承载。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserCmdConverter {

    /**
     * 新增命令 → 管理端用户（passwordHash / status 由编排层与领域服务赋值）
     */
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "role", expression = "java(com.onepay.user.domain.enums.AdminRole.fromCode(cmd.role()))")
    AdminUserDo toDo(AdminUserCreateCmd cmd);

    /**
     * 编辑命令 → 管理端用户（username 定位，其余为待更新字段）
     */
    AdminUserDo toDo(AdminUserUpdateCmd cmd);

    /**
     * 重置密码命令 → 管理端用户（passwordHash 由编排层哈希后写入）
     */
    @Mapping(target = "passwordHash", ignore = true)
    AdminUserDo toDo(AdminUserResetPasswordCmd cmd);
}

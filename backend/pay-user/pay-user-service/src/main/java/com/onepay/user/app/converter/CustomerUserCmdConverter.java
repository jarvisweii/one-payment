package com.onepay.user.app.converter;

import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.model.CustomerUserDo;
import org.mapstruct.Mapper;

/**
 * 普通用户入站转换器（app 层）：Cmd → 领域对象 Do。
 * <p>领域对象为数据载体，MapStruct 直接映射；userNo / status 由领域服务赋值。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserCmdConverter {

    /**
     * 新增命令 → 普通用户（userNo / status 由领域服务赋值）
     */
    CustomerUserDo toDo(CustomerUserCreateCmd cmd);

    /**
     * 编辑命令 → 普通用户（userNo 定位，其余为待更新字段）
     */
    CustomerUserDo toDo(CustomerUserUpdateCmd cmd);
}

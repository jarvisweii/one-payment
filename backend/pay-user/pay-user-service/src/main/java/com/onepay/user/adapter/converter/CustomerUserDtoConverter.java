package com.onepay.user.adapter.converter;

import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import org.mapstruct.Mapper;

/**
 * 普通用户入站转换器（adapter 层）：HTTP 契约 Dto → app 层 Cmd / Query。
 * <p>参数校验已由 JSR-380 在 controller 完成。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserDtoConverter {

    /**
     * 新增普通用户请求 → 创建命令
     */
    CustomerUserCreateCmd toCmd(CustomerUserCreateReqDto dto);

    /**
     * 编辑请求 → 编辑命令（路径定位用户）
     */
    CustomerUserUpdateCmd toCmd(CustomerUserUpdateReqDto dto, Integer userNo);

    /**
     * 分页查询请求 → app 层查询
     */
    CustomerUserPageQuery toQuery(CustomerUserPageQueryDto dto);
}

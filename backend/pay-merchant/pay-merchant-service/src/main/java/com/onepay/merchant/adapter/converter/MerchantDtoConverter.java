package com.onepay.merchant.adapter.converter;

import com.onepay.common.constant.StringConstant;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 商户入站转换器（adapter 层）：HTTP 契约 Dto → app 层 Cmd / Query。
 * <p>时间字符串在此解析为 LocalDateTime；参数校验已由 JSR-380 在 controller 完成。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantDtoConverter {

    /**
     * 日期时间解析格式（取自通用常量）
     */
    DateTimeFormatter FMT = DateTimeFormatter.ofPattern(StringConstant.DATE_TIME_PATTERN);

    /**
     * 新增商户请求 → 创建命令
     */
    MerchantCreateCmd toCmd(MerchantCreateReqDto dto);

    /**
     * 编辑商户请求 → 编辑命令（路径定位商户）
     */
    @Mapping(target = "merchantNo", source = "merchantNo")
    MerchantUpdateCmd toCmd(MerchantUpdateReqDto dto, Integer merchantNo);

    /**
     * 审核请求 → 审核命令（路径定位商户）
     */
    @Mapping(target = "merchantNo", source = "merchantNo")
    MerchantAuditCmd toCmd(MerchantAuditReqDto dto, Integer merchantNo);

    /**
     * 分页查询请求 → app 层查询（时间字符串解析）
     */
    default MerchantPageQuery toQuery(MerchantPageQueryDto dto) {
        return new MerchantPageQuery(
                dto.getPage(),
                dto.getSize(),
                dto.getName(),
                dto.getStatus(),
                dto.getCreatedAtFrom() == null ? null
                        : LocalDateTime.parse(dto.getCreatedAtFrom(), FMT),
                dto.getCreatedAtTo() == null ? null
                        : LocalDateTime.parse(dto.getCreatedAtTo(), FMT));
    }
}

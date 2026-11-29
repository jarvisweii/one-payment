package com.onepay.merchant.adapter.controller;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.Page;
import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.merchant.adapter.converter.MerchantDtoConverter;
import com.onepay.merchant.adapter.converter.MerchantVoConverter;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.app.MerchantAdminAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商户管理端控制器（adapter 接入适配层）：只做参数绑定 / 校验、Dto→Cmd 转换、
 * 调用 app 层与 Do→Vo 视图组装，不写业务规则。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}，定位键为业务号 merchantNo。</p>
 */
@Tag(name = "商户管理")
@RestController
@RequestMapping("/api/v1/admin/merchants")
@RequiredArgsConstructor
public class MerchantAdminController {

    private final MerchantAdminAppService merchantAdminAppService;
    private final MerchantDtoConverter dtoConverter;
    private final MerchantVoConverter voConverter;

    /**
     * 分页查询商户（管理端）。
     */
    @Operation(summary = "分页查询商户")
    @GetMapping
    public PageResponse<MerchantVo> page(@Valid MerchantPageQueryDto request) {
        var result = merchantAdminAppService.page(dtoConverter.toQuery(request));
        var list = result.records().stream().map(voConverter::toVo).toList();
        return PageResponse.of(Page.of(request.getPage(), request.getSize(), result.total(), list));
    }

    /**
     * 新增商户：status=0 待审核，merchant_no 由平台生成。
     */
    @Operation(summary = "新增商户")
    @PostMapping
    public ApiResponse<MerchantVo> create(@Valid @RequestBody MerchantCreateReqDto request) {
        return ApiResponse.success(voConverter.toVo(merchantAdminAppService.create(dtoConverter.toCmd(request))));
    }

    /**
     * 编辑商户基础信息（status 不可经此端点修改）。
     */
    @Operation(summary = "编辑商户")
    @PutMapping("/{merchantNo}")
    public ApiResponse<MerchantVo> update(@PathVariable(name = "merchantNo") Integer merchantNo,
                                          @Valid @RequestBody MerchantUpdateReqDto request) {
        return ApiResponse.success(
                voConverter.toVo(merchantAdminAppService.update(dtoConverter.toCmd(request, merchantNo))));
    }

    /**
     * 审核：仅待审核状态可执行；通过 → 启用并生成两对密钥，拒绝 → 审核拒绝。
     */
    @Operation(summary = "审核商户")
    @PostMapping("/{merchantNo}/audit")
    public ApiResponse<MerchantVo> audit(@PathVariable(name = "merchantNo") Integer merchantNo,
                                         @Valid @RequestBody MerchantAuditReqDto request) {
        return ApiResponse.success(
                voConverter.toVo(merchantAdminAppService.audit(dtoConverter.toCmd(request, merchantNo))));
    }

    /**
     * 启用 / 禁用切换：仅启用↔禁用。
     */
    @Operation(summary = "启用 / 禁用商户")
    @PostMapping("/{merchantNo}/toggle-status")
    public ApiResponse<MerchantVo> toggleStatus(@PathVariable(name = "merchantNo") Integer merchantNo) {
        return ApiResponse.success(voConverter.toVo(merchantAdminAppService.toggleStatus(merchantNo)));
    }

    /**
     * 商户详情：含密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    @Operation(summary = "商户详情")
    @GetMapping("/{merchantNo}")
    public ApiResponse<MerchantVo> detail(@PathVariable(name = "merchantNo") Integer merchantNo) {
        var merchant = merchantAdminAppService.detail(merchantNo);
        return ApiResponse.success(voConverter.toVo(merchant, merchantAdminAppService.keyPairs(merchantNo)));
    }

    /**
     * 密钥文件下载：type 1-商户密钥对 2-平台密钥对，part public|private；
     * 文件名形如 {@code 123456789_1_public.txt}（文本附件，非 ApiResponse 包装）。
     */
    @Operation(summary = "密钥下载")
    @GetMapping("/{merchantNo}/keys/{type}/download")
    public ResponseEntity<byte[]> downloadKey(@PathVariable(name = "merchantNo") Integer merchantNo,
                                              @PathVariable(name = "type") Integer type,
                                              @RequestParam(name = "part") String part) {
        if (type == null || (type != 1 && type != 2)) { // 1-商户密钥对 2-平台密钥对
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥类型非法: " + type);
        }
        if (!"public".equals(part) && !"private".equals(part)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥部分非法: " + part);
        }
        var merchant = voConverter.toVo(merchantAdminAppService.detail(merchantNo));
        String content = merchantAdminAppService.keyContent(merchantNo, type, part);
        String filename = merchant.getMerchantNo() + "_" + type + "_" + part + ".txt";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(content.getBytes());
    }
}

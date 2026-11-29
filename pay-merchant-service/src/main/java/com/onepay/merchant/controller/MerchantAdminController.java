package com.onepay.merchant.controller;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.merchant.dto.MerchantAuditReqDTO;
import com.onepay.merchant.dto.MerchantCreateReqDTO;
import com.onepay.merchant.dto.MerchantPageQueryReqDTO;
import com.onepay.merchant.dto.MerchantRespDTO;
import com.onepay.merchant.dto.MerchantUpdateReqDTO;
import com.onepay.merchant.service.MerchantAdminService;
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
 * 商户管理端控制器。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}，由 XXXAdminController 接收，
 * service 位于 {@code service/admin/}。</p>
 */
@Tag(name = "商户管理")
@RestController
@RequestMapping("/api/v1/admin/merchants")
@RequiredArgsConstructor
public class MerchantAdminController {

    private final MerchantAdminService merchantAdminService;

    /**
     * 分页查询商户（管理端）。
     */
    @Operation(summary = "分页查询商户")
    @GetMapping
    public PageResponse<MerchantRespDTO> page(@Valid MerchantPageQueryReqDTO request) {
        return PageResponse.of(merchantAdminService.page(request));
    }

    /**
     * 新增商户：status=0 待审核，merchant_no/app_id 由平台生成。
     */
    @Operation(summary = "新增商户")
    @PostMapping
    public ApiResponse<MerchantRespDTO> create(@Valid @RequestBody MerchantCreateReqDTO request) {
        return ApiResponse.success(merchantAdminService.create(request));
    }

    /**
     * 编辑商户基础信息（status 不可经此端点修改）。
     */
    @Operation(summary = "编辑商户")
    @PutMapping("/{id}")
    public ApiResponse<MerchantRespDTO> update(@PathVariable(name = "id") Long id,
                                               @Valid @RequestBody MerchantUpdateReqDTO request) {
        return ApiResponse.success(merchantAdminService.update(id, request));
    }

    /**
     * 审核：仅待审核状态可执行；通过 → 启用并生成两对密钥，拒绝 → 审核拒绝。
     */
    @Operation(summary = "审核商户")
    @PostMapping("/{id}/audit")
    public ApiResponse<MerchantRespDTO> audit(@PathVariable(name = "id") Long id,
                                              @Valid @RequestBody MerchantAuditReqDTO request) {
        return ApiResponse.success(merchantAdminService.audit(id, request));
    }

    /**
     * 启用/禁用切换：仅启用↔禁用。
     */
    @Operation(summary = "启用/禁用商户")
    @PostMapping("/{id}/toggle-status")
    public ApiResponse<MerchantRespDTO> toggleStatus(@PathVariable(name = "id") Long id) {
        return ApiResponse.success(merchantAdminService.toggleStatus(id));
    }

    /**
     * 商户详情：含密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    @Operation(summary = "商户详情")
    @GetMapping("/{id}")
    public ApiResponse<MerchantRespDTO> detail(@PathVariable(name = "id") Long id) {
        return ApiResponse.success(merchantAdminService.detail(id));
    }

    /**
     * 密钥文件下载：type 1-商户密钥对 2-平台密钥对，part public|private；
     * 文件名形如 {@code 123456789_1_public.txt}（文本附件，非 ApiResponse 包装）。
     */
    @Operation(summary = "密钥下载")
    @GetMapping("/{id}/keys/{type}/download")
    public ResponseEntity<byte[]> downloadKey(@PathVariable(name = "id") Long id,
                                              @PathVariable(name = "type") Integer type,
                                              @RequestParam(name = "part") String part) {
        if (type == null || (type != 1 && type != 2)) { // 1-商户密钥对 2-平台密钥对
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥类型非法: " + type);
        }
        if (!"public".equals(part) && !"private".equals(part)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥部分非法: " + part);
        }
        MerchantRespDTO merchant = merchantAdminService.detail(id);
        String content = merchantAdminService.keyContent(id, type, part);
        String filename = merchant.getMerchantNo() + "_" + type + "_" + part + ".txt";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(content.getBytes());
    }
}

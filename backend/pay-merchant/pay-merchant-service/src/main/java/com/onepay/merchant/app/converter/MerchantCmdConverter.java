package com.onepay.merchant.app.converter;

import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import org.mapstruct.Mapper;

/**
 * 商户入站转换器（app 层）：Cmd → 领域对象 Do。
 * <p>领域对象为数据载体，MapStruct 直接映射；业务校验与默认值由领域服务承载。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantCmdConverter {

    /**
     * 新增命令 → 商户草稿（merchantNo / status 由领域服务登记时赋值）
     */
    MerchantDo toDo(MerchantCreateCmd cmd);

    /**
     * 编辑命令 → 商户（merchantNo 定位，其余为待更新字段）
     */
    MerchantDo toDo(MerchantUpdateCmd cmd);

    /**
     * 审核命令 → 商户（merchantNo 定位；approved 映射为目标状态，由领域服务校验迁移合法性）
     */
    default MerchantDo toDo(MerchantAuditCmd cmd) {
        MerchantDo merchant = new MerchantDo();
        merchant.setMerchantNo(cmd.merchantNo());
        merchant.setStatus(cmd.approved() ? MerchantStatus.ENABLED : MerchantStatus.REJECTED);
        merchant.setRemark(cmd.remark());
        return merchant;
    }
}

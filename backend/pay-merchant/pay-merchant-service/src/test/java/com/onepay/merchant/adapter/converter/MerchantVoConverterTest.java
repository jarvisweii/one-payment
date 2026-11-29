package com.onepay.merchant.adapter.converter;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 商户出站转换器测试（adapter 层，领域模型 → 前端视图 Vo；
 * 直接实例化编译期生成的 Impl，不依赖 Spring）。
 */
class MerchantVoConverterTest {

    private final MerchantVoConverter converter = new MerchantVoConverterImpl();

    private MerchantDo merchant(int status) {
        return MerchantDo.restore(1L, 202610251, "测试商户", "张三", "13800000000", "a@b.com",
                60, status == 9 ? null : MerchantStatus.fromCode(status), "",
                null, "", LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    @Test
    void toVoShouldMapAllFieldsIncludingStatusDesc() {
        MerchantVo vo = converter.toVo(merchant(1));

        assertThat(vo.getMerchantNo()).isEqualTo(202610251);
        assertThat(vo.getName()).isEqualTo("测试商户");
        assertThat(vo.getContact()).isEqualTo("张三");
        assertThat(vo.getPhone()).isEqualTo("13800000000");
        assertThat(vo.getEmail()).isEqualTo("a@b.com");
        assertThat(vo.getFeeRate()).isEqualTo(60);
        assertThat(vo.getStatus()).isEqualTo(1);
        assertThat(vo.getStatusDesc()).isEqualTo("启用");
        assertThat(vo.getAuditBy()).isEmpty();
        assertThat(vo.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 10, 25, 0, 0));
        assertThat(vo.getKeyPairs()).isNullOrEmpty();
    }

    @Test
    void toVoShouldMapNullStatusToNullDesc() {
        MerchantVo vo = converter.toVo(merchant(9));

        assertThat(vo.getStatus()).isNull();
        assertThat(vo.getStatusDesc()).isNull();
    }

    @Test
    void toVoWithKeyPairsShouldAssembleSummaryWithoutPrivateKey() {
        MerchantKeyPairDo pair = MerchantKeyPairDo.restore(202610251, MerchantKeyPairDo.TYPE_MERCHANT,
                "PUB-KEY", "SECRET-KEY", LocalDateTime.of(2026, 10, 25, 0, 0), null);

        MerchantVo vo = converter.toVo(merchant(1), List.of(pair));

        assertThat(vo.getKeyPairs()).hasSize(1);
        assertThat(vo.getKeyPairs().get(0).getPublicKey()).isEqualTo("PUB-KEY");
        assertThat(vo.getKeyPairs().get(0).getHasPrivateKey()).isTrue();
        assertThat(String.valueOf(vo)).doesNotContain("SECRET-KEY");
    }

    @Test
    void toKeyPairVoShouldDeriveTypeDesc() {
        MerchantKeyPairDo pair = MerchantKeyPairDo.restore(202610251, MerchantKeyPairDo.TYPE_PLATFORM,
                "PUB", null, null, null);

        var vo = converter.toKeyPairVo(pair);

        assertThat(vo.getTypeDesc()).isEqualTo("平台密钥对");
        assertThat(vo.getHasPrivateKey()).isFalse();
    }
}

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
        MerchantDo merchant = new MerchantDo();
        merchant.setId(1L);
        merchant.setMerchantNo(202610251);
        merchant.setName("测试商户");
        merchant.setContact("张三");
        merchant.setPhone("13800000000");
        merchant.setEmail("a@b.com");
        merchant.setFeeRate(60);
        merchant.setStatus(status == 9 ? null : MerchantStatus.fromCode(status));
        merchant.setRemark("");
        merchant.setAuditBy("");
        merchant.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return merchant;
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
        MerchantKeyPairDo pair = keyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT, "PUB-KEY", "SECRET-KEY");

        MerchantVo vo = converter.toVo(merchant(1), List.of(pair));

        assertThat(vo.getKeyPairs()).hasSize(1);
        assertThat(vo.getKeyPairs().get(0).getPublicKey()).isEqualTo("PUB-KEY");
        assertThat(vo.getKeyPairs().get(0).getHasPrivateKey()).isTrue();
        assertThat(String.valueOf(vo)).doesNotContain("SECRET-KEY");
    }

    @Test
    void toKeyPairVoShouldDeriveTypeDesc() {
        MerchantKeyPairDo pair = keyPair(202610251, MerchantKeyPairDo.TYPE_PLATFORM, "PUB", null);

        var vo = converter.toKeyPairVo(pair);

        assertThat(vo.getTypeDesc()).isEqualTo("平台密钥对");
        assertThat(vo.getHasPrivateKey()).isFalse();
    }

    private MerchantKeyPairDo keyPair(Integer merchantNo, int type, String publicKey, String privateKey) {
        MerchantKeyPairDo keyPair = new MerchantKeyPairDo();
        keyPair.setMerchantNo(merchantNo);
        keyPair.setType(type);
        keyPair.setPublicKey(publicKey);
        keyPair.setPrivateKey(privateKey);
        return keyPair;
    }
}

package com.onepay.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.common.response.PageResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * PageResponse.of() 的 totalPage 计算与 null list 安全性。
 */
class PageResponseTest {

    @Test
    void zeroTotalYieldsZeroTotalPages() {
        PageResponse<String> r = PageResponse.of(List.of(), 0, 1, 10);
        assertThat(r.getTotalPage()).isZero();
        assertThat(r.getList()).isEmpty();
    }

    @Test
    void exactDivisorYieldsExactTotalPages() {
        PageResponse<String> r = PageResponse.of(List.of("a"), 20, 1, 10);
        assertThat(r.getTotalPage()).isEqualTo(2);
    }

    @Test
    void nonDivisibleTotalRoundsUp() {
        PageResponse<String> r = PageResponse.of(List.of("a"), 21, 1, 10);
        assertThat(r.getTotalPage()).isEqualTo(3);
    }

    @Test
    void zeroSizeYieldsZeroTotalPagesSafely() {
        PageResponse<String> r = PageResponse.of(List.of("a"), 21, 1, 0);
        assertThat(r.getTotalPage()).isZero();
    }

    @Test
    void nullListIsSafelyNormalizedToEmptyList() {
        PageResponse<String> r = PageResponse.of(null, 5, 1, 10);
        assertThat(r.getList()).isNotNull().isEmpty();
        assertThat(r.getTotalPage()).isEqualTo(1);
    }
}

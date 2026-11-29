package com.onepay.merchant.domain.repository;

import java.util.List;

/**
 * 领域层分页结果载体：屏蔽 MyBatis-Plus 的 Page 技术类型，
 * 仓储接口统一返回本对象（total = 总条数，records = 当前页领域模型列表）。
 */
public record PageResult<T>(long total, List<T> records) {

    public static <T> PageResult<T> of(long total, List<T> records) {
        return new PageResult<>(total, records);
    }
}

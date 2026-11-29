package com.onepay.common.page;

import java.util.List;

/**
 * 通用分页结果载体（跨服务共用）：屏蔽 MyBatis-Plus 的 Page 技术类型，
 * 仓储接口、领域服务与应用服务统一返回本对象。
 *
 * <p>职责区分：{@link PageResult} 是「领域 / 应用层分页载体」（total + 当前页数据列表）；
 * {@link Page} 是「对外分页视图载体」（含 page / pageSize / totalPage 等展示口径）；
 * {@code com.onepay.common.response.PageResponse} 是 HTTP 响应包装。</p>
 *
 * @param total   总条数
 * @param records 当前页数据列表
 */
public record PageResult<T>(long total, List<T> records) {

    /**
     * 构造分页结果：records 为 null 时归一化为空列表。
     */
    public static <T> PageResult<T> of(long total, List<T> records) {
        return new PageResult<>(total, records == null ? List.of() : List.copyOf(records));
    }
}

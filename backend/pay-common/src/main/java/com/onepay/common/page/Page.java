package com.onepay.common.page;

import java.util.List;
import lombok.Getter;

/**
 * 不可变分页结果。
 *
 * <p>不变式：page/pageSize/total 是查询事实，totalPage 由 total 与 pageSize 推导
 * （total 为 null 时 totalPage 为 null；pageSize 为 null 时 totalPage 为 null；pageSize 为 0 时 totalPage 为 0）。
 * list 不可变：通过 {@code List.copyOf} 归一化，null 视为空列表。</p>
 */
@Getter
public class Page<T> implements Pageable<T> {

    private final Integer page;
    private final Integer pageSize;
    private final Integer totalPage;
    private final Long total;
    private final List<T> list;

    private Page(Integer page, Integer pageSize, Integer totalPage, Long total, List<T> list) {
        this.page = page;
        this.pageSize = pageSize;
        this.totalPage = totalPage;
        this.total = total;
        this.list = list == null ? List.of() : List.copyOf(list);
    }

    public static <T> Page<T> of(Integer page, Integer pageSize, Long total, List<T> list) {
        Integer totalPage = null;
        if (total != null && pageSize != null) {
            totalPage = pageSize == 0 ? 0 : (int) ((total + pageSize - 1) / pageSize);
        }
        return new Page<>(page, pageSize, totalPage, total, list);
    }
}

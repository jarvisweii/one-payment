package com.onepay.common.response;

import com.onepay.common.page.Pageable;
import java.util.List;
import lombok.Data;

/**
 * 分页响应。
 */
@Data
public class PageResponse<T> {
    private long total;
    private long page;
    private long size;
    private List<T> list;
    private long totalPage;


    private PageResponse(List<T> list, long total, long page, long size, long totalPage) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.size = size;
        this.totalPage = totalPage;
    }

    public static <T> PageResponse<T> of(List<T> list, long total, long page, long size) {
        long totalPage = size == 0 ? 0 : (total + size - 1) / size;
        return new PageResponse<>(list == null ? List.of() : list, total, page, size, totalPage);
    }

    public static <T> PageResponse<T> of(Pageable<T> pageable) {
        return PageResponse.of(pageable.getList(), pageable.getTotal(), pageable.getPage(), pageable.getPageSize());
    }
}

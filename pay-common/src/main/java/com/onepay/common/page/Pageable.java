package com.onepay.common.page;

import java.util.List;

/**
 * 分页只读契约：暴露一次分页查询的全部事实（页码、页大小、总数、总页数、当前页数据）。
 *
 * <p>实现类 {@link Page} 保证各字段语义一致；getter 返回包装类型以容忍空值。</p>
 */
public interface Pageable<T> {

    Integer getPage();

    Integer getPageSize();

    Integer getTotalPage();

    Long getTotal();

    List<T> getList();
}

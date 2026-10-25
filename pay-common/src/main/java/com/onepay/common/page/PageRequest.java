package com.onepay.common.page;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/**
 * 分页接口公共请求参数。
 *
 * <p>绑定方式：Spring MVC 对 controller 方法参数做<b>无注解属性绑定</b>——按请求参数名
 * 调用同名 setter（page/size），缺省参数保持字段初始值，故以可变 JavaBean（公开无参构造 +
 * {@code @Setter}）承载，字段默认 page=1、size=10。此前 record/私有构造不可绑定、
 * 缺省值为 null 的写法已废弃。</p>
 *
 * <p>校验：{@code @Min}/{@code @Max} 挂在字段上，controller 参数标注 {@code @Valid} 后
 * 由 Bean Validation 在绑定完成时校验（page≥1、1≤size≤100），越界统一返回参数错误。</p>
 */
@Getter
@Setter
public class PageRequest {

    /**
     * 页码，从 1 开始，缺省 1
     */
    @Min(value = 1, message = "page 最小为1")
    private Integer page = 1;

    /**
     * 每页条数，缺省 10，上限 100
     */
    @Min(value = 1, message = "size 最小为1")
    @Max(value = 100, message = "size 最大为100")
    private Integer size = 10;
}

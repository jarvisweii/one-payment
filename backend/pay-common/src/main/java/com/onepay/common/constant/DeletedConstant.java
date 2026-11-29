package com.onepay.common.constant;

/**
 * 是否删除标志：1-已删除 0-未删除。
 * <p>注意：本仓库业务表的软删列是 deleted_at（DATETIME，NULL 表示未删除，
 * 由 MyBatis-Plus {@code @TableLogic} 管理），并非 0/1 标志列；
 * 本类用于布尔删除标志口径的入参与通用开关字段。</p>
 */
public final class DeletedConstant {

    /**
     * 已删除
     */
    public static final int DELETED = 1;

    /**
     * 未删除
     */
    public static final int NOT_DELETED = 0;

    /**
     * 描述：已删除
     */
    public static final String DELETED_DESC = "已删除";

    /**
     * 描述：未删除
     */
    public static final String NOT_DELETED_DESC = "未删除";

    private DeletedConstant() {
    }
}

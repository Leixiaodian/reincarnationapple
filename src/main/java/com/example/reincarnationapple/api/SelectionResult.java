package com.example.reincarnationapple.api;

/** 选择职业的结果。 */
public enum SelectionResult {
    /** 首次免费选，已选中。 */
    SELECTED_FREE,
    /** 扣积分解锁并选中。 */
    SELECTED_PAID,
    /** 已经解锁过，直接切换，不扣分。 */
    SWITCHED_OWNED,
    /** 本来就是当前职业，什么都没做。 */
    ALREADY_SELECTED,
    /** 积分不够。 */
    INSUFFICIENT_SCORE,
    /** 没有这个职业。 */
    UNKNOWN_CLASS
}

package cn.we.grant.common.enums;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import lombok.Getter;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 审核状态机：把「什么状态下能流转到什么状态」收敛成一张可遍历测试的白名单。
 * 对应需求：教师提交 -> 院部审核 -> 科研处终审；P0 不含 31（网推待确认）。
 */
@Getter
public enum AuditStatus {
    DRAFT(-1, "草稿"),
    PENDING(1, "待审核"),
    DEPT_PASS(11, "院部通过"),
    DEPT_REJECT(12, "院部驳回"),
    FINAL_PASS(21, "科研处通过"),
    FINAL_REJECT(22, "科研处驳回"),
    RETURNED(41, "已退回");

    private final int code;
    private final String label;

    AuditStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    /** 合法流转白名单：当前状态 -> 允许进入的目标状态集合 */
    private static final Map<AuditStatus, Set<AuditStatus>> TRANSITIONS = new EnumMap<>(AuditStatus.class);

    static {
        TRANSITIONS.put(DRAFT, EnumSet.of(PENDING));
        TRANSITIONS.put(PENDING, EnumSet.of(DEPT_PASS, DEPT_REJECT));
        TRANSITIONS.put(DEPT_PASS, EnumSet.of(FINAL_PASS, FINAL_REJECT, RETURNED));
        TRANSITIONS.put(DEPT_REJECT, EnumSet.of(PENDING));
        TRANSITIONS.put(FINAL_REJECT, EnumSet.of(PENDING));
        TRANSITIONS.put(RETURNED, EnumSet.of(PENDING));
        TRANSITIONS.put(FINAL_PASS, EnumSet.noneOf(AuditStatus.class)); // 终态
    }

    public boolean canTransitionTo(AuditStatus target) {
        return target != null && TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    /** 仅草稿、驳回、退回状态允许修改或删除 */
    public boolean isEditable() {
        return this == DRAFT || this == DEPT_REJECT || this == FINAL_REJECT || this == RETURNED;
    }

    public boolean isTerminal() {
        return this == FINAL_PASS;
    }

    public static AuditStatus of(int code) {
        for (AuditStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new BizException(ResultCode.BAD_REQUEST.getCode(), "未知的审核状态：" + code);
    }
}

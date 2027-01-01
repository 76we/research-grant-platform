package cn.we.grant.common.enums;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import lombok.Getter;

/** 审核动作：一个动作同时声明「目标状态」和「允许执行的角色」，对应需求第 4 段 */
@Getter
public enum AuditAction {
    SUBMIT("SUBMIT", AuditStatus.PENDING, "researcher"),
    DEPT_PASS("DEPT_PASS", AuditStatus.DEPT_PASS, "dept_secretary"),
    DEPT_REJECT("DEPT_REJECT", AuditStatus.DEPT_REJECT, "dept_secretary"),
    FINAL_PASS("FINAL_PASS", AuditStatus.FINAL_PASS, "research_office"),
    FINAL_REJECT("FINAL_REJECT", AuditStatus.FINAL_REJECT, "research_office"),
    RETURN("RETURN", AuditStatus.RETURNED, "research_office");

    private final String code;
    private final AuditStatus target;
    private final String allowedRole;

    AuditAction(String code, AuditStatus target, String allowedRole) {
        this.code = code;
        this.target = target;
        this.allowedRole = allowedRole;
    }

    public static AuditAction of(String code) {
        for (AuditAction action : values()) {
            if (action.code.equals(code)) {
                return action;
            }
        }
        throw new BizException(ResultCode.BAD_REQUEST.getCode(), "未知的审核动作：" + code);
    }
}

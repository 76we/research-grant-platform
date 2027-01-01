package cn.we.grant.common.audit;

import cn.we.grant.common.enums.AuditAction;
import cn.we.grant.common.enums.BizType;

public record AuditDecideCmd(
        BizType bizType,
        Long bizId,
        AuditAction action,
        String opinion
) {
}

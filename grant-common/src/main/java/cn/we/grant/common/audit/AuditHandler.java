package cn.we.grant.common.audit;

import cn.we.grant.common.entity.BaseAuditEntity;
import cn.we.grant.common.enums.BizType;

/** 策略接口：让通用审核服务无需关心具体是哪类申报表 */
public interface AuditHandler {

    BizType type();

    BaseAuditEntity getById(Long id);

    /** 带 @Version 的更新，返回受影响行数；0 表示并发冲突 */
    int updateWithVersion(BaseAuditEntity entity);
}

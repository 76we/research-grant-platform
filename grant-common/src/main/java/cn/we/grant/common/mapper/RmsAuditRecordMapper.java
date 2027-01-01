package cn.we.grant.common.mapper;

import cn.we.grant.common.entity.RmsAuditRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/** 只读审核记录：业务代码只调用 insert / select，禁止 update / delete */
public interface RmsAuditRecordMapper extends BaseMapper<RmsAuditRecord> {
}

package cn.we.grant.common.audit;

import cn.we.grant.common.auth.SessionInfo;
import cn.we.grant.common.entity.BaseAuditEntity;
import cn.we.grant.common.entity.RmsAuditRecord;
import cn.we.grant.common.enums.AuditAction;
import cn.we.grant.common.enums.AuditStatus;
import cn.we.grant.common.enums.BizType;
import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.mapper.RmsAuditRecordMapper;
import cn.we.grant.common.result.ResultCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 通用审核服务：状态机校验 + 角色校验 + 乐观锁 + 同事务只读留痕 */
@Service
public class AuditBiz {

    private final Map<BizType, AuditHandler> handlers;
    private final RmsAuditRecordMapper recordMapper;

    public AuditBiz(List<AuditHandler> handlerList, RmsAuditRecordMapper recordMapper) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(AuditHandler::type, Function.identity()));
        this.recordMapper = recordMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void decide(AuditDecideCmd cmd, SessionInfo session) {
        AuditHandler handler = handlers.get(cmd.bizType());
        if (handler == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "不支持的业务类型");
        }
        AuditAction action = cmd.action();
        if (action == null) {
            throw new BizException(ResultCode.BAD_REQUEST);
        }
        if (!action.getAllowedRole().equals(session.curRoleCode())) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "当前角色无权执行该审核动作");
        }

        BaseAuditEntity entity = handler.getById(cmd.bizId());
        if (entity == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "申报记录不存在");
        }

        AuditStatus from = AuditStatus.of(entity.getAuditStatus());
        AuditStatus to = action.getTarget();
        if (!from.canTransitionTo(to)) {
            throw new BizException(ResultCode.ILLEGAL_STATE.getCode(),
                    "非法状态流转：" + from.getLabel() + " -> " + to.getLabel());
        }

        entity.setAuditStatus(to.getCode());
        entity.setAuditTime(LocalDateTime.now());
        int rows = handler.updateWithVersion(entity);
        if (rows == 0) {
            throw new BizException(ResultCode.CONFLICT);
        }

        RmsAuditRecord record = new RmsAuditRecord();
        record.setBizType(cmd.bizType().name());
        record.setBizId(cmd.bizId());
        record.setFromStatus(from.getCode());
        record.setToStatus(to.getCode());
        record.setAction(action.name());
        record.setOperatorId(session.uid());
        record.setOpinion(cmd.opinion());
        recordMapper.insert(record);
    }
}

package cn.we.grant.app.project;

import cn.we.grant.common.entity.RmsProject;
import cn.we.grant.common.enums.AuditStatus;
import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.mapper.RmsProjectMapper;
import cn.we.grant.common.result.ResultCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 项目提交：草稿/驳回/退回 -> 待审核，带所属人校验与 @Version 乐观锁 */
@Service
public class ProjectSubmitBiz {

    private final RmsProjectMapper projectMapper;

    public ProjectSubmitBiz(RmsProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(Long projectId, Long uid) {
        RmsProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "项目不存在");
        }
        if (!uid.equals(project.getOwnerId())) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "只能提交本人填报的项目");
        }

        AuditStatus from = AuditStatus.of(project.getAuditStatus());
        AuditStatus to = AuditStatus.PENDING;
        if (!from.canTransitionTo(to)) {
            throw new BizException(ResultCode.ILLEGAL_STATE.getCode(),
                    "当前状态不允许提交：" + from.getLabel());
        }

        project.setAuditStatus(to.getCode());
        int rows = projectMapper.updateById(project); // @Version 乐观锁自动拼 WHERE version = ?
        if (rows == 0) {
            throw new BizException(ResultCode.CONFLICT);
        }
    }
}

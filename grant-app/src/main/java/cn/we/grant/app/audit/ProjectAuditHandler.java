package cn.we.grant.app.audit;

import cn.we.grant.common.audit.AuditHandler;
import cn.we.grant.common.entity.BaseAuditEntity;
import cn.we.grant.common.entity.RmsProject;
import cn.we.grant.common.enums.BizType;
import cn.we.grant.common.mapper.RmsProjectMapper;
import org.springframework.stereotype.Component;

@Component
public class ProjectAuditHandler implements AuditHandler {

    private final RmsProjectMapper projectMapper;

    public ProjectAuditHandler(RmsProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    @Override
    public BizType type() {
        return BizType.PROJECT;
    }

    @Override
    public BaseAuditEntity getById(Long id) {
        return projectMapper.selectById(id);
    }

    @Override
    public int updateWithVersion(BaseAuditEntity entity) {
        return projectMapper.updateById((RmsProject) entity);
    }
}

package cn.we.grant.common.entity;

import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class BaseAuditEntity extends BaseEntity{
    //-1 草稿 ，1 待省 ，11/12 院部，21/22 科研处 ，31/41 终态
    private Integer auditStatus = -1;
    private LocalDateTime auditTime;
    //乐观锁版本号
    @Version
    private Integer version = 0;
    private Long ownerId;        //申报人
    private Long deptId;         //所属院校
}

package cn.we.grant.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 只读审核记录：只提供 insert 与查询，禁止 UPDATE/DELETE。
 * 表无 deleted / update_time 列，故不继承 BaseEntity。
 */
@Data
@TableName("rms_audit_record")
public class RmsAuditRecord {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String bizType;
    private Long bizId;
    private Integer fromStatus;
    private Integer toStatus;
    private String action;
    private Long operatorId;
    private String operatorName;
    private String opinion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

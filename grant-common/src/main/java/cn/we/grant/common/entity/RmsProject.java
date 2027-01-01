package cn.we.grant.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 纵向项目：当前先映射审核相关最小字段，完整 CRUD 字段在后续 commit 补齐 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rms_project")
public class RmsProject extends BaseAuditEntity {
    private String projectNo;
    private String title;
    private BigDecimal approveFund;
}

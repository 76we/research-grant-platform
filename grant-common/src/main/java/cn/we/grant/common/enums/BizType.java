package cn.we.grant.common.enums;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import lombok.Getter;

/** 申报业务类型，对应 rms_audit_record.biz_type */
@Getter
public enum BizType {
    PROJECT("PROJECT"),
    PAPER("PAPER"),
    PATENT("PATENT"),
    EXEC("EXEC");

    private final String code;

    BizType(String code) {
        this.code = code;
    }

    public static BizType of(String code) {
        for (BizType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new BizException(ResultCode.BAD_REQUEST.getCode(), "未知的业务类型：" + code);
    }
}

package cn.we.grant.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {
    SUCCESS(10000,"success"),
    BAD_REQUEST(40000,"请求参数错误"),
    UNAUTHORIZED(40100,"未登录"),
    FORBIDDEN(40300,"无操作权限"),
    NOT_FOUND(40400,"资源不存在"),
    INTERNAL_ERROR(50000,"系统繁忙");

    private final int code;
    private final String message;

    ResultCode(int code,String message){
        this.code=code;
        this.message=message;
    }
}

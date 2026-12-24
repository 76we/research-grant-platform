package cn.we.grant.common.exception;

import cn.we.grant.common.result.Result;
import cn.we.grant.common.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e){
        return Result.fail(e.getCode(),e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e){
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(x->x.getField() + ":" + x.getDefaultMessage())
                .collect(Collectors.joining(";"));
        return Result.fail(ResultCode.BAD_REQUEST.getCode(),"参数校验失败:" + msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e){
        log.error("未处理异常",e);
        return Result.fail(ResultCode.INTERNAL_ERROR);
    }
}

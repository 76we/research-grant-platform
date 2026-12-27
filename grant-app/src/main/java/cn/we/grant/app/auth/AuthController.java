package cn.we.grant.app.auth;

import cn.we.grant.common.auth.LoginInterceptor;
import cn.we.grant.common.auth.RedisSessionService;
import cn.we.grant.common.result.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "认证")
public class AuthController {

    private final AuthBiz authBiz;
    private final RedisSessionService sessionService;

    public AuthController(AuthBiz authBiz, RedisSessionService sessionService) {
        this.authBiz = authBiz;
        this.sessionService = sessionService;
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginRequest request) {
        return Result.ok(authBiz.login(request.account(), request.password()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        Long uid = (Long) request.getAttribute(LoginInterceptor.ATTR_UID);
        if (uid != null) {
            sessionService.delete(uid);
        }
        return Result.<Void>ok(null);
    }
}

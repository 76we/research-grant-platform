package cn.we.grant.app.project;

import cn.we.grant.common.aop.Idempotent;
import cn.we.grant.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/project")
public class ProjectController {

    private final ProjectSubmitBiz submitBiz;

    public ProjectController(ProjectSubmitBiz submitBiz) {
        this.submitBiz = submitBiz;
    }

    @PostMapping("/{id}/submit")
    @Idempotent
    public Result<Void> submit(@PathVariable Long id, HttpServletRequest request) {
        // uid 来自 LoginInterceptor 写入的 request attribute，绝不信任前端传参
        Long uid = (Long) request.getAttribute("uid");
        submitBiz.submit(id, uid);
        return Result.ok(null);
    }
}

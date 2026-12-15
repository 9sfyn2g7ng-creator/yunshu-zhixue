package com.yunshu.zhixue.modules.system;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 后端根路径说明。后端是 REST API，不是网页；这里只返回服务信息与常用入口。
 */
@RestController
public class IndexController {

    @GetMapping("/")
    public Map<String, Object> index() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "yunshu-zhixue-api");
        body.put("status", "ok");
        body.put("message", "云枢智学后端 API。前端页面请访问 http://127.0.0.1:5173");
        body.put("api_base", "/api/v1");
        body.put("health", "/healthz");
        body.put("readiness", "/readyz");
        body.put("docs", "/swagger-ui.html");
        return body;
    }
}
package com.beshe.dorm.interceptor;

import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.controller.AuthController;
import java.util.Arrays;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.util.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RoleInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (handlerMethod.getBeanType() == AuthController.class) {
            return true; // 登录、查询本人和修改本人密码由 JWT 拦截器处理
        }
        RequireMenu rule = handlerMethod.getMethodAnnotation(RequireMenu.class);
        if (rule == null) rule = handlerMethod.getBeanType().getAnnotation(RequireMenu.class);
        UserContext.LoginUser user = UserContext.get();
        // 未配置菜单的业务接口默认拒绝，防止新增接口遗漏权限。
        if (rule != null && user != null
                && (rule.roles().length == 0 || Arrays.stream(rule.roles()).anyMatch(id -> id == user.getRoleId()))
                && Arrays.stream(rule.value()).anyMatch(user.getMenus()::contains)) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(Result.error(403, "无权限访问该资源")));
        return false;
    }
}

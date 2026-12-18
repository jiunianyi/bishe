package com.beshe.dorm.interceptor;

import com.beshe.dorm.common.Menu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.entity.SysRole;
import com.beshe.dorm.entity.SysUser;
import com.beshe.dorm.mapper.SysRoleMapper;
import com.beshe.dorm.mapper.SysUserMapper;
import com.beshe.dorm.util.JwtUtil;
import com.beshe.dorm.util.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if ("/api/auth/login".equals(uri)) {
            return true;
        }
        String token = resolveToken(request);
        if (token == null || token.isEmpty()) {
            write(response, 401, "未登录，请先登录");
            return false;
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            Integer userId = Integer.valueOf(claims.getSubject());
            SysUser user = sysUserMapper.selectById(userId);
            if (user == null) {
                write(response, 401, "登录状态已失效，请重新登录");
                return false;
            }
            if (user.getStatus() == null || user.getStatus() != 1) {
                write(response, 401, "账号已被禁用，请联系管理员");
                return false;
            }
            // 令牌只证明身份，每次请求重新读取角色、权限和数据范围。
            Integer roleId = user.getRoleId();
            SysRole role = sysRoleMapper.selectById(roleId);
            if (role == null || (roleId == 2 && user.getBuildingId() == null)) {
                write(response, 401, "角色或负责楼栋未配置，请联系管理员");
                return false;
            }
            UserContext.LoginUser loginUser = new UserContext.LoginUser();
            loginUser.setUserId(userId);
            loginUser.setUsername(user.getUsername());
            loginUser.setRealName(user.getRealName());
            loginUser.setRoleId(roleId);
            loginUser.setRoleName(role.getRoleName());
            loginUser.setMenus(Menu.resolve(roleId, role.getPerms()));
            loginUser.setPhone(user.getPhone());
            loginUser.setClassScope(user.getClassScope());
            loginUser.setBuildingId(user.getBuildingId());
            UserContext.set(loginUser);
            return true;
        } catch (ExpiredJwtException e) {
            write(response, 401, "登录已过期，请重新登录");
        } catch (Exception e) {
            write(response, 401, "登录状态无效，请重新登录");
        }
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        return request.getHeader("token");
    }

    private void write(HttpServletResponse response, int code, String msg) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(Result.error(code, msg)));
    }
}

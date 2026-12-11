package cn.edu.cjlu.inkflow.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtService jwtService;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper = new ObjectMapper();

    public AuthInterceptor(JwtService jwtService, JdbcTemplate jdbc) { this.jwtService = jwtService; this.jdbc = jdbc; }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equals(request.getMethod())) return true;
        try {
            String header = request.getHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ")) throw new RuntimeException("missing token");
            Long userId = jwtService.parseUserId(header.substring(7));
            Map<String, Object> user = jdbc.queryForMap("SELECT id,username,real_name,status FROM sys_user WHERE id=?", userId);
            if (((Number) user.get("status")).intValue() != 1) throw new RuntimeException("disabled");
            List<String> roles = jdbc.queryForList("SELECT r.role_code FROM sys_role r JOIN sys_user_role ur ON ur.role_id=r.id WHERE ur.user_id=? AND r.status=1", String.class, userId);
            List<String> permissions = jdbc.queryForList("SELECT DISTINCT m.permission FROM sys_menu m JOIN sys_role_menu rm ON rm.menu_id=m.id JOIN sys_user_role ur ON ur.role_id=rm.role_id JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=? AND m.permission IS NOT NULL AND m.status=1 AND r.status=1", String.class, userId);
            UserSession session = new UserSession(userId, (String) user.get("username"), (String) user.get("real_name"), roles, new HashSet<>(permissions));
            if (handler instanceof HandlerMethod method) {
                RequirePerm required = method.getMethodAnnotation(RequirePerm.class);
                if (required == null) required = method.getBeanType().getAnnotation(RequirePerm.class);
                if (required != null && !session.permissions().contains(required.value())) {
                    reject(response, 403, "当前角色没有此操作权限"); return false;
                }
            }
            UserSession.set(session);
            return true;
        } catch (Exception e) {
            reject(response, 401, "登录状态已失效，请重新登录"); return false;
        }
    }
    private void reject(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status); response.setCharacterEncoding("UTF-8"); response.setContentType("application/json");
        mapper.writeValue(response.getWriter(), Map.of("code", status, "message", message, "data", ""));
    }
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) { UserSession.clear(); }
}

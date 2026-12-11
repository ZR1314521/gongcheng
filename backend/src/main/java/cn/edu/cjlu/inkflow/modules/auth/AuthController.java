package cn.edu.cjlu.inkflow.modules.auth;

import cn.edu.cjlu.inkflow.common.*;
import cn.edu.cjlu.inkflow.security.JwtService;
import cn.edu.cjlu.inkflow.security.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final JdbcTemplate jdbc;
    private final JwtService jwtService;
    private final LogService logService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    public AuthController(JdbcTemplate jdbc, JwtService jwtService, LogService logService) { this.jdbc = jdbc; this.jwtService = jwtService; this.logService = logService; }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String username = Optional.ofNullable(body.get("username")).orElse("").trim();
        String password = Optional.ofNullable(body.get("password")).orElse("");
        if (username.isEmpty() || password.isEmpty()) throw new BizException("请输入用户名和密码");
        try {
            Map<String, Object> user = jdbc.queryForMap("SELECT * FROM sys_user WHERE username=?", username);
            String stored = (String) user.get("password");
            boolean matches = stored.startsWith("{noop}") ? stored.substring(6).equals(password) : encoder.matches(password, stored);
            if (!matches || ((Number) user.get("status")).intValue() != 1) {
                logService.login(((Number) user.get("id")).longValue(), username, request, false);
                throw new BizException("用户名或密码错误，或账户已停用");
            }
            if (stored.startsWith("{noop}")) jdbc.update("UPDATE sys_user SET password=? WHERE id=?", encoder.encode(password), user.get("id"));
            Long userId = ((Number) user.get("id")).longValue();
            List<String> roles = jdbc.queryForList("SELECT r.role_code FROM sys_role r JOIN sys_user_role ur ON ur.role_id=r.id WHERE ur.user_id=?", String.class, userId);
            Set<String> permissions = new HashSet<>(jdbc.queryForList("SELECT DISTINCT m.permission FROM sys_menu m JOIN sys_role_menu rm ON rm.menu_id=m.id JOIN sys_user_role ur ON ur.role_id=rm.role_id WHERE ur.user_id=? AND m.permission IS NOT NULL", String.class, userId));
            UserSession.set(new UserSession(userId, username, (String) user.get("real_name"), roles, permissions));
            logService.record("认证", "登录", String.valueOf(userId), request);
            Map<String, Object> data = new HashMap<>();
            data.put("token", jwtService.create(userId, username));
            data.put("user", profileData(userId, username, (String) user.get("real_name"), roles, permissions));
            return ApiResponse.ok(data);
        } catch (EmptyResultDataAccessException e) {
            logService.login(null, username, request, false);
            throw new BizException("用户名或密码错误，或账户已停用");
        } finally { UserSession.clear(); }
    }

    @PostMapping("/register")
    @Transactional
    public ApiResponse<Void> register(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String username = Optional.ofNullable(body.get("username")).orElse("").trim();
        String realName = Optional.ofNullable(body.get("realName")).orElse("").trim();
        String password = Optional.ofNullable(body.get("password")).orElse("");
        if (!username.matches("[a-zA-Z0-9_]{3,20}")) throw new BizException("用户名须为 3～20 位字母、数字或下划线");
        if (realName.isEmpty() || realName.length() > 50) throw new BizException("姓名必填且不能超过 50 个字符");
        if (password.length() < 8 || password.length() > 32) throw new BizException("密码长度须为 8～32 位");
        if (!password.equals(body.get("confirmPassword"))) throw new BizException("两次输入的密码不一致");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username=?", Long.class, username) > 0) throw new BizException("用户名已被注册");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_role WHERE id=2 AND status=1", Long.class) == 0) throw new BizException("科研用户角色未启用，请联系管理员");
        jdbc.update("INSERT INTO sys_user(username,password,real_name) VALUES(?,?,?)", username, encoder.encode(password), realName);
        Long userId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(?,2)", userId);
        UserSession.set(new UserSession(userId, username, realName, List.of("RESEARCHER"), Set.of()));
        try { logService.record("认证", "注册", String.valueOf(userId), request); }
        finally { UserSession.clear(); }
        return ApiResponse.ok();
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile() {
        UserSession user = UserSession.get();
        return ApiResponse.ok(profileData(user.id(), user.username(), user.realName(), user.roles(), user.permissions()));
    }

    private Map<String, Object> profileData(Long id, String username, String realName, List<String> roles, Set<String> permissions) {
        List<Map<String, Object>> menus = jdbc.queryForList("SELECT DISTINCT m.id,m.parent_id,m.name,m.type,m.path,m.icon,m.permission,m.sort_order FROM sys_menu m JOIN sys_role_menu rm ON rm.menu_id=m.id JOIN sys_user_role ur ON ur.role_id=rm.role_id WHERE ur.user_id=? AND m.status=1 AND m.type<>'BUTTON' ORDER BY m.sort_order", id);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id); data.put("username", username); data.put("realName", realName);
        data.put("roles", roles); data.put("permissions", permissions); data.put("menus", menus);
        return data;
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) { logService.record("认证", "退出", null, request); return ApiResponse.ok(); }

    @PutMapping("/password")
    public ApiResponse<Void> password(@RequestBody Map<String, String> body) {
        String oldPassword = body.get("oldPassword"); String newPassword = body.get("newPassword");
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 32) throw new BizException("新密码长度须为 8～32 位");
        if (!newPassword.equals(body.get("confirmPassword"))) throw new BizException("两次输入的新密码不一致");
        Long id = UserSession.get().id();
        String stored = jdbc.queryForObject("SELECT password FROM sys_user WHERE id=?", String.class, id);
        boolean matches = stored.startsWith("{noop}") ? stored.substring(6).equals(oldPassword) : encoder.matches(oldPassword, stored);
        if (!matches) throw new BizException("当前密码不正确");
        jdbc.update("UPDATE sys_user SET password=? WHERE id=?", encoder.encode(newPassword), id);
        return ApiResponse.ok();
    }
}

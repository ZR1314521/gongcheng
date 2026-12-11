package cn.edu.cjlu.inkflow.common;

import cn.edu.cjlu.inkflow.security.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class LogService {
    private final JdbcTemplate jdbc;
    public LogService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void record(String module, String operation, String targetId, HttpServletRequest request) {
        UserSession user = UserSession.get();
        write(user == null ? null : user.id(), user == null ? "未知用户" : user.username(), module, operation, targetId, request, 1, null);
    }
    public void login(Long userId, String username, HttpServletRequest request, boolean success) {
        write(userId, username, "认证", "登录", null, request, success ? 1 : 0, success ? null : "用户名或密码错误");
    }
    public void failure(String module, String operation, HttpServletRequest request, String message) {
        UserSession user = UserSession.get();
        write(user == null ? null : user.id(), user == null ? "未知用户" : user.username(), module, operation, null, request, 0, message == null ? "未知异常" : message);
    }
    private void write(Long userId, String username, String module, String operation, String targetId, HttpServletRequest request, int success, String error) {
        String ip = request == null ? "" : request.getRemoteAddr();
        String method = request == null ? "" : request.getMethod();
        String uri = request == null ? "" : request.getRequestURI();
        jdbc.update("INSERT INTO operation_log(user_id,username,module,operation,target_id,request_method,request_uri,success,ip,error_message) VALUES(?,?,?,?,?,?,?,?,?,?)",
                userId, username, module, operation, targetId, method, uri, success, ip, error == null ? null : error.substring(0, Math.min(500, error.length())));
    }
}

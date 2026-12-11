package cn.edu.cjlu.inkflow.security;

import java.util.List;
import java.util.Set;

public record UserSession(Long id, String username, String realName, List<String> roles, Set<String> permissions) {
    private static final ThreadLocal<UserSession> HOLDER = new ThreadLocal<>();
    public static void set(UserSession user) { HOLDER.set(user); }
    public static UserSession get() { return HOLDER.get(); }
    public static void clear() { HOLDER.remove(); }
}

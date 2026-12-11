package cn.edu.cjlu.inkflow.modules.system;

import cn.edu.cjlu.inkflow.common.*;
import cn.edu.cjlu.inkflow.security.RequirePerm;
import cn.edu.cjlu.inkflow.security.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class SystemController {
    private final JdbcTemplate jdbc;
    private final LogService logService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    public SystemController(JdbcTemplate jdbc, LogService logService) { this.jdbc = jdbc; this.logService = logService; }

    private String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : String.valueOf(body.get(key)).trim(); }
    private String required(Map<String, Object> body, String key, String label, int max) {
        String value = text(body, key);
        if (value.isEmpty()) throw new BizException(label + "不能为空");
        if (value.length() > max) throw new BizException(label + "不能超过 " + max + " 个字符");
        return value;
    }
    private Long id(Map<String, Object> body, String key) {
        try { return Long.valueOf(text(body, key)); } catch (Exception e) { throw new BizException("数据 ID 格式不正确"); }
    }
    private int page(Map<String, Object> body) { return Math.max(1, Integer.parseInt(text(body, "page").isEmpty() ? "1" : text(body, "page"))); }
    private int size(Map<String, Object> body) { return Math.min(100, Math.max(1, Integer.parseInt(text(body, "size").isEmpty() ? "10" : text(body, "size")))); }
    private boolean bool(Map<String, Object> body, String key) { Object value = body.get(key); return value == Boolean.TRUE || "true".equals(String.valueOf(value)) || "1".equals(String.valueOf(value)); }
    private boolean exists(String table, Long id) { return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE id=?", Long.class, id) > 0; }
    private void requireExists(String table, Long id, String label) { if (!exists(table, id)) throw new BizException(label + "不存在"); }

    @PostMapping("/user/page") @RequirePerm("system:user")
    public ApiResponse<Map<String, Object>> users(@RequestBody Map<String, Object> body) {
        String like = "%" + text(body, "keyword") + "%";
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username LIKE ? OR real_name LIKE ?", Long.class, like, like);
        List<Map<String, Object>> records = jdbc.queryForList("SELECT u.id,u.username,u.real_name,u.status,u.create_time,COALESCE(GROUP_CONCAT(r.role_name),'') AS role_names,COALESCE(GROUP_CONCAT(r.id),'') AS role_ids FROM sys_user u LEFT JOIN sys_user_role ur ON ur.user_id=u.id LEFT JOIN sys_role r ON r.id=ur.role_id WHERE u.username LIKE ? OR u.real_name LIKE ? GROUP BY u.id ORDER BY u.id LIMIT ? OFFSET ?", like, like, size(body), (page(body) - 1) * size(body));
        return ApiResponse.ok(Map.of("records", records, "total", total));
    }

    @GetMapping("/user/options")
    public ApiResponse<List<Map<String, Object>>> userOptions() { return ApiResponse.ok(jdbc.queryForList("SELECT id,username,real_name FROM sys_user WHERE status=1 ORDER BY real_name")); }

    @PostMapping("/user/add") @RequirePerm("system:user") @Transactional
    public ApiResponse<Void> addUser(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String username = required(body, "username", "用户名", 20);
        String realName = required(body, "realName", "姓名", 50);
        String password = required(body, "password", "初始密码", 32);
        if (!username.matches("[a-zA-Z0-9_]{3,20}")) throw new BizException("用户名须为 3～20 位字母、数字或下划线");
        if (password.length() < 8) throw new BizException("初始密码长度须为 8～32 位");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username=?", Long.class, username) > 0) throw new BizException("用户名已存在");
        jdbc.update("INSERT INTO sys_user(username,password,real_name) VALUES(?,?,?)", username, encoder.encode(password), realName);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        setRoles(id, (List<?>) body.get("roleIds"));
        logService.record("用户管理", "新增", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PutMapping("/user/update") @RequirePerm("system:user")
    public ApiResponse<Void> updateUser(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); requireExists("sys_user", id, "用户");
        String realName = required(body, "realName", "姓名", 50);
        boolean status = bool(body, "status");
        if (id.equals(UserSession.get().id()) && !status) throw new BizException("不能停用当前登录账户");
        jdbc.update("UPDATE sys_user SET real_name=?,status=? WHERE id=?", realName, status ? 1 : 0, id);
        logService.record("用户管理", "编辑", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PostMapping("/user/roles") @RequirePerm("system:user") @Transactional
    public ApiResponse<Void> roles(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); setRoles(id, (List<?>) body.get("roleIds"));
        logService.record("用户管理", "分配角色", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    private void setRoles(Long userId, List<?> roles) {
        requireExists("sys_user", userId, "用户");
        if (roles == null || roles.isEmpty()) throw new BizException("请至少为用户分配一个角色");
        List<Long> roleIds = roles.stream().map(String::valueOf).map(Long::valueOf).distinct().toList();
        for (Long roleId : roleIds) requireExists("sys_role", roleId, "角色");
        if (userId == 1L && !roleIds.contains(1L)) throw new BizException("内置管理员必须保留管理员角色");
        jdbc.update("DELETE FROM sys_user_role WHERE user_id=?", userId);
        for (Long roleId : roleIds) jdbc.update("INSERT INTO sys_user_role VALUES(?,?)", userId, roleId);
    }

    @PutMapping("/user/status") @RequirePerm("system:user")
    public ApiResponse<Void> userStatus(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); requireExists("sys_user", id, "用户");
        boolean status = bool(body, "status");
        if (id.equals(UserSession.get().id()) && !status) throw new BizException("不能停用当前登录账户");
        jdbc.update("UPDATE sys_user SET status=? WHERE id=?", status ? 1 : 0, id);
        logService.record("用户管理", "编辑状态", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PutMapping("/user/password/reset") @RequirePerm("system:user")
    public ApiResponse<Void> reset(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); requireExists("sys_user", id, "用户");
        String password = required(body, "password", "新密码", 32);
        if (password.length() < 8) throw new BizException("新密码长度须为 8～32 位");
        jdbc.update("UPDATE sys_user SET password=? WHERE id=?", encoder.encode(password), id);
        logService.record("用户管理", "重置密码", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @GetMapping("/role/list")
    public ApiResponse<List<Map<String, Object>>> roleList() { return ApiResponse.ok(jdbc.queryForList("SELECT r.*,COALESCE(GROUP_CONCAT(rm.menu_id),'') AS menu_ids FROM sys_role r LEFT JOIN sys_role_menu rm ON rm.role_id=r.id GROUP BY r.id ORDER BY r.id")); }

    @PostMapping("/role/add") @RequirePerm("system:role")
    public ApiResponse<Void> addRole(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String code = required(body, "roleCode", "角色编码", 30).toUpperCase();
        String name = required(body, "roleName", "角色名称", 50);
        if (!code.matches("[A-Z0-9_]{2,30}")) throw new BizException("角色编码须为 2～30 位大写字母、数字或下划线");
        if (text(body, "remark").length() > 500) throw new BizException("角色说明不能超过 500 字");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_role WHERE role_code=?", Long.class, code) > 0) throw new BizException("角色编码已存在");
        jdbc.update("INSERT INTO sys_role(role_code,role_name,remark) VALUES(?,?,?)", code, name, text(body, "remark"));
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        logService.record("角色管理", "新增", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PutMapping("/role/update") @RequirePerm("system:role")
    public ApiResponse<Void> updateRole(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); requireExists("sys_role", id, "角色");
        String name = required(body, "roleName", "角色名称", 50);
        if (text(body, "remark").length() > 500) throw new BizException("角色说明不能超过 500 字");
        if (id == 1L && !bool(body, "status")) throw new BizException("内置管理员角色不能停用");
        jdbc.update("UPDATE sys_role SET role_name=?,remark=?,status=? WHERE id=?", name, text(body, "remark"), bool(body, "status") ? 1 : 0, id);
        logService.record("角色管理", "编辑", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/role/delete/{id}") @RequirePerm("system:role")
    public ApiResponse<Void> deleteRole(@PathVariable Long id, HttpServletRequest request) {
        requireExists("sys_role", id, "角色");
        if (id == 1L) throw new BizException("内置管理员角色不能删除");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_user_role WHERE role_id=?", Long.class, id) > 0) throw new BizException("该角色仍分配给用户，不能删除");
        jdbc.update("DELETE FROM sys_role_menu WHERE role_id=?", id);
        jdbc.update("DELETE FROM sys_role WHERE id=?", id);
        logService.record("角色管理", "删除", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PostMapping("/role/menus") @RequirePerm("system:role") @Transactional
    public ApiResponse<Void> roleMenus(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "roleId"); requireExists("sys_role", id, "角色");
        if (id == 1L) throw new BizException("内置管理员固定拥有全部权限，无需配置");
        List<?> menus = (List<?>) body.get("menuIds");
        if (menus == null) throw new BizException("菜单权限数据不能为空");
        List<Long> menuIds = menus.stream().map(String::valueOf).map(Long::valueOf).distinct().toList();
        for (Long menuId : menuIds) requireExists("sys_menu", menuId, "菜单");
        jdbc.update("DELETE FROM sys_role_menu WHERE role_id=?", id);
        for (Long menuId : menuIds) jdbc.update("INSERT INTO sys_role_menu VALUES(?,?)", id, menuId);
        logService.record("角色管理", "配置权限", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @GetMapping("/menu/tree") @RequirePerm("system:menu")
    public ApiResponse<List<Map<String, Object>>> menus() { return ApiResponse.ok(jdbc.queryForList("SELECT * FROM sys_menu ORDER BY sort_order,id")); }

    @GetMapping("/menu/all")
    public ApiResponse<List<Map<String, Object>>> allMenus() { return ApiResponse.ok(jdbc.queryForList("SELECT id,parent_id,name,type,path,icon,permission,sort_order FROM sys_menu WHERE status=1 ORDER BY sort_order,id")); }

    @PostMapping("/menu/add") @RequirePerm("system:menu")
    public ApiResponse<Void> addMenu(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id");
        if (exists("sys_menu", id)) throw new BizException("菜单 ID 已存在");
        validateMenu(body, id, false);
        jdbc.update("INSERT INTO sys_menu(id,parent_id,name,type,path,icon,permission,sort_order) VALUES(?,?,?,?,?,?,?,?)", id, id(body, "parentId"), text(body, "name"), text(body, "type"), text(body, "path"), text(body, "icon"), text(body, "permission"), sort(body));
        logService.record("菜单管理", "新增", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PutMapping("/menu/update") @RequirePerm("system:menu")
    public ApiResponse<Void> updateMenu(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long id = id(body, "id"); requireExists("sys_menu", id, "菜单");
        validateMenu(body, id, true);
        jdbc.update("UPDATE sys_menu SET parent_id=?,name=?,type=?,path=?,icon=?,permission=?,sort_order=? WHERE id=?", id(body, "parentId"), text(body, "name"), text(body, "type"), text(body, "path"), text(body, "icon"), text(body, "permission"), sort(body), id);
        logService.record("菜单管理", "编辑", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    private int sort(Map<String, Object> body) {
        int sort = Integer.parseInt(text(body, "sortOrder").isEmpty() ? "0" : text(body, "sortOrder"));
        if (sort < 0) throw new BizException("排序值不能为负数");
        return sort;
    }

    private void validateMenu(Map<String, Object> body, Long id, boolean updating) {
        if (id <= 0) throw new BizException("菜单 ID 必须为正整数");
        Long parentId = id(body, "parentId");
        required(body, "name", "菜单名称", 50);
        String type = required(body, "type", "菜单类型", 10);
        if (!Set.of("DIRECTORY", "MENU", "BUTTON").contains(type)) throw new BizException("菜单类型不正确");
        if (parentId != 0) {
            requireExists("sys_menu", parentId, "父级菜单");
            String parentType = jdbc.queryForObject("SELECT type FROM sys_menu WHERE id=?", String.class, parentId);
            if ("BUTTON".equals(parentType)) throw new BizException("按钮不能作为父级菜单");
        }
        if (updating && id.equals(parentId)) throw new BizException("菜单不能以自身作为父级");
        if (updating && parentId != 0) {
            Long cursor = parentId;
            while (cursor != 0) {
                if (id.equals(cursor)) throw new BizException("不能将菜单移动到自己的子级下");
                cursor = jdbc.queryForObject("SELECT parent_id FROM sys_menu WHERE id=?", Long.class, cursor);
            }
        }
        String path = text(body, "path");
        String permission = text(body, "permission");
        if ("MENU".equals(type) && !path.startsWith("/")) throw new BizException("菜单路由必须以 / 开头");
        if ("BUTTON".equals(type) && permission.isEmpty()) throw new BizException("按钮必须填写权限标识");
        if (!permission.isEmpty() && !permission.matches("[a-z]+:[a-z]+")) throw new BizException("权限标识格式应为 module:action");
        if (path.length() > 100 || permission.length() > 100) throw new BizException("路由或权限标识过长");
        sort(body);
    }

    @DeleteMapping("/menu/delete/{id}") @RequirePerm("system:menu")
    public ApiResponse<Void> deleteMenu(@PathVariable Long id, HttpServletRequest request) {
        requireExists("sys_menu", id, "菜单");
        if (id <= 44 || (id >= 201 && id <= 207) || (id >= 301 && id <= 307)) throw new BizException("任务书要求的基础菜单不能删除");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM sys_menu WHERE parent_id=?", Long.class, id) > 0) throw new BizException("请先删除子菜单或按钮");
        jdbc.update("DELETE FROM sys_role_menu WHERE menu_id=?", id);
        jdbc.update("DELETE FROM sys_menu WHERE id=?", id);
        logService.record("菜单管理", "删除", String.valueOf(id), request);
        return ApiResponse.ok();
    }

    @PostMapping("/log/page") @RequirePerm("system:log")
    public ApiResponse<Map<String, Object>> logs(@RequestBody Map<String, Object> body) {
        String like = "%" + text(body, "keyword") + "%";
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM operation_log WHERE username LIKE ? OR module LIKE ? OR operation LIKE ?", Long.class, like, like, like);
        List<Map<String, Object>> records = jdbc.queryForList("SELECT * FROM operation_log WHERE username LIKE ? OR module LIKE ? OR operation LIKE ? ORDER BY create_time DESC,id DESC LIMIT ? OFFSET ?", like, like, like, size(body), (page(body) - 1) * size(body));
        return ApiResponse.ok(Map.of("records", records, "total", total));
    }
}

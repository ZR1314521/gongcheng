package cn.edu.cjlu.inkflow.modules.dashboard;

import cn.edu.cjlu.inkflow.common.ApiResponse;
import cn.edu.cjlu.inkflow.security.RequirePerm;
import cn.edu.cjlu.inkflow.security.UserSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequirePerm("dashboard:view")
public class DashboardController {
    private final JdbcTemplate jdbc;
    public DashboardController(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @GetMapping("/summary")
    public ApiResponse<Map<String,Object>> summary() {
        int year=Calendar.getInstance().get(Calendar.YEAR);
        Map<String,Object> data=new LinkedHashMap<>();
        data.put("projectTotal",jdbc.queryForObject("SELECT COUNT(*) FROM research_project",Long.class));
        data.put("paperTotal",jdbc.queryForObject("SELECT COUNT(*) FROM paper",Long.class));
        data.put("activeProjects",jdbc.queryForObject("SELECT COUNT(*) FROM research_project WHERE status='进行中'",Long.class));
        data.put("yearPapers",jdbc.queryForObject("SELECT COUNT(*) FROM paper WHERE publication_year=?",Long.class,year));
        data.put("representativePapers",jdbc.queryForObject("SELECT COUNT(*) FROM paper WHERE is_representative=1",Long.class));
        return ApiResponse.ok(data);
    }
    @GetMapping("/paper-trend")
    public ApiResponse<List<Map<String,Object>>> trend() {
        int year=Calendar.getInstance().get(Calendar.YEAR); List<Map<String,Object>> result=new ArrayList<>();
        for(int y=year-4;y<=year;y++) {
            final int current=y; Long count=jdbc.queryForObject("SELECT COUNT(*) FROM paper WHERE publication_year=?",Long.class,y);
            result.add(Map.of("year",current+"","count",count));
        } return ApiResponse.ok(result);
    }
    @GetMapping("/project-category")
    public ApiResponse<List<Map<String,Object>>> category() { return ApiResponse.ok(jdbc.queryForList("SELECT category AS name,COUNT(*) AS value FROM research_project GROUP BY category ORDER BY value DESC")); }
    @GetMapping("/leader-ranking")
    public ApiResponse<List<Map<String,Object>>> ranking() { return ApiResponse.ok(jdbc.queryForList("SELECT u.real_name AS name,COUNT(*) AS value FROM research_project p JOIN sys_user u ON u.id=p.leader_id GROUP BY u.id,u.real_name ORDER BY value DESC LIMIT 8")); }
    @GetMapping("/recent-logs")
    public ApiResponse<List<Map<String,Object>>> logs() {
        UserSession user=UserSession.get();
        if(user.roles().contains("ADMIN")) return ApiResponse.ok(jdbc.queryForList("SELECT id,username,module,operation,target_id,success,create_time FROM operation_log ORDER BY create_time DESC,id DESC LIMIT 10"));
        return ApiResponse.ok(jdbc.queryForList("SELECT id,username,module,operation,target_id,success,create_time FROM operation_log WHERE user_id=? ORDER BY create_time DESC,id DESC LIMIT 10",user.id()));
    }
}

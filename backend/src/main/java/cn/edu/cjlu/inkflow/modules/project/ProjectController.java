package cn.edu.cjlu.inkflow.modules.project;

import cn.edu.cjlu.inkflow.common.*;
import cn.edu.cjlu.inkflow.security.RequirePerm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/v1/project")
public class ProjectController {
    private final JdbcTemplate jdbc;
    private final FileService fileService;
    private final LogService logService;
    private final ExcelService excelService;
    public ProjectController(JdbcTemplate jdbc, FileService fileService, LogService logService, ExcelService excelService) {
        this.jdbc = jdbc; this.fileService = fileService; this.logService = logService; this.excelService = excelService;
    }
    private record Where(String sql, List<Object> args) {}
    private Where where(Map<String, Object> body) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1"); List<Object> args = new ArrayList<>();
        String keyword = text(body, "keyword");
        if (!keyword.isEmpty()) { sql.append(" AND p.project_name LIKE ?"); args.add("%" + keyword + "%"); }
        String category = text(body, "category");
        if (!category.isEmpty()) { sql.append(" AND p.category=?"); args.add(category); }
        String status = text(body, "status");
        if (!status.isEmpty()) { sql.append(" AND p.status=?"); args.add(status); }
        String leader = text(body, "leaderId");
        if (!leader.isEmpty()) { sql.append(" AND p.leader_id=?"); args.add(Long.valueOf(leader)); }
        return new Where(sql.toString(), args);
    }
    private String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : String.valueOf(body.get(key)).trim(); }
    private String order(Map<String, Object> body) {
        String field = "create_time".equals(text(body, "sortBy")) ? "p.create_time" : "p.start_date";
        return field + ("asc".equalsIgnoreCase(text(body, "sortOrder")) ? " ASC" : " DESC");
    }

    @PostMapping("/page") @RequirePerm("project:list")
    public ApiResponse<Map<String, Object>> page(@RequestBody Map<String, Object> body) {
        int page = Math.max(1, Integer.parseInt(text(body, "page").isEmpty() ? "1" : text(body, "page")));
        int size = Math.min(100, Math.max(1, Integer.parseInt(text(body, "size").isEmpty() ? "10" : text(body, "size"))));
        Where where = where(body);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM research_project p" + where.sql(), Long.class, where.args().toArray());
        List<Object> args = new ArrayList<>(where.args()); args.add(size); args.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList("SELECT p.*,u.real_name AS leader_name,(SELECT COUNT(*) FROM paper WHERE project_id=p.project_id) AS paper_count FROM research_project p JOIN sys_user u ON u.id=p.leader_id" + where.sql() + " ORDER BY " + order(body) + " LIMIT ? OFFSET ?", args.toArray());
        return ApiResponse.ok(Map.of("records", records, "total", total, "page", page, "size", size));
    }

    @GetMapping("/detail/{id}") @RequirePerm("project:detail")
    public ApiResponse<Map<String, Object>> detail(@PathVariable String id) {
        List<Map<String, Object>> list = jdbc.queryForList("SELECT p.*,u.real_name AS leader_name FROM research_project p JOIN sys_user u ON u.id=p.leader_id WHERE p.project_id=?", id);
        if (list.isEmpty()) throw new BizException("科研项目不存在");
        return ApiResponse.ok(list.get(0));
    }

    @GetMapping("/{id}/papers") @RequirePerm("project:detail")
    public ApiResponse<List<Map<String, Object>>> papers(@PathVariable String id) {
        return ApiResponse.ok(jdbc.queryForList("SELECT paper_id,title,authors,journal,publication_year,doi,is_representative,file_url FROM paper WHERE project_id=? ORDER BY publication_year DESC,paper_id DESC", id));
    }

    @PostMapping("/add") @RequirePerm("project:add")
    public ApiResponse<Void> add(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        validate(body);
        String id = text(body, "projectId");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM research_project WHERE project_id=?", Long.class, id) > 0) throw new BizException("项目编号已存在");
        jdbc.update("INSERT INTO research_project(project_id,project_name,category,leader_id,start_date,end_date,budget,status) VALUES(?,?,?,?,?,?,?,?)",
                id, text(body,"projectName"), text(body,"category"), Long.valueOf(text(body,"leaderId")), text(body,"startDate"), text(body,"endDate"), new BigDecimal(text(body,"budget")), text(body,"status"));
        logService.record("科研项目", "新增", id, request); return ApiResponse.ok();
    }

    @PutMapping("/update") @RequirePerm("project:update")
    public ApiResponse<Void> update(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        validate(body); String id = text(body, "projectId");
        int changed = jdbc.update("UPDATE research_project SET project_name=?,category=?,leader_id=?,start_date=?,end_date=?,budget=?,status=? WHERE project_id=?",
                text(body,"projectName"), text(body,"category"), Long.valueOf(text(body,"leaderId")), text(body,"startDate"), text(body,"endDate"), new BigDecimal(text(body,"budget")), text(body,"status"), id);
        if (changed == 0) throw new BizException("科研项目不存在");
        logService.record("科研项目", "编辑", id, request); return ApiResponse.ok();
    }

    private void validate(Map<String, Object> body) {
        String id = text(body,"projectId");
        if (!id.matches("KY-\\d{4}-\\d{3}")) throw new BizException("项目编号格式应为 KY-2026-001");
        if (text(body,"projectName").isEmpty() || text(body,"projectName").length() > 100) throw new BizException("项目名称必填且不能超过 100 字");
        if (!Set.of("国家级","省部级","横向","校级").contains(text(body,"category"))) throw new BizException("请选择有效的项目类别");
        if (!Set.of("进行中","已结题","延期","终止").contains(text(body,"status"))) throw new BizException("请选择有效的项目状态");
        try {
            LocalDate start = LocalDate.parse(text(body,"startDate"));
            LocalDate end = LocalDate.parse(text(body,"endDate"));
            if (end.isBefore(start)) throw new BizException("结束日期不能早于开始日期");
        } catch (java.time.format.DateTimeParseException e) { throw new BizException("项目起止日期格式不正确"); }
        try {
            BigDecimal budget = new BigDecimal(text(body,"budget"));
            if (budget.signum() < 0) throw new BizException("经费预算不能为负数");
            if (budget.compareTo(new BigDecimal("9999999999.99")) > 0) throw new BizException("经费预算超出允许范围");
        }
        catch (NumberFormatException e) { throw new BizException("请输入正确的经费预算"); }
        String leaderValue = text(body,"leaderId");
        if (!leaderValue.matches("\\d+")) throw new BizException("请选择有效的项目负责人");
        long leaderId = Long.parseLong(leaderValue);
        Long leaderCount = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE id=? AND status=1", Long.class, leaderId);
        if (leaderCount == null || leaderCount == 0L) throw new BizException("负责人不存在或已停用");
    }

    @DeleteMapping("/delete/{id}") @RequirePerm("project:delete")
    public ApiResponse<Void> delete(@PathVariable String id, HttpServletRequest request) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM paper WHERE project_id=?", Long.class, id) > 0) throw new BizException("该项目仍有关联论文，请先解除论文关联");
        if (jdbc.update("DELETE FROM research_project WHERE project_id=?", id) == 0) throw new BizException("科研项目不存在");
        logService.record("科研项目", "删除", id, request); return ApiResponse.ok();
    }

    @PostMapping("/attachment") @RequirePerm("project:upload")
    public ApiResponse<Map<String, Object>> attachment(@RequestParam String projectId, @RequestParam MultipartFile file, HttpServletRequest request) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM research_project WHERE project_id=?", Long.class, projectId) == 0) throw new BizException("科研项目不存在");
        FileService.StoredFile stored = fileService.store(file, "projects", false);
        jdbc.update("UPDATE research_project SET attachment=?,attachment_name=? WHERE project_id=?", stored.path(), stored.originalName(), projectId);
        logService.record("科研项目", "上传", projectId, request);
        return ApiResponse.ok(Map.of("path", stored.path(), "name", stored.originalName()));
    }

    @DeleteMapping("/attachment/{id}") @RequirePerm("project:upload")
    public ApiResponse<Void> removeAttachment(@PathVariable String id) { jdbc.update("UPDATE research_project SET attachment=NULL,attachment_name=NULL WHERE project_id=?", id); return ApiResponse.ok(); }

    @GetMapping("/attachment/download/{id}") @RequirePerm("project:detail")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        Map<String, Object> project = jdbc.queryForMap("SELECT attachment,attachment_name FROM research_project WHERE project_id=?", id);
        String path = (String) project.get("attachment"); if (path == null) throw new BizException("该项目尚未上传附件");
        String name = Optional.ofNullable((String) project.get("attachment_name")).orElse("project-file");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString()).body(fileService.resource(path));
    }

    @PostMapping("/export") @RequirePerm("project:export")
    public ResponseEntity<byte[]> export(@RequestBody Map<String, Object> body) {
        Where where = where(body);
        List<Map<String, Object>> list = jdbc.queryForList("SELECT p.*,u.real_name AS leader_name FROM research_project p JOIN sys_user u ON u.id=p.leader_id" + where.sql() + " ORDER BY " + order(body), where.args().toArray());
        List<List<Object>> rows = list.stream().map(p -> List.of(p.get("project_id"),p.get("project_name"),p.get("category"),p.get("leader_name"),p.get("start_date"),p.get("end_date"),p.get("budget"),p.get("status"))).toList();
        byte[] bytes = excelService.export("科研项目", new String[]{"项目编号","项目名称","类别","负责人","开始日期","结束日期","预算(万元)","状态"}, rows);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("科研项目.xlsx", StandardCharsets.UTF_8).build().toString()).body(bytes);
    }
}

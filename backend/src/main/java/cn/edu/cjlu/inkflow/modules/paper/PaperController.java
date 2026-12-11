package cn.edu.cjlu.inkflow.modules.paper;

import cn.edu.cjlu.inkflow.common.*;
import cn.edu.cjlu.inkflow.security.RequirePerm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/v1/paper")
public class PaperController {
    private final JdbcTemplate jdbc;
    private final FileService fileService;
    private final LogService logService;
    private final ExcelService excelService;
    public PaperController(JdbcTemplate jdbc, FileService fileService, LogService logService, ExcelService excelService) {
        this.jdbc = jdbc; this.fileService = fileService; this.logService = logService; this.excelService = excelService;
    }
    private String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : String.valueOf(body.get(key)).trim(); }
    private record Where(String sql, List<Object> args) {}
    private Where where(Map<String, Object> body) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1"); List<Object> args = new ArrayList<>();
        String keyword = text(body,"keyword");
        if (!keyword.isEmpty()) { sql.append(" AND (p.title LIKE ? OR p.authors LIKE ?)"); args.add("%"+keyword+"%"); args.add("%"+keyword+"%"); }
        if (!text(body,"year").isEmpty()) { sql.append(" AND p.publication_year=?"); args.add(Integer.valueOf(text(body,"year"))); }
        if (!text(body,"projectId").isEmpty()) { sql.append(" AND p.project_id=?"); args.add(text(body,"projectId")); }
        if (!text(body,"representative").isEmpty()) { sql.append(" AND p.is_representative=?"); args.add("true".equals(text(body,"representative")) || "1".equals(text(body,"representative"))); }
        return new Where(sql.toString(), args);
    }
    private String order(Map<String, Object> body) {
        String field = "create_time".equals(text(body,"sortBy")) ? "p.create_time" : "p.publication_year";
        return field + ("asc".equalsIgnoreCase(text(body,"sortOrder")) ? " ASC" : " DESC") + ",p.paper_id DESC";
    }
    @PostMapping("/page") @RequirePerm("paper:list")
    public ApiResponse<Map<String,Object>> page(@RequestBody Map<String,Object> body) {
        int page = Math.max(1, Integer.parseInt(text(body,"page").isEmpty()?"1":text(body,"page")));
        int size = Math.min(100, Math.max(1, Integer.parseInt(text(body,"size").isEmpty()?"10":text(body,"size"))));
        Where where = where(body);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM paper p"+where.sql(), Long.class, where.args().toArray());
        List<Object> args = new ArrayList<>(where.args()); args.add(size); args.add((page-1)*size);
        List<Map<String,Object>> records = jdbc.queryForList("SELECT p.*,pr.project_name,pr.project_id AS linked_project_id FROM paper p LEFT JOIN research_project pr ON pr.project_id=p.project_id"+where.sql()+" ORDER BY "+order(body)+" LIMIT ? OFFSET ?", args.toArray());
        return ApiResponse.ok(Map.of("records",records,"total",total,"page",page,"size",size));
    }
    @GetMapping("/detail/{id}") @RequirePerm("paper:detail")
    public ApiResponse<Map<String,Object>> detail(@PathVariable Long id) {
        List<Map<String,Object>> list = jdbc.queryForList("SELECT p.*,pr.project_name FROM paper p LEFT JOIN research_project pr ON pr.project_id=p.project_id WHERE p.paper_id=?",id);
        if (list.isEmpty()) throw new BizException("论文不存在"); return ApiResponse.ok(list.get(0));
    }
    @PostMapping("/add") @RequirePerm("paper:add")
    public ApiResponse<Map<String,Object>> add(@RequestBody Map<String,Object> body, HttpServletRequest request) {
        validate(body);
        jdbc.update("INSERT INTO paper(title,authors,journal,publication_year,doi,project_id,file_url,is_representative,abstract,keywords,remark) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                text(body,"title"),text(body,"authors"),text(body,"journal"),year(body),text(body,"doi"),nullable(body,"projectId"),nullable(body,"fileUrl"),bool(body),text(body,"abstract"),text(body,"keywords"),text(body,"remark"));
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
        logService.record("论文成果","新增",String.valueOf(id),request); return ApiResponse.ok(Map.of("paperId",id));
    }
    @PutMapping("/update") @RequirePerm("paper:update")
    public ApiResponse<Void> update(@RequestBody Map<String,Object> body, HttpServletRequest request) {
        validate(body); Long id = Long.valueOf(text(body,"paperId"));
        int changed = jdbc.update("UPDATE paper SET title=?,authors=?,journal=?,publication_year=?,doi=?,project_id=?,file_url=?,is_representative=?,abstract=?,keywords=?,remark=? WHERE paper_id=?",
                text(body,"title"),text(body,"authors"),text(body,"journal"),year(body),text(body,"doi"),nullable(body,"projectId"),nullable(body,"fileUrl"),bool(body),text(body,"abstract"),text(body,"keywords"),text(body,"remark"),id);
        if (changed==0) throw new BizException("论文不存在");
        logService.record("论文成果","编辑",String.valueOf(id),request); return ApiResponse.ok();
    }
    private Integer year(Map<String,Object> body) { return text(body,"publicationYear").isEmpty()?null:Integer.valueOf(text(body,"publicationYear")); }
    private String nullable(Map<String,Object> body,String key) { return text(body,key).isEmpty()?null:text(body,key); }
    private boolean bool(Map<String,Object> body) { return "true".equals(text(body,"isRepresentative")) || "1".equals(text(body,"isRepresentative")); }
    private void validate(Map<String,Object> body) {
        if (text(body,"title").isEmpty() || text(body,"title").length()>200) throw new BizException("论文标题必填且不能超过 200 字");
        if (text(body,"authors").isEmpty() || text(body,"authors").length()>200) throw new BizException("作者列表必填且不能超过 200 字");
        if (text(body,"journal").isEmpty() || text(body,"journal").length()>100) throw new BizException("期刊或会议名称必填且不能超过 100 字");
        Integer year = year(body); if (year==null || year<1900 || year>Calendar.getInstance().get(Calendar.YEAR)+1) throw new BizException("请输入合理的发表年份");
        if (text(body,"doi").length()>50) throw new BizException("DOI 号不能超过 50 个字符");
        if (text(body,"keywords").length()>500) throw new BizException("关键词不能超过 500 字");
        if (text(body,"remark").length()>500) throw new BizException("备注不能超过 500 字");
        if (text(body,"abstract").length()>5000) throw new BizException("摘要不能超过 5000 字");
        String projectId = nullable(body,"projectId");
        if (projectId!=null && jdbc.queryForObject("SELECT COUNT(*) FROM research_project WHERE project_id=?",Long.class,projectId)==0) throw new BizException("所属科研项目不存在");
        String url = nullable(body,"fileUrl");
        if (url!=null && url.length()>200) throw new BizException("PDF 全文链接不能超过 200 个字符");
        if (url!=null && !url.startsWith("https://") && !url.startsWith("http://") && !url.startsWith("papers/")) throw new BizException("PDF 全文链接格式不正确");
    }
    @DeleteMapping("/delete/{id}") @RequirePerm("paper:delete")
    public ApiResponse<Void> delete(@PathVariable Long id,HttpServletRequest request) {
        if (jdbc.update("DELETE FROM paper WHERE paper_id=?",id)==0) throw new BizException("论文不存在");
        logService.record("论文成果","删除",String.valueOf(id),request); return ApiResponse.ok();
    }
    @PostMapping("/file") @RequirePerm("paper:upload")
    public ApiResponse<Map<String,Object>> upload(@RequestParam Long paperId,@RequestParam MultipartFile file,HttpServletRequest request) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM paper WHERE paper_id=?",Long.class,paperId)==0) throw new BizException("论文不存在");
        FileService.StoredFile stored=fileService.store(file,"papers",true);
        jdbc.update("UPDATE paper SET file_url=?,file_original_name=?,file_size=? WHERE paper_id=?",stored.path(),stored.originalName(),stored.size(),paperId);
        logService.record("论文成果","上传",String.valueOf(paperId),request);
        return ApiResponse.ok(Map.of("path",stored.path(),"name",stored.originalName(),"size",stored.size()));
    }
    @DeleteMapping("/file/{id}") @RequirePerm("paper:upload")
    public ApiResponse<Void> removeFile(@PathVariable Long id) { jdbc.update("UPDATE paper SET file_url=NULL,file_original_name=NULL,file_size=NULL WHERE paper_id=?",id); return ApiResponse.ok(); }
    @GetMapping("/file/download/{id}") @RequirePerm("paper:detail")
    public ResponseEntity<?> download(@PathVariable Long id) {
        Map<String,Object> paper=jdbc.queryForMap("SELECT file_url,file_original_name FROM paper WHERE paper_id=?",id);
        String path=(String)paper.get("file_url"); if(path==null) throw new BizException("该论文尚未提供 PDF 全文");
        if(path.startsWith("http")) return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(path)).build();
        String name=Optional.ofNullable((String)paper.get("file_original_name")).orElse("paper.pdf");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(name,StandardCharsets.UTF_8).build().toString()).body(fileService.resource(path));
    }
    @GetMapping("/file/preview/{id}") @RequirePerm("paper:detail")
    public ResponseEntity<Resource> preview(@PathVariable Long id) {
        String path=jdbc.queryForObject("SELECT file_url FROM paper WHERE paper_id=?",String.class,id);
        if(path==null || path.startsWith("http")) throw new BizException("该论文没有可预览的本地 PDF");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,"inline").body(fileService.resource(path));
    }
    @PostMapping("/export") @RequirePerm("paper:export")
    public ResponseEntity<byte[]> export(@RequestBody Map<String,Object> body) {
        Where where=where(body);
        List<Map<String,Object>> list=jdbc.queryForList("SELECT p.*,pr.project_name FROM paper p LEFT JOIN research_project pr ON pr.project_id=p.project_id"+where.sql()+" ORDER BY "+order(body),where.args().toArray());
        List<List<Object>> rows=list.stream().map(p -> Arrays.asList(p.get("title"),p.get("authors"),p.get("journal"),p.get("publication_year"),p.get("doi"),p.get("project_name"),Boolean.TRUE.equals(p.get("is_representative"))?"是":"否")).toList();
        byte[] bytes=excelService.export("论文成果",new String[]{"论文标题","作者","期刊/会议","发表年份","DOI","所属项目","代表性成果"},rows);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("论文成果.xlsx",StandardCharsets.UTF_8).build().toString()).body(bytes);
    }
}

package cn.edu.cjlu.inkflow.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Service
public class FileService {
    private final Path root;
    public FileService(@Value("${app.storage}") String storage) throws IOException {
        root = Path.of(storage).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }
    public record StoredFile(String path, String originalName, long size) {}
    public StoredFile store(MultipartFile file, String folder, boolean pdfOnly) {
        if (file == null || file.isEmpty()) throw new BizException("请选择要上传的文件");
        String original = file.getOriginalFilename() == null ? "file" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        Set<String> allowed = pdfOnly ? Set.of("pdf") : Set.of("pdf", "doc", "docx");
        if (!allowed.contains(ext)) throw new BizException(pdfOnly ? "论文附件仅支持 PDF" : "附件仅支持 PDF、DOC、DOCX");
        if (file.getSize() > 50 * 1024 * 1024) throw new BizException("文件不能超过 50MB");
        if (original.length() > 255) throw new BizException("附件文件名过长");
        if (!Set.of("papers", "projects").contains(folder)) throw new BizException("附件存储目录不正确");
        try (java.io.InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            boolean pdf = header.length >= 4 && header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46;
            boolean officeZip = header.length >= 2 && header[0] == 0x50 && header[1] == 0x4B;
            boolean legacyDoc = header.length >= 8 && (header[0] & 0xFF) == 0xD0 && (header[1] & 0xFF) == 0xCF && header[2] == 0x11 && header[3] == (byte) 0xE0;
            boolean valid = switch (ext) { case "pdf" -> pdf; case "docx" -> officeZip; case "doc" -> legacyDoc; default -> false; };
            if (!valid) throw new BizException("文件内容与扩展名不一致，请上传有效文档");
        } catch (IOException e) { throw new BizException("无法读取上传文件"); }
        String relative = folder + "/" + UUID.randomUUID() + "." + ext;
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) throw new BizException("附件存储路径不正确");
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
            return new StoredFile(relative, original, file.getSize());
        } catch (IOException e) { throw new BizException("文件保存失败，请重试"); }
    }
    public Resource resource(String relative) {
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) throw new BizException("附件文件不存在");
        return new FileSystemResource(path);
    }
}

package cn.edu.cjlu.inkflow.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final LogService logService;
    public GlobalExceptionHandler(LogService logService) { this.logService = logService; }

    @ExceptionHandler(BizException.class)
    public ApiResponse<Void> biz(BizException e) { return ApiResponse.error(400, e.getMessage()); }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class, IllegalArgumentException.class})
    public ApiResponse<Void> badRequest(Exception e) { return ApiResponse.error(400, "请求参数不完整或格式不正确"); }

    @ExceptionHandler(DuplicateKeyException.class)
    public ApiResponse<Void> duplicate(DuplicateKeyException e) { return ApiResponse.error(409, "编号、用户名或权限标识已存在，请检查后重试"); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ApiResponse<Void> integrity(DataIntegrityViolationException e) { return ApiResponse.error(400, "数据不符合长度、关联关系或必填约束"); }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ApiResponse<Void> fileLimit(MaxUploadSizeExceededException e) { return ApiResponse.error(400, "文件不能超过 50MB"); }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> unknown(Exception e, HttpServletRequest request) {
        logService.failure("系统", "异常", request, e.getMessage());
        e.printStackTrace();
        return ApiResponse.error(500, "操作未完成，请稍后重试");
    }
}

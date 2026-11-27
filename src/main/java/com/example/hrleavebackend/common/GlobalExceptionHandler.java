package com.example.hrleavebackend.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.util.LinkedHashMap;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(AppException.class)
    ResponseEntity<ApiError> business(AppException e) { return ResponseEntity.status(e.getStatus()).body(new ApiError(e.getCode(), e.getMessage())); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        var fields = new LinkedHashMap<String, String>();
        e.getBindingResult().getFieldErrors().forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_ERROR", "Dữ liệu không hợp lệ", fields));
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> invalidInput(Exception e) { return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", "Kiểu dữ liệu hoặc JSON không hợp lệ")); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> duplicate(DataIntegrityViolationException e) { return ResponseEntity.status(409).body(new ApiError("DATA_CONFLICT", "Dữ liệu trùng hoặc vi phạm ràng buộc")); }
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<ApiError> concurrent(ConcurrencyFailureException e) { return ResponseEntity.status(409).body(new ApiError("CONCURRENT_UPDATE", "Dữ liệu vừa được cập nhật, vui lòng tải lại")); }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMethod(Exception e) { return ResponseEntity.status(405).body(new ApiError("METHOD_NOT_ALLOWED", "HTTP method không được hỗ trợ")); }
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMedia(Exception e) { return ResponseEntity.status(415).body(new ApiError("UNSUPPORTED_MEDIA_TYPE", "Vui lòng gửi dữ liệu dạng JSON")); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden(AccessDeniedException e) { return ResponseEntity.status(403).body(new ApiError("FORBIDDEN", "Bạn không có quyền thực hiện thao tác này")); }
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> missing(NoResourceFoundException e) { return ResponseEntity.status(404).body(new ApiError("NOT_FOUND", "Không tìm thấy tài nguyên")); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception e) {
        // Do not include request bodies, passwords or bearer tokens in logs.
        log.error("Unhandled application failure: {}", e.getClass().getSimpleName());
        return ResponseEntity.internalServerError().body(new ApiError("INTERNAL_ERROR", "Có lỗi hệ thống, vui lòng thử lại"));
    }
}

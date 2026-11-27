package com.example.hrleavebackend.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AppException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    public AppException(HttpStatus status, String code, String message) { super(message); this.status = status; this.code = code; }
    public static AppException badRequest(String code, String message) { return new AppException(HttpStatus.BAD_REQUEST, code, message); }
    public static AppException conflict(String code, String message) { return new AppException(HttpStatus.CONFLICT, code, message); }
    public static AppException notFound(String name) { return new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy " + name); }
    public static AppException forbidden() { return new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này"); }
}

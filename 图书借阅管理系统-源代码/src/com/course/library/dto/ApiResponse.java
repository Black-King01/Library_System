package com.course.library.dto;


/** 两个只读JSON接口共用的响应封装。 */
public final class ApiResponse<T> {
    private final String code, message;
    private final T data;
    private ApiResponse(String code, String message, T data) {
        this.code = java.util.Objects.requireNonNull(code);
        this.message = java.util.Objects.requireNonNull(message); this.data = data;
    }
    public static <T> ApiResponse<T> success(T data) { return new ApiResponse<>("OK", "查询成功", data); }
    public static <T> ApiResponse<T> error(String code, String message) {
        if ("OK".equals(code)) throw new IllegalArgumentException("Error cannot use OK");
        return new ApiResponse<>(code, message, null);
    }
    public String getCode() { return code; }
    public String getMessage() { return message; }
    public T getData() { return data; }
}

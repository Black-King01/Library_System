package com.course.library.service;

/** 可安全展示的业务错误；不保存原始SQL、口令或连接异常message。 */
public final class BusinessException extends RuntimeException {
    private final int status;
    public BusinessException(int status,String message) { super(message);this.status=status; }
    public int getStatus() { return status; }
    public String getCode() {
        return switch(status) { case 400,405,415->"VALIDATION_ERROR";case 403->"FORBIDDEN";case 404->"NOT_FOUND";case 409->"CONFLICT";default->"INTERNAL_ERROR"; };
    }
}

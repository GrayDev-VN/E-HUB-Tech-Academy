package com.ehub.exception;

import lombok.Getter;

@Getter
public class BaseException extends RuntimeException{
    private final ErrorCode errorCode;

    public BaseException(ErrorCode errorCode){
        super(errorCode.getMessage()); // Lưu nội dung message("Danh mục không tồn tại") vào phần mesage của exception cha
        this.errorCode = errorCode;
    }
}

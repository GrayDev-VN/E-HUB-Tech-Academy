package com.ehub.common;


import com.fasterxml.jackson.annotation.JsonInclude;

// Yêu cầu Jackson không đưa các trường có giá trị null vào JSON
@JsonInclude(JsonInclude.Include.NON_NULL)
// tại sao lại là kiểu dữ liệu generic vì result có thể trả ra các giá trị khác nhau nên mình sài T thôi
public record ApiResponse<T>(
        int code,
        String message,
        T result
) {
    public static <T> ApiResponse<T> success( T result) {
        return new ApiResponse<>(1000, "Success", result);
    }

    public static <T> ApiResponse<T> error( int code, String message) {
        return new ApiResponse<>(code, message, null);
    }

}

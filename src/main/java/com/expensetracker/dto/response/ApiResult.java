package com.expensetracker.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResult<T> {

    private final boolean success;
    private final String message;
    private final T data;

    @Builder.Default
    private final LocalDateTime timestamp = LocalDateTime.now();

    public static <T> ApiResult<T> success(String message, T data) {
        return ApiResult.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .build();
    }

    public static <T> ApiResult<T> success(String message) {
        return success(message, null);
    }

    public static <T> ApiResult<T> error(String message) {
        return error(message, null);
    }

    public static <T> ApiResult<T> error(String message, T data) {
        return ApiResult.<T>builder()
                .success(false)
                .message(message)
                .data(data)
                .build();
    }
}
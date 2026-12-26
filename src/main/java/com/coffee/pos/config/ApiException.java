package com.coffee.pos.config;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** 訊息會原樣回給用戶端，不要放入內部細節。 */
@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}

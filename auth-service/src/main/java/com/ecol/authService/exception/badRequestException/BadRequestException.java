package com.ecol.authService.exception.badRequestException;

import com.ecol.authService.exception.apiException.ApiException;
import org.springframework.http.HttpStatus;

import java.io.Serial;

public class BadRequestException extends ApiException {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE = "Bad Request Exception";

    public BadRequestException() {
        super(HttpStatus.BAD_REQUEST, DEFAULT_MESSAGE);
    }

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public BadRequestException(Throwable cause) {
        super(HttpStatus.BAD_REQUEST, DEFAULT_MESSAGE, cause);
    }

    public BadRequestException(String message, Throwable cause) {
        super(HttpStatus.BAD_REQUEST, message, cause);
    }
}
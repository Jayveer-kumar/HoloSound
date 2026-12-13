package com.spatialaudio.converter.exception;

import org.springframework.http.HttpStatus;

/** An error the client should see, with the HTTP status to use. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }

    public static ApiException badRequest(String m) {
        return new ApiException(HttpStatus.BAD_REQUEST, m);
    }

    public static ApiException notFound(String m) {
        return new ApiException(HttpStatus.NOT_FOUND, m);
    }

    public static ApiException conflict(String m) {
        return new ApiException(HttpStatus.CONFLICT, m);
    }

    public static ApiException tooMany(String m) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, m);
    }
}

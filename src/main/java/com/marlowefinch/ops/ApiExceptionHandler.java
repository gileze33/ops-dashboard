package com.marlowefinch.ops;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** The HTTP shape of API errors. */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Always JSON, whatever the client's Accept header says: with content negotiation a
     * client sending e.g. {@code Accept: text/html} got a 500 instead of the 400.
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Map<String, List<String>>> invalidRequest(InvalidRequestException e) {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("errors", e.errors()));
    }
}

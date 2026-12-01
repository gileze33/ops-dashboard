package com.marlowefinch.ops;

import java.util.List;

/** Bad request parameters; mapped to a 400 with {@code {"errors": [...]}} by {@link ApiExceptionHandler}. */
public class InvalidRequestException extends RuntimeException {

    private final List<String> errors;

    public InvalidRequestException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}

package org.personalprojects.executionengine.service.exceptions;

public class InvalidRunDetailsException extends RuntimeException {

    public InvalidRunDetailsException(String message) {
        super(message);
    }

    public InvalidRunDetailsException(String message, Throwable cause) {
        super(message, cause);
    }
}

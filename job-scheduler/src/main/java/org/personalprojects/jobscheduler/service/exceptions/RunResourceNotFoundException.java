package org.personalprojects.jobscheduler.service.exceptions;

public class RunResourceNotFoundException extends RuntimeException {

    public RunResourceNotFoundException(String message) {
        super(message);
    }
}

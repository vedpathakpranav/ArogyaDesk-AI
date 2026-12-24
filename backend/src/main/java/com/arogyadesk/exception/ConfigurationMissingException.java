package com.arogyadesk.exception;

import org.springframework.http.HttpStatus;

public class ConfigurationMissingException extends ApiException {
    public ConfigurationMissingException(String message) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE);
    }
}

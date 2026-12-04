package com.example.spacecatsmarket.exception;

public class FeatureNotAvailableException extends RuntimeException {
    public FeatureNotAvailableException(String feature) {
        super("Feature is not available: " + feature);
    }
}

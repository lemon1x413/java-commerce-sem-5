package com.example.spacecatsmarket.exception;

import java.util.UUID;

/** A request body points at a category or product that does not exist (a 400, unlike a missing URL resource). */
public class UnknownReferenceException extends RuntimeException {

    private final String kind;

    public UnknownReferenceException(String kind, UUID id) {
        super("Unknown " + kind + " with id: " + id);
        this.kind = kind;
    }

    public String getKind() {
        return kind;
    }
}

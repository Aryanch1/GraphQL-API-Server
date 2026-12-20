package com.aryanmouli.graphqlapi.service;

/** Thrown when an id in a query or mutation does not exist. Mapped to a NOT_FOUND GraphQL error. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);
    }
}

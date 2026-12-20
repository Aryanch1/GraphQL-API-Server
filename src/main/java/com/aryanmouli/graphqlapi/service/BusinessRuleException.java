package com.aryanmouli.graphqlapi.service;

/** Thrown when input is well-formed but breaks a domain rule. Mapped to a BAD_REQUEST GraphQL error. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}

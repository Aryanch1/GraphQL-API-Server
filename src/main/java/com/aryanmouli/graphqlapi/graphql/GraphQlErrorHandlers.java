package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.service.BusinessRuleException;
import com.aryanmouli.graphqlapi.service.ResourceNotFoundException;
import graphql.GraphQLError;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolationException;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;

import java.util.stream.Collectors;

/**
 * Turns domain exceptions into proper GraphQL errors with a stable
 * classification clients can branch on (NOT_FOUND, BAD_REQUEST) instead of
 * leaking stack traces as INTERNAL_ERROR.
 */
@ControllerAdvice(annotations = Controller.class)
public class GraphQlErrorHandlers {

    @GraphQlExceptionHandler
    public GraphQLError handleNotFound(ResourceNotFoundException ex, DataFetchingEnvironment env) {
        return GraphQLError.newError()
                .errorType(ErrorType.NOT_FOUND)
                .message(ex.getMessage())
                .path(env.getExecutionStepInfo().getPath())
                .location(env.getField().getSourceLocation())
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleBusinessRule(BusinessRuleException ex, DataFetchingEnvironment env) {
        return GraphQLError.newError()
                .errorType(ErrorType.BAD_REQUEST)
                .message(ex.getMessage())
                .path(env.getExecutionStepInfo().getPath())
                .location(env.getField().getSourceLocation())
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleValidation(ConstraintViolationException ex, DataFetchingEnvironment env) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> {
                    String path = v.getPropertyPath().toString();
                    String field = path.substring(path.lastIndexOf('.') + 1);
                    return field + ": " + v.getMessage();
                })
                .sorted()
                .collect(Collectors.joining("; "));
        return GraphQLError.newError()
                .errorType(ErrorType.BAD_REQUEST)
                .message("Validation failed: " + message)
                .path(env.getExecutionStepInfo().getPath())
                .location(env.getField().getSourceLocation())
                .build();
    }
}

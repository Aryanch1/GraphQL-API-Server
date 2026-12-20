package com.aryanmouli.graphqlapi.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Shared page/size validation so every list query behaves the same way. */
public final class Pagination {

    public static final int MAX_SIZE = 100;

    private Pagination() {
    }

    public static PageRequest of(int page, int size) {
        if (page < 0) {
            throw new BusinessRuleException("page must be 0 or greater");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new BusinessRuleException("size must be between 1 and " + MAX_SIZE);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }
}

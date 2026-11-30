package com.zyra.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.zyra.exception.BadRequestException;

public final class PaginationUtils {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public static final Sort DEFAULT_DETERMINISTIC_SORT = Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id")
    );

    private PaginationUtils() {
        // Utility class
    }

    public static void validate(int page, int size) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be less than zero");
        }
        if (size < 1) {
            throw new BadRequestException("Page size must not be less than one");
        }
        if (size > MAX_SIZE) {
            throw new BadRequestException("Page size must not exceed " + MAX_SIZE);
        }
    }

    public static Pageable createPageRequest(int page, int size) {
        return createPageRequest(page, size, DEFAULT_DETERMINISTIC_SORT);
    }

    public static Pageable createPageRequest(int page, int size, Sort sort) {
        validate(page, size);
        Sort effectiveSort = (sort != null) ? sort : DEFAULT_DETERMINISTIC_SORT;
        return PageRequest.of(page, size, effectiveSort);
    }
}

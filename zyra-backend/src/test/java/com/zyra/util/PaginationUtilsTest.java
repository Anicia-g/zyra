package com.zyra.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.zyra.exception.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginationUtilsTest {

    @Test
    @DisplayName("Valid page and size creates PageRequest with deterministic sort")
    void validPageAndSize() {
        Pageable pageable = PaginationUtils.createPageRequest(0, 20);

        assertNotNull(pageable);
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());

        Sort.Order createdAtOrder = pageable.getSort().getOrderFor("createdAt");
        assertNotNull(createdAtOrder);
        assertTrue(createdAtOrder.isDescending());

        Sort.Order idOrder = pageable.getSort().getOrderFor("id");
        assertNotNull(idOrder);
        assertTrue(idOrder.isDescending());
    }

    @Test
    @DisplayName("Valid boundary values 0 and max size 100 pass validation")
    void validBoundaryValues() {
        assertDoesNotThrow(() -> PaginationUtils.validate(0, 1));
        assertDoesNotThrow(() -> PaginationUtils.validate(0, 100));
        assertDoesNotThrow(() -> PaginationUtils.validate(5, 50));
    }

    @Test
    @DisplayName("Negative page index throws BadRequestException")
    void negativePageThrowsBadRequest() {
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> PaginationUtils.validate(-1, 20)
        );
        assertEquals("Page index must not be less than zero", ex.getMessage());
    }

    @Test
    @DisplayName("Zero size throws BadRequestException")
    void zeroSizeThrowsBadRequest() {
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> PaginationUtils.validate(0, 0)
        );
        assertEquals("Page size must not be less than one", ex.getMessage());
    }

    @Test
    @DisplayName("Negative size throws BadRequestException")
    void negativeSizeThrowsBadRequest() {
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> PaginationUtils.validate(0, -5)
        );
        assertEquals("Page size must not be less than one", ex.getMessage());
    }

    @Test
    @DisplayName("Size exceeding 100 throws BadRequestException")
    void sizeExceedingMaxThrowsBadRequest() {
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> PaginationUtils.validate(0, 101)
        );
        assertEquals("Page size must not exceed 100", ex.getMessage());
    }

    @Test
    @DisplayName("Custom sort is honored while parameters are validated")
    void customSortHonored() {
        Sort customSort = Sort.by(Sort.Direction.ASC, "caption");
        Pageable pageable = PaginationUtils.createPageRequest(2, 15, customSort);

        assertEquals(2, pageable.getPageNumber());
        assertEquals(15, pageable.getPageSize());
        assertEquals(customSort, pageable.getSort());
    }
}

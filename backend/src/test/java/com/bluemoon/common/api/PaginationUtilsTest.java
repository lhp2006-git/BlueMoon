package com.bluemoon.common.api;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationUtilsTest {

    @Test
    void of_shouldEnforceSafeBoundsAndSortWhitelist() {
        Pageable pageable = PaginationUtils.of(
                -5, 500, "maliciousField", "asc",
                Set.of("createdAt", "apartmentCode"), "createdAt"
        );

        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(PaginationUtils.MAX_SIZE);
        Sort.Order order = pageable.getSort().getOrderFor("createdAt");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void pageResponseFrom_shouldMapMetadataCorrectly() {
        Pageable pageable = PaginationUtils.of(0, 10, "createdAt", "desc", Set.of("createdAt"), "createdAt");
        PageResponse<String> response = PageResponse.from(new PageImpl<>(List.of("A", "B"), pageable, 2));

        assertThat(response.content()).containsExactly("A", "B");
        assertThat(response.totalElements()).isEqualTo(2);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }
}

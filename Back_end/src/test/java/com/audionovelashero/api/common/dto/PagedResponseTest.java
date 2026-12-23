package com.audionovelashero.api.common.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PagedResponseTest {

    @Test
    void fromTranslatesZeroBasedSpringPageToOneBasedPage() {
        List<String> content = List.of("obra-1", "obra-2");
        Page<String> springPage = new PageImpl<>(content, PageRequest.of(0, 10), 25);

        PagedResponse<String> response = PagedResponse.from(springPage);

        assertThat(response.items()).containsExactly("obra-1", "obra-2");
        assertThat(response.total()).isEqualTo(25L);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.pageSize()).isEqualTo(10);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void fromTranslatesSubsequentPageNumbersCorrectly() {
        Page<String> springPage = new PageImpl<>(List.of("obra-21"), PageRequest.of(2, 10), 21);

        PagedResponse<String> response = PagedResponse.from(springPage);

        assertThat(response.page()).isEqualTo(3);
        assertThat(response.pageSize()).isEqualTo(10);
        assertThat(response.total()).isEqualTo(21L);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void itemsListIsDefensivelyCopiedAndImmutable() {
        List<String> mutableSource = new ArrayList<>(List.of("a", "b"));
        PagedResponse<String> response = new PagedResponse<>(mutableSource, 2, 1, 10, 1);

        mutableSource.add("c");

        assertThat(response.items()).containsExactly("a", "b");
        assertThatThrownBy(() -> response.items().add("d"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNullArguments() {
        assertThatThrownBy(() -> PagedResponse.from(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PagedResponse<>(null, 0, 1, 10, 0))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void toPageableClampsPageBelowOneToOne() {
        Pageable fromZero = PaginationUtils.toPageable(0, 10, Sort.unsorted());
        Pageable fromNegative = PaginationUtils.toPageable(-5, 10, Sort.unsorted());

        assertThat(fromZero.getPageNumber()).isEqualTo(0);
        assertThat(fromNegative.getPageNumber()).isEqualTo(0);
    }

    @Test
    void toPageableUsesDefaultPageSizeWhenBelowOne() {
        Pageable fromZero = PaginationUtils.toPageable(1, 0, Sort.unsorted());
        Pageable fromNegative = PaginationUtils.toPageable(1, -10, Sort.unsorted());

        assertThat(fromZero.getPageSize()).isEqualTo(PaginationUtils.DEFAULT_PAGE_SIZE);
        assertThat(fromNegative.getPageSize()).isEqualTo(PaginationUtils.DEFAULT_PAGE_SIZE);
    }

    @Test
    void toPageableCapsPageSizeAtMaximum() {
        Pageable pageable = PaginationUtils.toPageable(1, 100, Sort.unsorted());

        assertThat(pageable.getPageSize()).isEqualTo(PaginationUtils.MAX_PAGE_SIZE);
    }

    @Test
    void toPageableConvertsOneBasedPageAndHandlesNullSort() {
        Pageable unsorted = PaginationUtils.toPageable(3, 12, null);
        Sort sort = Sort.by(Sort.Direction.DESC, "publishedAt");
        Pageable sorted = PaginationUtils.toPageable(2, 50, sort);

        assertThat(unsorted.getPageNumber()).isEqualTo(2);
        assertThat(unsorted.getPageSize()).isEqualTo(12);
        assertThat(unsorted.getSort()).isEqualTo(Sort.unsorted());

        assertThat(sorted.getPageNumber()).isEqualTo(1);
        assertThat(sorted.getPageSize()).isEqualTo(50);
        assertThat(sorted.getSort()).isEqualTo(sort);
    }
}

package com.company.ecommerce.common.response;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Paginated response DTO — wraps Spring's Page<T> into a clean API format.
 *
 * JSON output:
 * {
 *   "content":       [...],
 *   "page":          0,
 *   "size":          20,
 *   "totalElements": 150,
 *   "totalPages":    8,
 *   "first":         true,
 *   "last":          false,
 *   "hasNext":       true,
 *   "hasPrevious":   false
 * }
 *
 * MERN equivalent: what you manually construct in Express:
 *   res.json({
 *     data:       users,
 *     pagination: {
 *       total:      150,
 *       page:       1,
 *       perPage:    20,
 *       totalPages: 8,
 *       hasNext:    true,
 *       hasPrev:    false
 *     }
 *   });
 *
 * Spring's Page object has all this data — we just reshape it for the API.
 */
@Getter
@Builder
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;
    private boolean hasNext;
    private boolean hasPrevious;

    /**
     * Static factory: convert Spring Page → our PageResponse
     *
     * Usage: PageResponse.from(usersPage)
     *
     * The <T> before PageResponse<T> declares this as a generic static method.
     * It can be called with any Page type: Page<UserResponse>, Page<ProductResponse>
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return PageResponse.<T>builder()
            .content(page.getContent())
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .first(page.isFirst())
            .last(page.isLast())
            .hasNext(page.hasNext())
            .hasPrevious(page.hasPrevious())
            .build();
    }
}

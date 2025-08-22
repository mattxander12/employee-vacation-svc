package com.mar.employees.web.v1.dto;

import java.util.List;
import java.util.UUID;

/**
 * Generic response wrapper for slice-based pagination.
 * <p>
 * A {@code SliceResponse} contains:
 * <ul>
 *   <li><code>items</code> – the current page of items</li>
 *   <li><code>nextCursor</code> – the identifier to request the next slice, or {@code null} if there are no more items</li>
 *   <li><code>limit</code> – the maximum number of items requested per page</li>
 * </ul>
 *
 * @param <T> the type of elements in the response
 */
public record SliceResponse<T>(
        List<T> items,
        UUID nextCursor,
        int limit
) { }
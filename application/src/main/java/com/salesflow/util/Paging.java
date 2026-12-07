package com.salesflow.util;

import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Paging {
    public static final int PAGE_SIZE = 15;
    private Paging() {}

    /** Page request with a whitelisted sort column (prevents sorting by arbitrary properties). */
    public static Pageable of(int page, String sort, String dir, Set<String> allowed, String defaultSort) {
        String col = sort != null && allowed.contains(sort) ? sort : defaultSort;
        Sort.Direction d = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        if (sort == null || !allowed.contains(sort)) d = Sort.Direction.DESC;
        return PageRequest.of(Math.max(0, page), PAGE_SIZE, Sort.by(d, col).and(Sort.by(Sort.Direction.DESC, "id")));
    }
}

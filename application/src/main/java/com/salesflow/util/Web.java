package com.salesflow.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.util.UriUtils;
import java.nio.charset.StandardCharsets;

public final class Web {
    private Web() {}

    /** Re-builds a query string from request params (without the excluded keys), URL-encoded. */
    public static String qs(Map<String, String> params, String... exclude) {
        Set<String> skip = new HashSet<>(Arrays.asList(exclude));
        return params.entrySet().stream()
                .filter(e -> !skip.contains(e.getKey()) && e.getValue() != null && !e.getValue().isBlank())
                .map(e -> UriUtils.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + UriUtils.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}

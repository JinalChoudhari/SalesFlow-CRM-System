package com.salesflow.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/** Exposed to templates as @json, used to hand chart data to the front end via data-* attributes. */
@Component("json")
public class JsonUtil {
    private final ObjectMapper mapper;
    public JsonUtil(ObjectMapper mapper) { this.mapper = mapper; }

    public String write(Object o) {
        try { return mapper.writeValueAsString(o); } catch (Exception e) { return "{}"; }
    }
}

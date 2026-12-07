package com.salesflow.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the small JSON structures read by static/js/app.js (Chart.js). */
public final class Charts {
    private Charts() {}

    public static Map<String, Object> simple(String type, String label, List<String> labels, List<? extends Number> values) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("labels", labels);
        List<Map<String, Object>> ds = new ArrayList<>();
        ds.add(dataset(label, values));
        m.put("datasets", ds);
        return m;
    }

    public static Map<String, Object> two(String type, String l1, List<? extends Number> v1, String l2, List<? extends Number> v2, List<String> labels) {
        Map<String, Object> m = simple(type, l1, labels, v1);
        @SuppressWarnings("unchecked") List<Map<String, Object>> ds = (List<Map<String, Object>>) m.get("datasets");
        ds.add(dataset(l2, v2));
        return m;
    }

    private static Map<String, Object> dataset(String label, List<? extends Number> values) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("label", label);
        d.put("data", values);
        return d;
    }

    /** "PROPOSAL_NEGOTIATION" -> "Proposal Negotiation"; other text is returned unchanged. */
    public static String pretty(Object key) {
        if (key == null) return "-";
        String s = key.toString();
        if (!s.matches("[A-Z0-9_]+")) return s;
        StringBuilder sb = new StringBuilder();
        for (String part : s.split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(part.charAt(0)).append(part.substring(1).toLowerCase());
        }
        return sb.toString();
    }
}

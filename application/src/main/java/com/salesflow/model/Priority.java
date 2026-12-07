package com.salesflow.model;

public enum Priority {
    HIGH("High", "danger"), MEDIUM("Medium", "warning"), LOW("Low", "secondary");
    private final String label; private final String badge;
    Priority(String label, String badge) { this.label = label; this.badge = badge; }
    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}

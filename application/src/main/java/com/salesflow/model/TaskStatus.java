package com.salesflow.model;

public enum TaskStatus {
    PENDING("Pending", "secondary"), IN_PROGRESS("In Progress", "info"),
    COMPLETED("Completed", "success"), CANCELLED("Cancelled", "dark");
    private final String label; private final String badge;
    TaskStatus(String label, String badge) { this.label = label; this.badge = badge; }
    public String getLabel() { return label; }
    public String getBadge() { return badge; }
    public boolean isOpen() { return this == PENDING || this == IN_PROGRESS; }
}

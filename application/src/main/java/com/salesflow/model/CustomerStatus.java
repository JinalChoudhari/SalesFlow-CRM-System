package com.salesflow.model;

public enum CustomerStatus {
    NEW("New", "info"), ACTIVE("Active", "success"), REGULAR("Regular", "primary"),
    HIGH_VALUE("High-Value", "warning"), INACTIVE("Inactive", "secondary");
    private final String label; private final String badge;
    CustomerStatus(String label, String badge) { this.label = label; this.badge = badge; }
    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}

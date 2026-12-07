package com.salesflow.model;

public enum QuotationStatus {
    DRAFT("Draft", "secondary"), SENT("Sent", "info"), ACCEPTED("Accepted", "success"),
    REJECTED("Rejected", "danger"), EXPIRED("Expired", "dark");
    private final String label; private final String badge;
    QuotationStatus(String label, String badge) { this.label = label; this.badge = badge; }
    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}

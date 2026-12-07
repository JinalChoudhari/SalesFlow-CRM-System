package com.salesflow.model;

public enum LeadStatus {
    NEW("New", "secondary"), CONTACTED("Contacted", "info"), QUALIFIED("Qualified", "primary"),
    PROPOSAL_NEGOTIATION("Proposal/Negotiation", "warning"), CONVERTED("Converted", "success"),
    LOST("Lost", "danger"), DISQUALIFIED("Disqualified", "dark");

    private final String label; private final String badge;
    LeadStatus(String label, String badge) { this.label = label; this.badge = badge; }
    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}

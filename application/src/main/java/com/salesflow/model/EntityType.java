package com.salesflow.model;

public enum EntityType {
    LEAD("Lead", "/leads/"), CUSTOMER("Customer", "/customers/"), DEAL("Deal", "/deals/"),
    QUOTATION("Quotation", "/quotations/"), TASK("Task", "/tasks/");
    private final String label; private final String path;
    EntityType(String label, String path) { this.label = label; this.path = path; }
    public String getLabel() { return label; }
    public String url(Long id) { return id == null ? "/dashboard" : path + id; }
}

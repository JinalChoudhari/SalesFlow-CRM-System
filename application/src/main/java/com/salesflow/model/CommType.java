package com.salesflow.model;

public enum CommType {
    CALL("Call", "telephone"), EMAIL("Email", "envelope"), MEETING("Meeting", "people"),
    DEMO("Demo", "easel"), NOTE("Note", "journal-text"), SYSTEM("System", "gear");
    private final String label; private final String icon;
    CommType(String label, String icon) { this.label = label; this.icon = icon; }
    public String getLabel() { return label; }
    public String getIcon() { return icon; }
}

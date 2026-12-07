package com.salesflow.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "lookup_values")
public class LookupValue {
    public static final String INDUSTRY = "INDUSTRY";
    public static final String TASK_TYPE = "TASK_TYPE";
    public static final String LOSS_REASON = "LOSS_REASON";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String category;
    private String label;
    private boolean active = true;
}

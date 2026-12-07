package com.salesflow.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "roles")
public class Role {
    public static final String ADMIN = "ADMIN";
    public static final String MANAGER = "SALES_MANAGER";
    public static final String EXECUTIVE = "SALES_EXECUTIVE";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String roleName;
    private String description;
}

package com.salesflow.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "pipeline_stages")
public class PipelineStage {
    public static final String OPEN = "OPEN";
    public static final String WON = "WON";
    public static final String LOST = "LOST";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private int defaultProbability;
    private int position;
    private String stageType = OPEN;
    private boolean active = true;

    public boolean isOpenStage() { return OPEN.equals(stageType); }
    public boolean isWon() { return WON.equals(stageType); }
    public boolean isLost() { return LOST.equals(stageType); }
}

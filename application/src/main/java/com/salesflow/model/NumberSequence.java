package com.salesflow.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "number_sequences")
public class NumberSequence {
    @Id
    private String seqName;
    private long nextVal;
}

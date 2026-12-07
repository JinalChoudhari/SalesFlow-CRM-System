package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "app_settings")
public class AppSetting {
    @Id
    private String settingKey;
    private String settingValue;
    private LocalDateTime updatedAt;
}

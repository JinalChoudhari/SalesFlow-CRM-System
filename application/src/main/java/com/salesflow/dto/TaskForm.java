package com.salesflow.dto;

import com.salesflow.model.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter @Setter
public class TaskForm {
    @NotBlank(message = "Title is required") @Size(max = 200) private String title;
    @NotBlank(message = "Choose an activity type") private String activityType;
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    private Long assignedToId;
    @NotNull(message = "Due date and time are required") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) private LocalDateTime dueAt;
    @NotNull private Priority priority = Priority.MEDIUM;
    private TaskStatus status = TaskStatus.PENDING;
    @Size(max = 5000) private String description;
}

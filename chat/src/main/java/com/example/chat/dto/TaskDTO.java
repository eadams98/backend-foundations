package com.example.chat.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Getter;

import java.time.Instant;

@Data
public class TaskDTO {
    private Integer id;
    @Size(max = 100, message = "Title can not be greater than 100 characters")
    @NotBlank(message = "Title is required")
    private String title;
    @JsonIgnore
    @Getter(onMethod_ = @JsonIgnore)
    private Instant timeToLive;
}

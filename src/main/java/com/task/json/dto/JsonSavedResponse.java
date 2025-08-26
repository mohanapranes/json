package com.task.json.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@AllArgsConstructor
public class JsonSavedResponse {
    private String message;
    private String dataset;
    private Long recordId;
}

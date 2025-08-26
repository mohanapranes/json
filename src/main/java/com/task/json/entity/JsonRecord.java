package com.task.json.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.task.json.utils.JsonNodeConverter;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Entity
@Table(name = "json_record")
@Data
public class JsonRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_name", columnDefinition = "text", nullable = false)
    @NotNull
    private String datasetName;

    @Column(name = "json_data", columnDefinition = "text", nullable = false)
    @Convert(converter = JsonNodeConverter.class)
    @NotNull
    private JsonNode jsonData;
}

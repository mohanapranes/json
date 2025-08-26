package com.task.json.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.task.json.dto.GroupedResponse;
import com.task.json.dto.JsonSavedResponse;
import com.task.json.services.JsonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
@Tag(name = "JSON Dataset API", description = "API to manage and query JSON datasets stored in PostgreSQL. Accepts flexible JSON structures, and allows querying with group-by and sort-by functionality.")
public class JsonController {

    @Autowired
    private JsonService jsonService;

    @Operation(
            summary = "Insert or update a JSON dataset",
            description = "Saves or updates a dataset identified by `datasetName`. The dataset is a JSON array or object that gets persisted in PostgreSQL using JSONB."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Dataset saved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class),
                            examples = @ExampleObject(
                                    value = "{\"message\": \"Record added successfully\", \"dataset\": \"employee_dataset\", \"recordId\": 1}"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid JSON format or request body",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"error\": \"Invalid JSON structure\"}")
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Server error while processing the dataset"
            )
    })
    @PostMapping("/dataset/{datasetName}/record")
    public ResponseEntity<?> insertRecord(
            @Parameter(description = "The unique name of the JSON dataset", example = "employeeData")
            @PathVariable String datasetName,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = JsonNode.class),
                            examples = @ExampleObject(
                                    name = "Sample JSON",
                                    value = "{ \"name\": \"Alice\", \"department\": \"IT\", \"salary\": 70000 }"
                            )
                    )
            )
            @RequestBody JsonNode body) {

        try {
            JsonSavedResponse response = jsonService.insertDataset(datasetName, body);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to insert dataset: " + e.getMessage()));
        }
    }

    @Operation(
            summary = "Query dataset with group-by and optional sort-by",
            description = "Groups records in a dataset by the specified field and optionally sorts each group by another field"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Query executed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = "{\"groupedRecords\": {\"Engineering\": [{\"id\": 1, \"name\": \"John Doe\", \"salary\": 70000}, {\"id\": 2, \"name\": \"Jane Smith\", \"salary\": 75000}], \"Marketing\": [{\"id\": 3, \"name\": \"Alice Brown\", \"salary\": 65000}]}}"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid parameters provided",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"error\": \"GroupBy field is required\"}")
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Dataset not found"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal server error"
            )
    })
    @GetMapping("/dataset/{datasetName}/query")
    public ResponseEntity<?> queryDatasetWithGroupBy(
            @Parameter(description = "Name of the dataset to query", example = "employeeData")
            @PathVariable String datasetName,

            @Parameter(description = "Field to group the results by", example = "department")
            @RequestParam String groupBy,

            @Parameter(description = "Field to sort each group by", example = "salary", required = false)
            @RequestParam(required = false) String sortBy,

            @Parameter(description = "Sort order (asc/desc)", example = "asc", required = false)
            @RequestParam(required = false) String sortOrder) {

        try {
            GroupedResponse result = jsonService.queryDatasetWithGroupBy(datasetName, groupBy, sortBy, sortOrder);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to query dataset: " + e.getMessage()));
        }
    }
}

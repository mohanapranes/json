package com.task.json.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.task.json.dto.GroupedResponse;
import com.task.json.dto.JsonSavedResponse;
import com.task.json.entity.JsonRecord;
import com.task.json.repository.JsonRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service layer to handle dataset operations: insert and query.
 * Implements validations and defensive checks to ensure robustness.
 */
@Service
public class JsonService {

    private final JsonRecordRepository repo;

    @Autowired
    public JsonService(JsonRecordRepository repo) {
        this.repo = repo;
    }

    /**
     * Inserts or updates a dataset identified by datasetName.
     *
     * @param datasetName the name of the dataset
     * @param body JSON array to insert
     * @return JsonRecord containing the saved JsonRecord or error message
     */
    public JsonSavedResponse insertDataset(String datasetName, JsonNode body) {
        if (datasetName == null || datasetName.isBlank()) {
            throw new IllegalArgumentException("Dataset name is required.");
        }

        if (body == null) {
            throw new IllegalArgumentException("JSON body must be non-null");
        }

        ObjectMapper mapper = new ObjectMapper();
        if (!body.isArray()) {
            ArrayNode array = mapper.createArrayNode();
            array.add(body);
            body = array;
        }

        Optional<JsonRecord> existing = repo.findByDatasetName(datasetName);

        JsonRecord record = existing.orElse(new JsonRecord());
        record.setDatasetName(datasetName);
        record.setJsonData(body);

        JsonRecord savedRecord = repo.save(record);
        return new JsonSavedResponse(
                "Record added successfully",
                datasetName,
                savedRecord.getId()
        );
    }

    /**
     * Queries the dataset, groups it by the given field, and sorts each group by another field
     *
     * @param datasetName dataset to query
     * @param groupBy field to group by
     * @param sortBy field to sort each group by
     * @param sortOrder order of sorting (asc/desc), optional
     * @return GroupedResponse containing grouped and sorted records
     */
    public GroupedResponse queryDatasetWithGroupBy(String datasetName, String groupBy, String sortBy, String sortOrder) {
        if (datasetName == null || datasetName.isBlank()) {
            throw new IllegalArgumentException("Dataset name is required.");
        }

        if (groupBy == null || groupBy.isBlank()) {
            throw new IllegalArgumentException("GroupBy field is required.");
        }

        // Default to ascending order if not specified
        boolean ascending = sortOrder == null || !sortOrder.equalsIgnoreCase("desc");

        JsonRecord record = repo.findByDatasetName(datasetName)
                .orElseThrow(() -> new NoSuchElementException("Dataset not found: " + datasetName));

        JsonNode rawData = record.getJsonData();
        if (rawData == null || !rawData.isArray()) {
            throw new IllegalStateException("Invalid data format for dataset: " + datasetName);
        }

        ArrayNode arrayNode = (ArrayNode) rawData;
        Map<String, List<Map<String, Object>>> groupedRecords = new HashMap<>();
        ObjectMapper mapper = new ObjectMapper();

        // Group records by the specified field
        for (JsonNode item : arrayNode) {
            JsonNode keyNode = item.get(groupBy);
            if (keyNode == null || keyNode.isNull()) {
                throw new IllegalArgumentException("GroupBy field '" + groupBy + "' is missing in one or more records");
            }
            String key = keyNode.asText();

            // Convert JsonNode to Map
            Map<String, Object> recordMap = mapper.convertValue(item, new TypeReference<Map<String, Object>>() {});

            groupedRecords.computeIfAbsent(key, k -> new ArrayList<>()).add(recordMap);
        }

        // Sort each group if sortBy is provided
        if (sortBy != null && !sortBy.isBlank()) {
            for (List<Map<String, Object>> group : groupedRecords.values()) {
                group.sort((map1, map2) -> {
                    Object value1 = map1.get(sortBy);
                    Object value2 = map2.get(sortBy);

                    if (value1 == null && value2 == null) return 0;
                    if (value1 == null) return ascending ? -1 : 1;
                    if (value2 == null) return ascending ? 1 : -1;

                    int comparison = compareValues(value1, value2);
                    return ascending ? comparison : -comparison;
                });
            }
        }

        // Return using GroupedResponse class
        return new GroupedResponse(groupedRecords);
    }

    /**
     * Helper method to compare values for sorting
     */
    private int compareValues(Object value1, Object value2) {
        if (value1 instanceof Number && value2 instanceof Number) {
            return Double.compare(((Number) value1).doubleValue(), ((Number) value2).doubleValue());
        } else if (value1 instanceof String && value2 instanceof String) {
            return ((String) value1).compareTo((String) value2);
        } else if (value1 instanceof Boolean && value2 instanceof Boolean) {
            return Boolean.compare((Boolean) value1, (Boolean) value2);
        } else {
            // Fallback to string comparison
            return value1.toString().compareTo(value2.toString());
        }
    }
}

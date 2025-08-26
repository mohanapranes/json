package com.task.json.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.task.json.dto.GroupedResponse;
import com.task.json.dto.JsonSavedResponse;
import com.task.json.entity.JsonRecord;
import com.task.json.repository.JsonRecordRepository;
import com.task.json.services.JsonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class JsonServiceTests {

    private JsonRecordRepository repo;
    private JsonService service;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        repo = mock(JsonRecordRepository.class);
        service = new JsonService(repo);
        mapper = new ObjectMapper();
    }

    @Test
    void testInsertDataset_NewDataset_Success() {
        String datasetName = "test";
        ArrayNode jsonArray = mapper.createArrayNode();
        ObjectNode obj = mapper.createObjectNode();
        obj.put("name", "Alice");
        jsonArray.add(obj);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.empty());
        when(repo.save(Mockito.any())).thenAnswer(i -> {
            JsonRecord saved = i.getArgument(0);
            saved.setId(1L); // Set ID for the response
            return saved;
        });

        JsonSavedResponse result = service.insertDataset(datasetName, jsonArray);

        assertEquals("Record added successfully", result.getMessage());
        assertEquals(datasetName, result.getDataset());
        assertNotNull(result.getRecordId());
        verify(repo, times(1)).save(Mockito.any());
    }

    @Test
    void testInsertDataset_ExistingDataset_UpdatesData() {
        String datasetName = "test";
        ArrayNode jsonArray = mapper.createArrayNode();
        ObjectNode obj = mapper.createObjectNode();
        obj.put("name", "Bob");
        jsonArray.add(obj);

        JsonRecord existing = new JsonRecord();
        existing.setId(1L);
        existing.setDatasetName(datasetName);
        existing.setJsonData(mapper.createArrayNode());

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(existing));
        when(repo.save(Mockito.any())).thenAnswer(i -> i.getArgument(0));

        JsonSavedResponse result = service.insertDataset(datasetName, jsonArray);

        assertEquals("Record added successfully", result.getMessage());
        assertEquals(datasetName, result.getDataset());
        assertEquals(1L, result.getRecordId());
    }

    @Test
    void testInsertDataset_InvalidBody_ThrowsException() {
        String datasetName = "test";
        JsonNode invalidBody = null;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.insertDataset(datasetName, invalidBody)
        );
        assertEquals("JSON body must be non-null", ex.getMessage());
    }

    @Test
    void testInsertDataset_EmptyDatasetName_ThrowsException() {
        JsonNode body = mapper.createObjectNode();
        ((ObjectNode) body).put("name", "test");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.insertDataset("", body)
        );
        assertEquals("Dataset name is required.", ex.getMessage());
    }

    @Test
    void testQueryDatasetWithGroupBy_Success() {
        String datasetName = "test";
        String groupBy = "dept";
        String sortBy = "name";

        ArrayNode data = mapper.createArrayNode();
        ObjectNode emp1 = mapper.createObjectNode();
        emp1.put("name", "Alice");
        emp1.put("dept", "HR");
        emp1.put("salary", 50000);

        ObjectNode emp2 = mapper.createObjectNode();
        emp2.put("name", "Bob");
        emp2.put("dept", "HR");
        emp2.put("salary", 60000);

        data.add(emp1);
        data.add(emp2);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, sortBy, "asc");

        assertNotNull(result.getGroupedRecords());
        assertTrue(result.getGroupedRecords().containsKey("HR"));
        assertEquals(2, result.getGroupedRecords().get("HR").size());

        List<Map<String, Object>> hrRecords = result.getGroupedRecords().get("HR");
        assertEquals("Alice", hrRecords.get(0).get("name"));
        assertEquals("Bob", hrRecords.get(1).get("name"));
    }

    @Test
    void testQueryDatasetWithGroupBy_GroupByFieldMissing_ThrowsException() {
        String datasetName = "test";
        ArrayNode data = mapper.createArrayNode();
        ObjectNode item = mapper.createObjectNode();
        item.put("name", "Alice");
        data.add(item);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.queryDatasetWithGroupBy(datasetName, "dept", "name", "asc")
        );
        assertTrue(ex.getMessage().contains("GroupBy field 'dept' is missing"));
    }

    @Test
    void testQueryDatasetWithGroupBy_InvalidJson_ThrowsException() {
        JsonRecord record = new JsonRecord();
        record.setDatasetName("test");
        record.setJsonData(mapper.createObjectNode()); // not an array

        when(repo.findByDatasetName("test")).thenReturn(Optional.of(record));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                service.queryDatasetWithGroupBy("test", "dept", "name", "asc")
        );
        assertTrue(ex.getMessage().contains("Invalid data format"));
    }

    @Test
    void testQueryDatasetWithGroupBy_MissingDataset_ThrowsException() {
        when(repo.findByDatasetName("test")).thenReturn(Optional.empty());

        NoSuchElementException ex = assertThrows(NoSuchElementException.class, () ->
                service.queryDatasetWithGroupBy("test", "dept", "name", "asc")
        );
        assertTrue(ex.getMessage().contains("Dataset not found"));
    }

    @Test
    void testQueryDatasetWithGroupBy_WithSortOrderDesc() {
        String datasetName = "test";
        String groupBy = "dept";
        String sortBy = "salary";

        ArrayNode data = mapper.createArrayNode();
        ObjectNode emp1 = mapper.createObjectNode();
        emp1.put("name", "Alice");
        emp1.put("dept", "HR");
        emp1.put("salary", 50000);

        ObjectNode emp2 = mapper.createObjectNode();
        emp2.put("name", "Bob");
        emp2.put("dept", "HR");
        emp2.put("salary", 60000);

        data.add(emp1);
        data.add(emp2);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, sortBy, "desc");

        List<Map<String, Object>> hrRecords = result.getGroupedRecords().get("HR");

        // Should be sorted by salary descending: Bob (60000) first, then Alice (50000)
        assertEquals("Bob", hrRecords.get(0).get("name"));
        assertEquals("Alice", hrRecords.get(1).get("name"));
    }

    @Test
    void testQueryDatasetWithGroupBy_MissingSortByField() {
        String datasetName = "test";
        String groupBy = "dept";
        String sortBy = "nonexistent";

        ArrayNode data = mapper.createArrayNode();
        ObjectNode emp1 = mapper.createObjectNode();
        emp1.put("name", "Alice");
        emp1.put("dept", "HR");

        ObjectNode emp2 = mapper.createObjectNode();
        emp2.put("name", "Bob");
        emp2.put("dept", "HR");

        data.add(emp1);
        data.add(emp2);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        // Should not throw exception for missing sortBy field
        assertDoesNotThrow(() -> {
            GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, sortBy, "asc");
            assertNotNull(result.getGroupedRecords());
            assertEquals(1, result.getGroupedRecords().size());
        });
    }

    @Test
    void testQueryDatasetWithGroupBy_EmptyDataset() {
        String datasetName = "test";
        String groupBy = "dept";
        String sortBy = "name";

        ArrayNode data = mapper.createArrayNode(); // Empty array

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, sortBy, "asc");

        assertTrue(result.getGroupedRecords().isEmpty());
    }

    @Test
    void testQueryDatasetWithGroupBy_WithoutSorting() {
        String datasetName = "test";
        String groupBy = "dept";

        ArrayNode data = mapper.createArrayNode();
        ObjectNode emp1 = mapper.createObjectNode();
        emp1.put("name", "Alice");
        emp1.put("dept", "HR");

        ObjectNode emp2 = mapper.createObjectNode();
        emp2.put("name", "Bob");
        emp2.put("dept", "HR");

        data.add(emp1);
        data.add(emp2);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        // Call without sortBy parameter (pass null)
        GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, null, null);

        assertNotNull(result.getGroupedRecords());
        assertTrue(result.getGroupedRecords().containsKey("HR"));
        assertEquals(2, result.getGroupedRecords().get("HR").size());
    }

    @Test
    void testQueryDatasetWithGroupBy_MultipleGroups() {
        String datasetName = "test";
        String groupBy = "dept";

        ArrayNode data = mapper.createArrayNode();
        ObjectNode emp1 = mapper.createObjectNode();
        emp1.put("name", "Alice");
        emp1.put("dept", "HR");

        ObjectNode emp2 = mapper.createObjectNode();
        emp2.put("name", "Bob");
        emp2.put("dept", "Engineering");

        ObjectNode emp3 = mapper.createObjectNode();
        emp3.put("name", "Charlie");
        emp3.put("dept", "HR");

        data.add(emp1);
        data.add(emp2);
        data.add(emp3);

        JsonRecord record = new JsonRecord();
        record.setDatasetName(datasetName);
        record.setJsonData(data);

        when(repo.findByDatasetName(datasetName)).thenReturn(Optional.of(record));

        GroupedResponse result = service.queryDatasetWithGroupBy(datasetName, groupBy, "name", "asc");

        assertNotNull(result.getGroupedRecords());
        assertEquals(2, result.getGroupedRecords().size());
        assertTrue(result.getGroupedRecords().containsKey("HR"));
        assertTrue(result.getGroupedRecords().containsKey("Engineering"));
        assertEquals(2, result.getGroupedRecords().get("HR").size());
        assertEquals(1, result.getGroupedRecords().get("Engineering").size());
    }
}
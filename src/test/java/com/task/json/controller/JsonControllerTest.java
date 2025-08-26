package com.task.json.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.task.json.dto.GroupedResponse;
import com.task.json.dto.JsonSavedResponse;
import com.task.json.services.JsonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class JsonControllerTest {

    private MockMvc mockMvc;

    @Mock
    private JsonService jsonService;

    @InjectMocks
    private JsonController controller;

    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void testInsertRecord_Success() throws Exception {
        JsonNode body = mapper.readTree("{\n" +
                "\"id\": 1,\n" +
                "\"name\": \"John Doe\",\n" +
                "\"age\": 30,\n" +
                "\"department\": \"Engineering\"\n" +
                "}");

        // Create the expected ApiResponse
        JsonSavedResponse expectedResponse = new JsonSavedResponse(
                "Record added successfully",
                "testDataset",
                1L
        );

        // Mock the service to return the ApiResponse
        when(jsonService.insertDataset("testDataset", body)).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/dataset/testDataset/record")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Record added successfully"))
                .andExpect(jsonPath("$.dataset").value("testDataset"))
                .andExpect(jsonPath("$.recordId").value(1));
    }

    @Test
    void testInsertRecord_EmptyBody() throws Exception {
        mockMvc.perform(post("/api/dataset/testDataset/record")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testQueryRecords_InvalidDataset() throws Exception {
        when(jsonService.queryDatasetWithGroupBy(eq("invalidDataset"), eq("name"), eq("age"), any()))
                .thenThrow(new NoSuchElementException("Dataset not found: invalidDataset"));

        mockMvc.perform(get("/dataset/invalidDataset/query")
                        .param("groupBy", "name")
                        .param("sortBy", "age"))
                .andExpect(status().isNotFound()); // Changed from BadRequest to NotFound
    }

    @Test
    void testInsertRecord_RepositoryException() throws Exception {
        JsonNode body = mapper.readTree("{\"name\":\"fail\"}");

        when(jsonService.insertDataset("testDataset", body))
                .thenThrow(new RuntimeException("Database error"));

        mockMvc.perform(post("/api/dataset/testDataset/record")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testQueryDatasetWithGroupBy_WithSorting() throws Exception {
        // Mock the service response
        Map<String, List<Map<String, Object>>> mockGroupedData = new HashMap<>();
        mockGroupedData.put("Engineering", List.of(
                Map.of("id", 1, "name", "John Doe", "salary", 70000, "department", "Engineering"),
                Map.of("id", 2, "name", "Jane Smith", "salary", 75000, "department", "Engineering")
        ));

        GroupedResponse mockResponse = new GroupedResponse(mockGroupedData);

        when(jsonService.queryDatasetWithGroupBy("employeeData", "department", "salary", "asc"))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/dataset/employeeData/query")
                        .param("groupBy", "department")
                        .param("sortBy", "salary")
                        .param("sortOrder", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupedRecords.Engineering").isArray())
                .andExpect(jsonPath("$.groupedRecords.Engineering.length()").value(2))
                .andExpect(jsonPath("$.groupedRecords.Engineering[0].salary").value(70000))
                .andExpect(jsonPath("$.groupedRecords.Engineering[1].salary").value(75000));
    }

    @Test
    void testQueryDatasetWithGroupBy_WithoutSorting() throws Exception {
        // Mock the service response
        Map<String, List<Map<String, Object>>> mockGroupedData = new HashMap<>();
        mockGroupedData.put("Engineering", List.of(
                Map.of("id", 1, "name", "John Doe", "department", "Engineering"),
                Map.of("id", 2, "name", "Jane Smith", "department", "Engineering")
        ));

        GroupedResponse mockResponse = new GroupedResponse(mockGroupedData);

        when(jsonService.queryDatasetWithGroupBy("employeeData", "department", null, null))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/dataset/employeeData/query")
                        .param("groupBy", "department"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupedRecords.Engineering").isArray())
                .andExpect(jsonPath("$.groupedRecords.Engineering.length()").value(2));
    }

}
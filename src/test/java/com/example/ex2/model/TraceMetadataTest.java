package com.example.ex2.model;

import com.example.ex2.calculator.LlmCostCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Unit Test: TraceMetadata Tagging & Serialization")
class TraceMetadataTest {

    @Test
    @DisplayName("Tạo TraceMetadata với Factory Method và kiểm tra tính toán chi phí tự động")
    void testCreateTraceMetadata() {
        TraceMetadata metadata = TraceMetadata.create(
                "Finance",
                "prod",
                "usr_finance_001",
                "sess_8899aabb",
                "gemini-2.5-flash",
                15_000L,
                1_200L
        );

        assertNotNull(metadata);
        assertEquals("Finance", metadata.getDepartment());
        assertEquals("prod", metadata.getEnvironment());
        assertEquals("usr_finance_001", metadata.getUserId());
        assertEquals("sess_8899aabb", metadata.getSessionId());
        assertEquals("gemini-2.5-flash", metadata.getModel());
        assertEquals(0, new BigDecimal("0.00148500").compareTo(metadata.getEstimatedCost()));
        assertEquals("$0.00148500", metadata.getFormattedCost());
        assertEquals(15_000L, metadata.getInputTokens());
        assertEquals(1_200L, metadata.getOutputTokens());
        assertEquals(16_200L, metadata.getTotalTokens());
        assertNotNull(metadata.getTimestamp());
    }

    @Test
    @DisplayName("Kiểm tra chuyển đổi toMap() để nhúng vào Langfuse Metadata")
    void testToMapConversion() {
        TraceMetadata metadata = TraceMetadata.create(
                "Engineering",
                "staging",
                "usr_dev_456",
                "sess_11223344",
                "gemini-2.5-flash",
                250_000L,
                45_000L
        );

        Map<String, Object> map = metadata.toMap();

        assertEquals("Engineering", map.get("department"));
        assertEquals("staging", map.get("environment"));
        assertEquals("usr_dev_456", map.get("userId"));
        assertEquals("sess_11223344", map.get("sessionId"));
        assertEquals("gemini-2.5-flash", map.get("model"));
        assertEquals(new BigDecimal("0.03225000"), map.get("estimatedCost"));
        assertEquals("$0.03225000", map.get("formattedCost"));
        assertEquals(250_000L, map.get("inputTokens"));
        assertEquals(45_000L, map.get("outputTokens"));
        assertEquals(295_000L, map.get("totalTokens"));
        assertNotNull(map.get("timestamp"));
    }

    @Test
    @DisplayName("Kiểm tra serialize sang JSON và deserialize ngược lại")
    void testJsonSerialization() {
        TraceMetadata metadata = TraceMetadata.create(
                "CustomerCare",
                "dev",
                "usr_support_789",
                "sess_998877",
                "gemini-2.5-flash",
                5_000L,
                500L
        );

        String json = metadata.toJson();
        System.out.println("Generated JSON Metadata:\n" + json);

        assertTrue(json.contains("\"department\" : \"CustomerCare\""));
        assertTrue(json.contains("\"environment\" : \"dev\""));
        assertTrue(json.contains("\"model\" : \"gemini-2.5-flash\""));
        assertTrue(json.contains("\"estimatedCost\""));

        // Deserialize lại từ JSON
        TraceMetadata deserialized = TraceMetadata.fromJson(json);
        assertEquals(metadata.getDepartment(), deserialized.getDepartment());
        assertEquals(metadata.getEnvironment(), deserialized.getEnvironment());
        assertEquals(metadata.getUserId(), deserialized.getUserId());
        assertEquals(metadata.getSessionId(), deserialized.getSessionId());
        assertEquals(0, metadata.getEstimatedCost().compareTo(deserialized.getEstimatedCost()));
        assertEquals(metadata.getFormattedCost(), deserialized.getFormattedCost());
    }
}

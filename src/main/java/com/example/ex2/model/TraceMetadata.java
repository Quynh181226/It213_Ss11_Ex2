package com.example.ex2.model;

import com.example.ex2.calculator.LlmCostCalculator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model chứa thông tin Trace Metadata để gắn thẻ (tagging) và theo dõi trên Langfuse.
 * Phục vụ phân tích chi phí tiêu thụ Token LLM theo từng phòng ban và môi trường hoạt động.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TraceMetadata implements Serializable {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * Phòng ban sử dụng (ví dụ: Finance, Engineering, CustomerCare)
     */
    @JsonProperty("department")
    private String department;

    /**
     * Môi trường hoạt động: "dev", "staging", "prod"
     */
    @JsonProperty("environment")
    private String environment;

    /**
     * Mã định danh người dùng gửi request
     */
    @JsonProperty("userId")
    private String userId;

    /**
     * Mã phiên hội thoại/giao dịch
     */
    @JsonProperty("sessionId")
    private String sessionId;

    /**
     * Tên mô hình LLM (ví dụ: "gemini-2.5-flash")
     */
    @JsonProperty("model")
    private String model;

    /**
     * Chi phí ước tính dạng BigDecimal (scale = 8)
     */
    @JsonProperty("estimatedCost")
    private BigDecimal estimatedCost;

    /**
     * Chuỗi định dạng chi phí hiển thị ($0.00000000) phục vụ kiểm toán
     */
    @JsonProperty("formattedCost")
    private String formattedCost;

    /**
     * Số lượng Input Tokens
     */
    @JsonProperty("inputTokens")
    private Long inputTokens;

    /**
     * Số lượng Output Tokens
     */
    @JsonProperty("outputTokens")
    private Long outputTokens;

    /**
     * Tổng số token (Input + Output)
     */
    @JsonProperty("totalTokens")
    private Long totalTokens;

    /**
     * Thời điểm ghi nhận Trace (ISO-8601)
     */
    @JsonProperty("timestamp")
    @Builder.Default
    private String timestamp = Instant.now().toString();

    /**
     * Factory method tạo TraceMetadata kèm tính toán chi phí tự động qua LlmCostCalculator
     *
     * @param department   Phòng ban
     * @param environment  Môi trường (dev, staging, prod)
     * @param userId       ID người dùng
     * @param sessionId    ID phiên
     * @param model        Tên mô hình LLM
     * @param inputTokens  Số lượng input tokens
     * @param outputTokens Số lượng output tokens
     * @return Đối tượng TraceMetadata đã được tính toán chi phí đầy đủ
     */
    public static TraceMetadata create(String department,
                                       String environment,
                                       String userId,
                                       String sessionId,
                                       String model,
                                       long inputTokens,
                                       long outputTokens) {
        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, model);
        String formatted = LlmCostCalculator.formatCost(cost);

        return TraceMetadata.builder()
                .department(department)
                .environment(environment)
                .userId(userId)
                .sessionId(sessionId)
                .model(model)
                .estimatedCost(cost)
                .formattedCost(formatted)
                .inputTokens(inputTokens)
                .outputTokens(outputTokens)
                .totalTokens(inputTokens + outputTokens)
                .timestamp(Instant.now().toString())
                .build();
    }

    /**
     * Chuyển đổi TraceMetadata sang cấu trúc Map để nhúng trực tiếp vào Langfuse metadata.
     *
     * @return Map<String, Object> chứa đầy đủ thông tin metadata
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (department != null) map.put("department", department);
        if (environment != null) map.put("environment", environment);
        if (userId != null) map.put("userId", userId);
        if (sessionId != null) map.put("sessionId", sessionId);
        if (model != null) map.put("model", model);
        if (estimatedCost != null) map.put("estimatedCost", estimatedCost);
        if (formattedCost != null) map.put("formattedCost", formattedCost);
        if (inputTokens != null) map.put("inputTokens", inputTokens);
        if (outputTokens != null) map.put("outputTokens", outputTokens);
        if (totalTokens != null) map.put("totalTokens", totalTokens);
        if (timestamp != null) map.put("timestamp", timestamp);
        return map;
    }

    /**
     * Chuyển đổi TraceMetadata sang định dạng JSON String chuẩn.
     *
     * @return Chuỗi JSON biểu diễn đối tượng
     */
    public String toJson() {
        try {
            return OBJECT_MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize TraceMetadata to JSON", e);
        }
    }

    /**
     * Tái tạo TraceMetadata từ chuỗi JSON
     *
     * @param json Chuỗi JSON
     * @return TraceMetadata
     */
    public static TraceMetadata fromJson(String json) {
        try {
            return OBJECT_MAPPER.readValue(json, TraceMetadata.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse TraceMetadata from JSON", e);
        }
    }
}

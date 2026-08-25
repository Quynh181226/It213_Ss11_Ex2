package com.example.ex2.calculator;

import java.math.BigDecimal;

/**
 * Record lưu trữ thông tin bảng giá cho từng mô hình LLM.
 * Giá được tính theo USD trên 1,000,000 tokens (1M tokens).
 */
public record ModelPricing(
        String modelName,
        BigDecimal inputPricePerMillion,
        BigDecimal outputPricePerMillion
) {
    public ModelPricing {
        if (modelName == null || modelName.isBlank()) {
            throw new IllegalArgumentException("Model name must not be null or blank");
        }
        if (inputPricePerMillion == null || inputPricePerMillion.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Input price must not be null or negative");
        }
        if (outputPricePerMillion == null || outputPricePerMillion.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Output price must not be null or negative");
        }
    }
}

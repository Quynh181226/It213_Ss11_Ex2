package com.example.ex2.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Utility class phục vụ tính toán chi phí Token LLM chính xác bằng BigDecimal.
 * Áp dụng RoundingMode.HALF_UP cho toàn bộ các phép toán nhân, chia và làm tròn số thập phân.
 */
public final class LlmCostCalculator {

    /**
     * Hằng số mẫu số 1,000,000 token
     */
    public static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    /**
     * Tên mô hình mặc định theo quy định nghiệp vụ RikkeiPay
     */
    public static final String DEFAULT_MODEL = "gemini-2.5-flash";

    /**
     * Quy định số chữ số phần thập phân cho kết quả chi phí (scale = 8) phục vụ ghi log kiểm toán
     */
    public static final int COST_SCALE = 8;

    /**
     * Số chữ số thập phân cho phép toán trung gian để tránh mất mát độ chính xác
     */
    private static final int INTERNAL_SCALE = 12;

    /**
     * Bảng giá cấu hình cho các mô hình LLM (Đơn giá USD / 1,000,000 tokens)
     */
    private static final Map<String, ModelPricing> PRICING_TABLE = new ConcurrentHashMap<>();

    static {
        // Bảng giá quy định theo yêu cầu nghiệp vụ: gemini-2.5-flash qua OpenRouter
        // Input: $0.075 / 1,000,000 tokens
        // Output: $0.300 / 1,000,000 tokens
        registerPricing(DEFAULT_MODEL, new BigDecimal("0.075"), new BigDecimal("0.300"));
        
        // Hỗ trợ thêm alias hoặc các mô hình phổ biến khác
        registerPricing("google/gemini-2.5-flash", new BigDecimal("0.075"), new BigDecimal("0.300"));
        registerPricing("gemini-1.5-flash", new BigDecimal("0.075"), new BigDecimal("0.300"));
        registerPricing("gemini-1.5-pro", new BigDecimal("1.250"), new BigDecimal("5.000"));
        registerPricing("gpt-4o-mini", new BigDecimal("0.150"), new BigDecimal("0.600"));
        registerPricing("gpt-4o", new BigDecimal("2.500"), new BigDecimal("10.000"));
    }

    /**
     * Private constructor để ngăn việc khởi tạo đối tượng Utility Class
     */
    private LlmCostCalculator() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Đăng ký hoặc cập nhật bảng giá cho mô hình
     *
     * @param model               Tên mô hình
     * @param inputPricePer1MTokens  Đơn giá input USD / 1M tokens
     * @param outputPricePer1MTokens Đơn giá output USD / 1M tokens
     */
    public static void registerPricing(String model, BigDecimal inputPricePer1MTokens, BigDecimal outputPricePer1MTokens) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model name must not be null or blank");
        }
        PRICING_TABLE.put(model.toLowerCase().trim(), new ModelPricing(model, inputPricePer1MTokens, outputPricePer1MTokens));
    }

    /**
     * Lấy thông tin bảng giá của mô hình
     *
     * @param model Tên mô hình
     * @return ModelPricing
     * @throws IllegalArgumentException nếu model không được hỗ trợ
     */
    public static ModelPricing getPricing(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model name must not be null or blank");
        }
        ModelPricing pricing = PRICING_TABLE.get(model.toLowerCase().trim());
        if (pricing == null) {
            throw new IllegalArgumentException("Unsupported LLM model: " + model + ". Please register its pricing first.");
        }
        return pricing;
    }

    /**
     * Tính toán tổng chi phí tiêu thụ token (Input + Output) theo mô hình LLM chỉ định.
     * Áp dụng BigDecimal và RoundingMode.HALF_UP trong toàn bộ phép tính.
     *
     * @param inputTokens  Số lượng Input Tokens (phải >= 0)
     * @param outputTokens Số lượng Output Tokens (phải >= 0)
     * @param model        Tên mô hình (ví dụ: "gemini-2.5-flash")
     * @return BigDecimal đại diện cho tổng chi phí với scale = 8 và RoundingMode.HALF_UP
     */
    public static BigDecimal calculateCost(long inputTokens, long outputTokens, String model) {
        validateTokenCounts(inputTokens, outputTokens);
        
        ModelPricing pricing = getPricing(model);

        BigDecimal inputCost = calculateInputCost(inputTokens, pricing);
        BigDecimal outputCost = calculateOutputCost(outputTokens, pricing);

        return inputCost.add(outputCost).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Phương thức tiện ích tính chi phí với mô hình mặc định (gemini-2.5-flash)
     *
     * @param inputTokens  Số lượng Input Tokens
     * @param outputTokens Số lượng Output Tokens
     * @return BigDecimal tổng chi phí
     */
    public static BigDecimal calculateCost(long inputTokens, long outputTokens) {
        return calculateCost(inputTokens, outputTokens, DEFAULT_MODEL);
    }

    /**
     * Tính chi phí Input Tokens riêng biệt
     *
     * @param inputTokens Số lượng Input Tokens
     * @param model       Tên mô hình
     * @return BigDecimal chi phí Input
     */
    public static BigDecimal calculateInputCost(long inputTokens, String model) {
        validateTokenCount(inputTokens, "Input");
        ModelPricing pricing = getPricing(model);
        return calculateInputCost(inputTokens, pricing).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Tính chi phí Output Tokens riêng biệt
     *
     * @param outputTokens Số lượng Output Tokens
     * @param model        Tên mô hình
     * @return BigDecimal chi phí Output
     */
    public static BigDecimal calculateOutputCost(long outputTokens, String model) {
        validateTokenCount(outputTokens, "Output");
        ModelPricing pricing = getPricing(model);
        return calculateOutputCost(outputTokens, pricing).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Định dạng chuỗi hiển thị chi phí dạng $0.00000000 (scale = 8) phục vụ ghi log kiểm toán.
     *
     * @param cost Giá trị chi phí dạng BigDecimal
     * @return Chuỗi định dạng tiền tệ USD, ví dụ: "$0.00148500"
     */
    public static String formatCost(BigDecimal cost) {
        if (cost == null) {
            cost = BigDecimal.ZERO;
        }
        BigDecimal scaledCost = cost.setScale(COST_SCALE, RoundingMode.HALF_UP);
        return "$" + scaledCost.toPlainString();
    }

    /**
     * Lấy toàn bộ danh sách bảng giá hiện tại (read-only)
     */
    public static Map<String, ModelPricing> getAllPricing() {
        return Collections.unmodifiableMap(PRICING_TABLE);
    }

    // --- Private Helper Methods ---

    private static BigDecimal calculateInputCost(long tokens, ModelPricing pricing) {
        if (tokens == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(tokens)
                .multiply(pricing.inputPricePerMillion())
                .divide(ONE_MILLION, INTERNAL_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal calculateOutputCost(long tokens, ModelPricing pricing) {
        if (tokens == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(tokens)
                .multiply(pricing.outputPricePerMillion())
                .divide(ONE_MILLION, INTERNAL_SCALE, RoundingMode.HALF_UP);
    }

    private static void validateTokenCounts(long inputTokens, long outputTokens) {
        validateTokenCount(inputTokens, "Input");
        validateTokenCount(outputTokens, "Output");
    }

    private static void validateTokenCount(long tokens, String type) {
        if (tokens < 0) {
            throw new IllegalArgumentException(type + " tokens count cannot be negative: " + tokens);
        }
    }
}

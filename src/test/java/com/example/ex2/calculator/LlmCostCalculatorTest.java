package com.example.ex2.calculator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Unit Test: LlmCostCalculator")
class LlmCostCalculatorTest {

    private static final String GEMINI_MODEL = "gemini-2.5-flash";

    @Nested
    @DisplayName("1. Kiểm tra tính toán chi phí theo các bộ Test Case quy định")
    class StandardTestCaseTests {

        @Test
        @DisplayName("Test Case 1: input=15000, output=1200 -> Chi phí chính xác: $0.00148500")
        void testCalculateCost_TestCase1() {
            long inputTokens = 15_000L;
            long outputTokens = 1_200L;

            // Tính toán chi phí
            BigDecimal actualCost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, GEMINI_MODEL);
            String formattedCost = LlmCostCalculator.formatCost(actualCost);

            // Kỳ vọng:
            // Input cost  = 15,000 * 0.075 / 1,000,000 = 0.001125
            // Output cost = 1,200  * 0.300 / 1,000,000 = 0.000360
            // Total cost  = 0.001125 + 0.000360        = 0.00148500
            BigDecimal expectedCost = new BigDecimal("0.00148500");

            assertEquals(0, expectedCost.compareTo(actualCost),
                    "Chi phí tính toán phải bằng 0.00148500");
            assertEquals("$0.00148500", formattedCost,
                    "Chuỗi format log kiểm toán phải có định dạng $0.00148500");
        }

        @Test
        @DisplayName("Test Case 2: input=250000, output=45000 -> Chi phí chính xác: $0.03225000")
        void testCalculateCost_TestCase2() {
            long inputTokens = 250_000L;
            long outputTokens = 45_000L;

            // Tính toán chi phí
            BigDecimal actualCost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, GEMINI_MODEL);
            String formattedCost = LlmCostCalculator.formatCost(actualCost);

            // Kỳ vọng:
            // Input cost  = 250,000 * 0.075 / 1,000,000 = 0.01875000
            // Output cost = 45,000  * 0.300 / 1,000,000 = 0.01350000
            // Total cost  = 0.01875000 + 0.01350000     = 0.03225000
            BigDecimal expectedCost = new BigDecimal("0.03225000");

            assertEquals(0, expectedCost.compareTo(actualCost),
                    "Chi phí tính toán phải bằng 0.03225000");
            assertEquals("$0.03225000", formattedCost,
                    "Chuỗi format log kiểm toán phải có định dạng $0.03225000");
        }
    }

    @Nested
    @DisplayName("2. Kiểm tra các trường hợp biên và đơn vị thành phần")
    class EdgeCasesAndComponentTests {

        @Test
        @DisplayName("Biên: input=0, output=0 -> Chi phí $0.00000000")
        void testCalculateCost_ZeroTokens() {
            BigDecimal cost = LlmCostCalculator.calculateCost(0, 0, GEMINI_MODEL);
            assertEquals(0, BigDecimal.ZERO.compareTo(cost));
            assertEquals("$0.00000000", LlmCostCalculator.formatCost(cost));
        }

        @Test
        @DisplayName("Chỉ có inputTokens, outputTokens = 0")
        void testCalculateCost_OnlyInput() {
            BigDecimal cost = LlmCostCalculator.calculateCost(1_000_000L, 0L, GEMINI_MODEL);
            assertEquals(0, new BigDecimal("0.07500000").compareTo(cost));
            assertEquals("$0.07500000", LlmCostCalculator.formatCost(cost));
        }

        @Test
        @DisplayName("Chỉ có outputTokens, inputTokens = 0")
        void testCalculateCost_OnlyOutput() {
            BigDecimal cost = LlmCostCalculator.calculateCost(0L, 1_000_000L, GEMINI_MODEL);
            assertEquals(0, new BigDecimal("0.30000000").compareTo(cost));
            assertEquals("$0.30000000", LlmCostCalculator.formatCost(cost));
        }

        @Test
        @DisplayName("Kiểm tra tính riêng rẽ Input và Output cost")
        void testCalculateIndividualCosts() {
            BigDecimal inCost = LlmCostCalculator.calculateInputCost(15_000L, GEMINI_MODEL);
            BigDecimal outCost = LlmCostCalculator.calculateOutputCost(1_200L, GEMINI_MODEL);

            assertEquals(0, new BigDecimal("0.00112500").compareTo(inCost));
            assertEquals(0, new BigDecimal("0.00036000").compareTo(outCost));
        }

        @Test
        @DisplayName("Kiểm tra định dạng formatCost với giá trị null")
        void testFormatCost_NullInput() {
            assertEquals("$0.00000000", LlmCostCalculator.formatCost(null));
        }
    }

    @Nested
    @DisplayName("3. Kiểm tra Validation và Bắt lỗi ngoại lệ (Exceptions)")
    class ValidationTests {

        @Test
        @DisplayName("Ném IllegalArgumentException khi inputTokens âm")
        void testNegativeInputTokens_ThrowsException() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    LlmCostCalculator.calculateCost(-1, 100, GEMINI_MODEL));
            assertTrue(ex.getMessage().contains("Input tokens count cannot be negative"));
        }

        @Test
        @DisplayName("Ném IllegalArgumentException khi outputTokens âm")
        void testNegativeOutputTokens_ThrowsException() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    LlmCostCalculator.calculateCost(100, -5, GEMINI_MODEL));
            assertTrue(ex.getMessage().contains("Output tokens count cannot be negative"));
        }

        @Test
        @DisplayName("Ném IllegalArgumentException khi model là null hoặc rỗng")
        void testNullOrBlankModel_ThrowsException() {
            assertThrows(IllegalArgumentException.class, () ->
                    LlmCostCalculator.calculateCost(100, 100, null));
            assertThrows(IllegalArgumentException.class, () ->
                    LlmCostCalculator.calculateCost(100, 100, "   "));
        }

        @Test
        @DisplayName("Ném IllegalArgumentException khi model chưa được đăng ký bảng giá")
        void testUnsupportedModel_ThrowsException() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    LlmCostCalculator.calculateCost(100, 100, "unsupported-unknown-model"));
            assertTrue(ex.getMessage().contains("Unsupported LLM model"));
        }
    }

    @Nested
    @DisplayName("4. Minh chứng sai số IEEE 754 giữa float/double và BigDecimal")
    class FloatingPointPrecisionComparisonTests {

        @Test
        @DisplayName("Minh họa: Phép tính tài chính dùng double bị sai số dấu phẩy động nhị phân")
        void demonstrateDoubleVsBigDecimalPrecisionError() {
            long inputTokens = 15_000L;
            long outputTokens = 1_200L;

            // 1. Tính toán bằng double thông thường (chuẩn IEEE 754)
            double doubleInputCost = (inputTokens * 0.075) / 1_000_000.0;
            double doubleOutputCost = (outputTokens * 0.300) / 1_000_000.0;
            double doubleTotalCost = doubleInputCost + doubleOutputCost;

            // 2. Tính toán bằng BigDecimal chuẩn tài chính
            BigDecimal bigDecimalCost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, GEMINI_MODEL);

            System.out.println("=== KẾT QUẢ SO SÁNH ĐỘ CHÍNH XÁC TÀI CHÍNH ===");
            System.out.println("Double raw value     : " + doubleTotalCost);
            System.out.println("BigDecimal exact     : " + bigDecimalCost);
            System.out.println("Formatted Audit Log  : " + LlmCostCalculator.formatCost(bigDecimalCost));

            // Kiểm tra tính chính xác tuyệt đối của BigDecimal
            assertEquals(0, new BigDecimal("0.00148500").compareTo(bigDecimalCost));

            // Minh họa sai số cổ điển IEEE 754 trong Java: 0.1 + 0.2 != 0.3
            double classicDoubleSum = 0.1 + 0.2;
            BigDecimal exactBigSum = new BigDecimal("0.1").add(new BigDecimal("0.2"));
            System.out.println("0.1 + 0.2 in double  : " + classicDoubleSum + " (Bị sai số nhị phân!)");
            System.out.println("0.1 + 0.2 BigDecimal : " + exactBigSum + " (Chính xác tuyệt đối!)");
            assertNotEquals(0.3, classicDoubleSum, "Chuẩn IEEE 754 với double gây sai số 0.30000000000000004");
            assertEquals(0, new BigDecimal("0.3").compareTo(exactBigSum));
        }
    }
}

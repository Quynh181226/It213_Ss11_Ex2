## 1. Bản chất của Kiểu Dữ Liệu `float` và `double` trong Java (Chuẩn IEEE 754)

Trong ngôn ngữ lập trình Java (và hầu hết các ngôn ngữ hiện đại), kiểu dữ liệu `float` (32-bit đơn) và `double` (64-bit đôi) được thiết kế theo chuẩn **IEEE 754 (Binary Floating-Point Arithmetic)**.

Mục đích chính của chuẩn IEEE 754 là phục vụ cho:

- Đồ họa máy tính (3D Rendering, Game Engine).
- Xử lý tín hiệu số (DSP), mô phỏng vật lý và tính toán khoa học.
- Các bài toán ưu tiên tốc độ xử lý phần cứng (Hardware Floating Point Unit - FPU) và chấp nhận một mức sai số cực nhỏ (Tolerance).

### Cấu trúc 64-bit của kiểu `double` trong bộ nhớ

```
  1 bit          11 bits                     52 bits
 [ Sign ] [ Biased Exponent ] [ Fractional Mantissa (Significand) ]
```

- **1 bit Dấu (Sign)**: `0` là dương, `1` là âm.
- **11 bit Mũ (Exponent)**: Dùng để xác định phạm vi độ lớn ($2^{E-1023}$).
- **52 bit Định trị (Mantissa)**: Lưu các chữ số nhị phân sau dấu phẩy.

---

## 2. Nguyên nhân Gây Sai Số: Giới hạn của Hệ Cơ số Nhị phân (Base-2)

### 2.1. Nghịch lý phân số thập phân sang nhị phân

Trong hệ thập phân (Base-10), một phân số $\frac{a}{b}$ chỉ có thể biểu diễn hữu hạn khi mẫu số $b$ chỉ chứa các ước nguyên tố là $2$ và $5$ (vì $10 = 2 \times 5$). Ví dụ:

- $\frac{1}{2} = 0.5$ (Hữu hạn)
- $\frac{1}{4} = 0.25$ (Hữu hạn)
- $\frac{1}{5} = 0.2$ (Hữu hạn)
- $\frac{1}{3} = 0.333333...$ (Vô hạn tuần hoàn)

Tương tự, trong hệ nhị phân (Base-2), một phân số chỉ có thể biểu diễn hữu hạn khi mẫu số là lũy thừa của $2$.
Những con số thập phân rất phổ biến trong tài chính như **$0.1$ ($\frac{1}{10}$), $0.2$ ($\frac{1}{5}$), $0.075$ ($\frac{3}{40}$)** lại trở thành **số vô hạn tuần hoàn trong hệ nhị phân**:

$$\frac{1}{10} = (0.0001100110011001100110011...)_{2}$$

Do máy tính chỉ có hữu hạn $53$ bit (bao gồm 1 bit ngầm định) để lưu trữ Mantissa, các bit vô hạn phía sau bắt buộc phải bị **cắt ngắn (truncated) và làm tròn (rounded)**.

### 2.2. Ví dụ kinh điển trong Java

```java
double a = 0.1;
double b = 0.2;
System.out.println(a + b); // Kết quả in ra: 0.30000000000000004
System.out.println(a + b == 0.3); // In ra: false!
```

---

## 3. Hệ quả Nghiêm trọng trong Bài toán Tính Chi phí Token LLM tại RikkeiPay

Khi tính toán chi phí LLM Token của RikkeiPay với mô hình `gemini-2.5-flash`:

- Giá Input: **$0.075 / 1,000,000 tokens**
- Giá Output: **$0.300 / 1,000,000 tokens**

### 3.1. Sai số trong phép tính đơn lẻ

Nếu tính toán bằng `double`:

```java
long inputTokens = 15000;
double unitPrice = 0.075;
double cost = (inputTokens * unitPrice) / 1000000.0;
// Biểu diễn nhị phân của 0.075 bị lệch ở các bit cuối, dẫn tới kết quả không thuần nhất.
```

### 3.2. Sai số tích lũy (Accumulated Round-off Error)

Tại RikkeiPay, mỗi ngày hệ thống xử lý hàng chục triệu yêu cầu AI từ nhiều phòng ban (`Finance`, `CustomerCare`, `Engineering`) trên các môi trường (`dev`, `staging`, `prod`):

- Mỗi giao dịch lệch chỉ $\$0.0000000000000004$.
- Sau $100,000,000$ giao dịch, độ lệch tích lũy có thể lên đến hàng trăm hoặc hàng nghìn USD.
- **Hệ quả nghiệp vụ**:
  - Sai lệch báo cáo quyết toán tài chính cuối tháng giữa RikkeiPay và nhà cung cấp AI Gateway (OpenRouter).
  - Vi phạm quy chuẩn kiểm toán tài chính (SOX Compliance, PCI-DSS).
  - Không thể đối soát khớp chính xác từng cent/micro-dollar trên hệ thống kiểm toán (Audit Log).

---

## 4. Giải Pháp Triệt Để: `java.math.BigDecimal`

Java cung cấp lớp `java.math.BigDecimal` để giải quyết hoàn toàn bài toán độ chính xác số học tùy ý (Arbitrary-precision signed decimal numbers).

### 4.1. Cơ chế hoạt động của `BigDecimal`

Một đối tượng `BigDecimal` được cấu thành bởi hai thành phần:
$$\text{Value} = \text{unscaledValue} \times 10^{-\text{scale}}$$
Trong đó:

1. **`unscaledValue`** (`java.math.BigInteger`): Là một số nguyên có kích thước tùy ý lưu trữ toàn bộ các chữ số có nghĩa.
2. **`scale`** (`int` 32-bit): Là số chữ số đứng sau dấu phẩy thập phân (cơ số 10).

> **Ví dụ**: Số `0.075` được lưu dưới dạng:
>
> - `unscaledValue = 75`
> - `scale = 3`
> $\Rightarrow 75 \times 10^{-3} = 0.075$ (Hoàn toàn chính xác ở cơ số 10, không phụ thuộc biểu diễn nhị phân).

### 4.2. Nguyên tắc Bắt Buộc khi Sử Dụng `BigDecimal` trong Tài Chính

1. **Khởi tạo từ `String` thay vì `double`**:
   - ❌ **Sai**: `new BigDecimal(0.075)` $\rightarrow$ Giá trị thực tế tạo ra là `0.075000000000000004163336342344337026588618755340576171875` do truyền vào một `double` đã bị sai số từ trước.
   - ✅ **Đúng**: `new BigDecimal("0.075")` hoặc `BigDecimal.valueOf(0.075)` $\rightarrow$ Giữ nguyên vẹn chuỗi thập phân chính xác.

2. **Luôn chỉ định `RoundingMode` rõ ràng cho phép chia**:
   - Phép chia trong `BigDecimal` nếu không có `RoundingMode` mà gặp thương số vô hạn tuần hoàn (như $\frac{1}{3}$) sẽ ném ra `ArithmeticException: Non-terminating decimal expansion`.
   - Trong `LlmCostCalculator`, toàn bộ phép chia đều áp dụng `RoundingMode.HALF_UP` (Làm tròn kiểu thương mại / bán chẵn bán lẻ) với độ chính xác cao.

3. **Cố định Scale cho Log Kiểm toán**:
   - Đối với giá LLM Token, sử dụng `scale = 8` kết hợp `formatCost(BigDecimal)` giúp định dạng thống nhất `$0.00000000`, đảm bảo việc truy vấn, lọc log và đối soát trên Langfuse/RikkeiPay Database luôn khớp $100\%$.

---

## 5. Bảng So Sánh Tổng Kết

| Tiêu chí | `float` / `double` | `BigDecimal` |
| :--- | :--- | :--- |
| **Cơ chế biểu diễn** | Nhị phân chuẩn IEEE 754 ($2^{-n}$) | Thập phân chuẩn Base-10 ($10^{-n}$) |
| **Độ chính xác số học** | Xấp xỉ (Khoảng 7 chữ số với `float`, 15-17 chữ số với `double`) | Chính xác tuyệt đối (Tùy ý giới hạn bởi bộ nhớ RAM) |
| **Sai số lũy kế** | Có (Tăng dần theo số lượng giao dịch) | Không có |
| **Khả năng kiểm soát làm tròn** | Rất khó, phụ thuộc FPU của CPU | Rất chặt chẽ (`RoundingMode.HALF_UP`, `HALF_EVEN`,...) |
| **Tốc độ xử lý** | Rất nhanh (Xử lý trực tiếp trên CPU FPU) | Chậm hơn (Xử lý bằng phần mềm đối tượng) |
| **Phù hợp cho** | Đồ họa, Gaming, AI Inference Tensor, Vật lý | **Tài chính, Ngân hàng, Hóa đơn, Token Billing, Audit Log** |

---

package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Mật độ kỹ năng mục tiêu trong một câu cộng hoặc trừ hai số, theo ba giai đoạn học một kỹ năng mới.
 * Chỉ tính các cột mà cả hai số đều có chữ số ("cột chung"), vì chỉ ở đó mới chọn được kỹ năng.
 *
 *   GIOI_THIEU – mọi cột chung dùng kỹ năng mục tiêu. Câu đồng nhất, dễ nhận ra cách gảy:
 *                hợp với những buổi đầu mới học kỹ năng. Kho đề nhỏ (ví dụ cộng 2 chữ số level 4
 *                chỉ có 60 câu), nên không hợp để luyện lâu.
 *   CUNG_CO    – ít nhất một nửa số cột chung (làm tròn lên) dùng kỹ năng mục tiêu; các cột còn lại
 *                dùng một kỹ năng bất kỳ đã học (level ≤ level mục tiêu, kể cả kỹ năng mục tiêu).
 *   HOA_TRON   – ít nhất một cột chung dùng kỹ năng mục tiêu; các cột còn lại như CUNG_CO.
 *                Học sinh phải tự nhận ra cột nào cần kỹ năng nào: đây mới là năng lực thật.
 *
 * Ở các cột không bắt buộc, mỗi kỹ năng đã học có cơ hội như nhau, để kỹ năng cũ được ôn đều.
 */
public enum MatDo {
    GIOI_THIEU,
    CUNG_CO,
    HOA_TRON;

    /** Số cột tối thiểu phải dùng kỹ năng mục tiêu, trong soCot cột có thể chọn kỹ năng (soCot ≥ 1). */
    public int soCotMucTieu(int soCot) {
        return switch (this) {
            case GIOI_THIEU -> soCot;
            case CUNG_CO -> (soCot + 1) / 2;
            case HOA_TRON -> 1;
        };
    }
}

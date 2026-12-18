package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Cách xử lý bước phụ sinh ra khi gảy bạn lớn hoặc kết hợp (level 3, 4):
 * nhớ 1 sang cột trái (phép cộng) hoặc bị mượn 1 ở cột trái (phép trừ).
 */
public enum CheDo {
    /** Bước phụ luôn gảy trực tiếp: không lẫn bạn nhỏ, không nhớ/mượn dây chuyền. */
    THUAN,
    /** Bước phụ được dùng mọi kỹ năng đã học, kể cả nhớ/mượn dây chuyền. */
    TICH_LUY
}

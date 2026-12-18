package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.Objects;
import java.util.Set;

/**
 * Một bước tính của phép nhân hoặc phép chia (một tích riêng, hoặc một chữ số của thương).
 *
 * @param moTa   câu giải thích cho học sinh, ví dụ "2 × 3 = 06 (đọc là 06 để giữ đúng cột)"
 * @param cacBay các bẫy gặp ở bước này
 */
public record BuocTinh(String moTa, Set<Bay> cacBay) {
    public BuocTinh {
        Objects.requireNonNull(moTa);
        cacBay = Set.copyOf(cacBay);
    }
}

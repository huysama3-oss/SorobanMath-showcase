package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Kỹ năng gảy bàn tính khi cộng hoặc trừ một chữ số ở một cột.
 * Thứ tự khai báo cũng là thứ tự học: level 1 → 4.
 */
public enum KyNang {
    TRUC_TIEP(1, "Trực tiếp"),
    BAN_NHO(2, "Bạn nhỏ"),
    BAN_LON(3, "Bạn lớn"),
    KET_HOP(4, "Bạn lớn kết hợp bạn nhỏ");

    private final int level;
    private final String ten;

    KyNang(int level, String ten) {
        this.level = level;
        this.ten = ten;
    }

    public int level() {
        return level;
    }

    public String ten() {
        return ten;
    }

    public static KyNang tuLevel(int level) {
        for (KyNang k : values()) {
            if (k.level == level) return k;
        }
        throw new IllegalArgumentException("Level phải từ 1 đến 4, nhận được: " + level);
    }

    /**
     * Kỹ năng cần dùng khi cột đang hiện chữ số s và phải cộng thêm d.
     * Cùng logic với bộ lọc kiemTraLevelCong cũ, nhưng trả về kỹ năng thay vì true/false,
     * nên dùng được cho mọi nơi cần biết "bước này là bước gì" (PhepCong, Chuoi, gợi ý...).
     */
    public static KyNang khiCong(int s, int d) {
        kiemTraChuSo(s, d);
        if (s + d < 10) {
            // Hạt dưới không tràn → trực tiếp; tràn → phải dùng hạt 5 (bạn nhỏ)
            return (s % 5 + d % 5 < 5) ? TRUC_TIEP : BAN_NHO;
        }
        // +d = +10 − (10 − d). Bớt (10 − d) ở cột này mà hạt dưới vẫn đủ → bạn lớn thuần
        return ((s + d) % 5 <= s % 5) ? BAN_LON : KET_HOP;
    }

    /**
     * Kỹ năng cần dùng khi cột đang hiện chữ số s và phải trừ đi d.
     * Đối xứng với khiCong: bạn nhỏ −d = −5 + (5 − d), bạn lớn −d = −10 + (10 − d).
     */
    public static KyNang khiTru(int s, int d) {
        kiemTraChuSo(s, d);
        if (s >= d) {
            // Hạt dưới đủ để bớt → trực tiếp; thiếu → bớt hạt 5 rồi thêm lại (bạn nhỏ)
            return (s % 5 >= d % 5) ? TRUC_TIEP : BAN_NHO;
        }
        // −d = −10 + (10 − d). Thêm (10 − d) ở cột này mà hạt dưới không tràn → bạn lớn thuần
        int k = 10 - d;
        return (s % 5 + k % 5 < 5) ? BAN_LON : KET_HOP;
    }

    private static void kiemTraChuSo(int s, int d) {
        if (s < 0 || s > 9 || d < 1 || d > 9) {
            throw new IllegalArgumentException("Cần 0 ≤ s ≤ 9 và 1 ≤ d ≤ 9, nhận được s=" + s + ", d=" + d);
        }
    }
}

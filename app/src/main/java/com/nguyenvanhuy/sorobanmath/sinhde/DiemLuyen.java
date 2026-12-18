package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Một "điểm luyện" mà hồ sơ học sinh theo dõi:
 * với cộng, trừ, chuỗi là một bạn (HoSoHocSinh.Ban, ví dụ Bạn lớn +9);
 * với nhân, chia là một bẫy (Bay, ví dụ "Sửa thương: bớt").
 */
public interface DiemLuyen {

    /** Tên hiển thị cho học sinh, giáo viên. */
    String ten();

    /** Mã ổn định để lưu vào database hay file; đọc lại bằng DiemLuyen.tuMa(ma). */
    String ma();

    static DiemLuyen tuMa(String ma) {
        String[] phan = ma.split(":");
        if (phan.length == 2 && phan[0].equals("BAY")) {
            return Bay.valueOf(phan[1]);
        }
        if (phan.length == 4 && phan[0].equals("BAN") && (phan[1].equals("+") || phan[1].equals("-"))) {
            return new HoSoHocSinh.Ban(phan[1].equals("-"), KyNang.valueOf(phan[2]), Integer.parseInt(phan[3]));
        }
        throw new IllegalArgumentException("Mã điểm luyện không hợp lệ: " + ma);
    }
}

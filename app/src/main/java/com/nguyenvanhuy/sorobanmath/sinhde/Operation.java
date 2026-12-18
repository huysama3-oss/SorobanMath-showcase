package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.List;

public interface Operation {

    /**
     * "Chiếc hộp" chứa đề bài hiển thị và đáp án kiểm tra.
     *
     * @param deBai    đề bài dạng chữ, ví dụ "96 + 54", "35 + 12 - 7 + 41", "42 × 3", "1160 : 29"
     * @param dapAn    đáp án (với phép chia: thương)
     * @param soDu     số dư của phép chia; 0 với mọi phép khác và với phép chia hết
     * @param soHang   các số trong đề theo thứ tự, để UI tự hiển thị (cột dọc, flash...).
     *                 Với cộng, trừ và chuỗi: số âm nghĩa là trừ, và dapAn = tổng các số hạng.
     *                 Với nhân: [thừa số 1, thừa số 2]. Với chia: [số bị chia, số chia].
     * @param loiGiai  các bước gảy hạt (cộng, trừ, chuỗi; nhân: cộng dồn tích riêng); rỗng với chia
     * @param buocTinh các bước tính kèm bẫy (nhân, chia); rỗng với cộng, trừ, chuỗi
     */
    record CauHoi(String deBai, long dapAn, long soDu, List<Long> soHang,
                  List<BuocGay> loiGiai, List<BuocTinh> buocTinh) {
        public CauHoi {
            if (soDu < 0) throw new IllegalArgumentException("soDu không được âm: " + soDu);
            soHang = List.copyOf(soHang);
            loiGiai = List.copyOf(loiGiai);
            buocTinh = List.copyOf(buocTinh);
        }

        /** Dùng cho cộng, trừ, chuỗi (không có số dư, không có bước tính). */
        public CauHoi(String deBai, long dapAn, List<Long> soHang, List<BuocGay> loiGiai) {
            this(deBai, dapAn, 0, soHang, loiGiai, List.of());
        }

        /** Giữ tương thích với code cũ chỉ có đề bài và đáp án. */
        public CauHoi(String deBai, long dapAn) {
            this(deBai, dapAn, 0, List.of(), List.of(), List.of());
        }
    }

    /**
     * Sinh một câu hỏi. Level đi từ 1 đến soLevel(); digit1, digit2 là số chữ số của hai số
     * (ý nghĩa cụ thể xem từng phép tính). Cấu hình sai (loiCauHinh khác null) báo
     * IllegalArgumentException với đúng lý do đó.
     */
    CauHoi generateQuestion(int level, int digit1, int digit2);

    /** Số level của phép tính: cộng, trừ, chuỗi có 4; nhân có 3; chia có 5. */
    int soLevel();

    /** Tên ngắn của level để hiện trong app, ví dụ "Bạn nhỏ", "Thương có số 0". */
    String tenLevel(int level);

    /**
     * Lý do cấu hình (level, digit1, digit2) không hợp lệ, hoặc null nếu hợp lệ. Không báo lỗi,
     * nên màn hình chọn level dùng được để ẩn hay làm mờ các lựa chọn không có.
     * Riêng Chuoi: cấu hình hợp lệ vẫn có thể không tạo được câu (chuỗi chỉ cộng quá dài ở level 1, 2),
     * khi đó generateQuestion báo IllegalStateException.
     */
    String loiCauHinh(int level, int digit1, int digit2);

    /** Như loiCauHinh(...) == null. */
    default boolean hopLe(int level, int digit1, int digit2) {
        return loiCauHinh(level, digit1, digit2) == null;
    }

    /** Lỗi chung về level và số chữ số (dùng trong loiCauHinh của từng phép tính), hoặc null. */
    static String loiChung(int level, int soLevel, int digit1, int digit2, int soChuSoToiDa) {
        if (level < 1 || level > soLevel) {
            return "Level phải từ 1 đến " + soLevel + ", nhận được: " + level;
        }
        if (digit1 < 1 || digit1 > soChuSoToiDa) {
            return "digit1 phải từ 1 đến " + soChuSoToiDa + ", nhận được: " + digit1;
        }
        if (digit2 < 1 || digit2 > soChuSoToiDa) {
            return "digit2 phải từ 1 đến " + soChuSoToiDa + ", nhận được: " + digit2;
        }
        return null;
    }

    /** Báo IllegalArgumentException nếu cấu hình sai; dùng ở đầu generateQuestion. */
    default void batBuocHopLe(int level, int digit1, int digit2) {
        String loi = loiCauHinh(level, digit1, digit2);
        if (loi != null) throw new IllegalArgumentException(loi);
    }

    /**
     * Như generateQuestion(level, digit1, digit2), nhưng cố gắng đưa vào câu ít nhất một điểm luyện
     * trong uuTien (thường là các điểm em hay sai, lấy từ HoSoHocSinh.diemYeuNhat).
     * Đây là ưu tiên "mềm": điểm nào không hợp với phép tính, level hay cấu hình này thì bị bỏ qua,
     * và nếu không đưa vào được thì vẫn trả về một câu hợp lệ bình thường.
     * Mặc định bỏ qua uuTien; phép tính nào dựng được câu theo điểm luyện thì ghi đè.
     */
    default CauHoi generateQuestion(int level, int digit1, int digit2, java.util.Set<? extends DiemLuyen> uuTien) {
        return generateQuestion(level, digit1, digit2);
    }
}

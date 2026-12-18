package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.List;

/**
 * Bàn tính ảo: gảy từ trái sang phải như trên soroban và ghi lại kỹ năng của từng bước.
 * Dùng để tạo lời giải, để kiểm tra câu hỏi có đúng level không,
 * và để Chuoi biết trạng thái bàn tính sau mỗi số.
 */
public final class BanTinhAo {

    /** Số cột của bàn tính ảo, đủ cho mọi phép tính trong app. */
    public static final int SO_COT = 20;

    private final int[] cot = new int[SO_COT];

    /** Số số hạng đã cộng/trừ vào sau số ban đầu; dùng để đánh dấu từng bước thuộc số nào. */
    private int soLanGay = 0;

    public BanTinhAo(long soBanDau) {
        if (soBanDau < 0) throw new IllegalArgumentException("Bàn tính chỉ nhận số không âm");
        for (int i = 0; soBanDau > 0; i++, soBanDau /= 10) {
            cot[i] = (int) (soBanDau % 10);
        }
    }

    /** Chữ số đang hiện trên cột viTri (0 = hàng đơn vị). */
    public int chuSoTai(int viTri) {
        if (viTri < 0 || viTri >= SO_COT) {
            throw new IndexOutOfBoundsException("Cột phải từ 0 đến " + (SO_COT - 1) + ", nhận được: " + viTri);
        }
        return cot[viTri];
    }

    public long giaTri() {
        long v = 0;
        for (int i = SO_COT - 1; i >= 0; i--) v = v * 10 + cot[i];
        return v;
    }

    /**
     * Cộng {@code so} vào bàn tính, gảy từ chữ số cao nhất xuống hàng đơn vị.
     * Trả về các bước theo đúng thứ tự gảy, gồm cả các bước nhớ sang cột trái.
     */
    public List<BuocGay> cong(long so) {
        if (so < 0) throw new IllegalArgumentException("Chỉ cộng số không âm");
        int viTriSoHang = ++soLanGay;
        List<BuocGay> buoc = new ArrayList<>();
        String chuSo = Long.toString(so);
        for (int i = 0; i < chuSo.length(); i++) {
            int d = chuSo.charAt(i) - '0';
            if (d != 0) congTaiCot(viTriSoHang, chuSo.length() - 1 - i, d, false, buoc);
        }
        return buoc;
    }

    /**
     * Trừ {@code so} khỏi bàn tính, gảy từ chữ số cao nhất xuống hàng đơn vị.
     * Trả về các bước theo đúng thứ tự gảy, gồm cả các bước bị mượn ở cột trái.
     */
    public List<BuocGay> tru(long so) {
        if (so < 0) throw new IllegalArgumentException("Chỉ trừ số không âm");
        if (so > giaTri()) {
            throw new ArithmeticException("Bàn tính không biểu diễn được số âm: " + giaTri() + " − " + so);
        }
        int viTriSoHang = ++soLanGay;
        List<BuocGay> buoc = new ArrayList<>();
        String chuSo = Long.toString(so);
        for (int i = 0; i < chuSo.length(); i++) {
            int d = chuSo.charAt(i) - '0';
            if (d != 0) truTaiCot(viTriSoHang, chuSo.length() - 1 - i, d, false, buoc);
        }
        return buoc;
    }

    private void congTaiCot(int viTriSoHang, int viTri, int d, boolean laNho, List<BuocGay> buoc) {
        if (viTri >= SO_COT) throw new ArithmeticException("Vượt quá " + SO_COT + " cột của bàn tính");
        int s = cot[viTri];
        buoc.add(new BuocGay(viTriSoHang, viTri, s, false, d, KyNang.khiCong(s, d), laNho));
        if (s + d < 10) {
            cot[viTri] = s + d;
        } else {
            cot[viTri] = s + d - 10;
            congTaiCot(viTriSoHang, viTri + 1, 1, true, buoc); // phần "+10": nhớ 1 sang cột trái
        }
    }

    private void truTaiCot(int viTriSoHang, int viTri, int d, boolean biMuon, List<BuocGay> buoc) {
        if (viTri >= SO_COT) throw new ArithmeticException("Vượt quá " + SO_COT + " cột của bàn tính");
        int s = cot[viTri];
        buoc.add(new BuocGay(viTriSoHang, viTri, s, true, d, KyNang.khiTru(s, d), biMuon));
        if (s >= d) {
            cot[viTri] = s - d;
        } else {
            cot[viTri] = s - d + 10;
            truTaiCot(viTriSoHang, viTri + 1, 1, true, buoc); // phần "−10": bớt 1 ở cột trái
        }
    }
}

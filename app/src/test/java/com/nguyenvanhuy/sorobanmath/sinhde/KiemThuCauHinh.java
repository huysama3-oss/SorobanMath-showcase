package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.List;
import java.util.Random;

/**
 * Bộ test cho phần thông tin của Operation (soLevel, tenLevel, loiCauHinh), JUnit 4.
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuCauHinh"
 */
public class KiemThuCauHinh extends KiemThuCoSo {

    private static List<Operation> cacPhepTinh() {
        return List.of(
                new PhepCong(new Random(1), CheDo.THUAN),
                new PhepTru(new Random(1), CheDo.THUAN),
                new Chuoi(5, true, new Random(1), CheDo.THUAN),
                new PhepNhan(new Random(1)),
                new PhepChia(new Random(1), PhepChia.CachUocThuong.CHU_SO_DAU));
    }

    // 1. loiCauHinh khớp hoàn toàn với generateQuestion: null ⇔ sinh được câu, khác null ⇔ báo
    //    IllegalArgumentException với đúng câu đó. Duyệt cả các giá trị sai ở biên (0, quá lớn).
    @Test
    public void loiCauHinhKhopGenerateQuestion() {
        for (Operation op : cacPhepTinh()) {
            String ten = op.getClass().getSimpleName();
            int soHopLe = 0;
            for (int level = 0; level <= op.soLevel() + 1; level++) {
                for (int d1 = 0; d1 <= 20; d1++) {
                    for (int d2 = 0; d2 <= 20; d2++) {
                        String loi = op.loiCauHinh(level, d1, d2);
                        String cauHinh = ten + " level " + level + ", " + d1 + "/" + d2;
                        kiemTra(op.hopLe(level, d1, d2) == (loi == null), cauHinh + ": hopLe khác loiCauHinh");
                        try {
                            op.generateQuestion(level, d1, d2);
                            kiemTra(loi == null, cauHinh + ": sinh được câu nhưng loiCauHinh = " + loi);
                            soHopLe++;
                        } catch (IllegalArgumentException e) {
                            kiemTra(loi != null && loi.equals(e.getMessage()),
                                    cauHinh + ": báo lỗi \"" + e.getMessage() + "\" nhưng loiCauHinh = " + loi);
                        } catch (IllegalStateException e) {
                            // Chỉ chuỗi mới được "hợp lệ nhưng không tạo được câu"
                            kiemTra(op instanceof Chuoi && loi == null, cauHinh + ": IllegalStateException " + e.getMessage());
                        }
                    }
                }
            }
            kiemTra(soHopLe > 0, ten + ": phải có cấu hình hợp lệ");
        }
    }

    // 2. Mỗi level có tên, và level ngoài khoảng thì báo lỗi
    @Test
    public void tenLevel() {
        for (Operation op : cacPhepTinh()) {
            String ten = op.getClass().getSimpleName();
            for (int level = 1; level <= op.soLevel(); level++) {
                String t = op.tenLevel(level);
                kiemTra(t != null && !t.isEmpty(), ten + " level " + level + ": thiếu tên");
            }
            for (int sai : new int[]{0, op.soLevel() + 1}) {
                try {
                    op.tenLevel(sai);
                    kiemTra(false, ten + ": tenLevel(" + sai + ") phải báo lỗi");
                } catch (IllegalArgumentException e) {
                    kiemTra(true, "");
                }
            }
        }
        kiemTra(new PhepCong().tenLevel(2).equals("Bạn nhỏ"), "cộng level 2 là Bạn nhỏ");
        kiemTra(new PhepChia().tenLevel(4).equals("Sửa thương từ 2 đơn vị"), "chia level 4 là Sửa thương từ 2 đơn vị");
    }

    // 3. BoDe báo cấu hình sai bằng lý do của loiCauHinh
    @Test
    public void boDeDungLoiCauHinh() {
        try {
            new BoDe.Builder().them("Trừ", new PhepTru(), 3, 1, 1, 1);
            kiemTra(false, "trừ 1 − 1 chữ số level 3 phải báo lỗi");
        } catch (IllegalArgumentException e) {
            kiemTra(e.getMessage().contains(new PhepTru().loiCauHinh(3, 1, 1)), "thông báo phải chứa lý do: " + e.getMessage());
        }
        try {
            new BoDe.Builder().them("Chuỗi dài chỉ cộng", new Chuoi(30, false), 1, 1, 1, 1);
            kiemTra(false, "chuỗi 30 số chỉ cộng level 1 phải báo lỗi");
        } catch (IllegalArgumentException e) {
            kiemTra(e.getMessage().contains("không tạo được câu"), "phải báo không tạo được câu: " + e.getMessage());
        }
    }
}

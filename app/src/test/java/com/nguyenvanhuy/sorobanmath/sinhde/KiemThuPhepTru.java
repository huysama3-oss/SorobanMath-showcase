package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Bộ test cho PhepTru (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuPhepTru"
 */
public class KiemThuPhepTru extends KiemThuCoSo {

    // 1. Đối chiếu KyNang.khiTru (và khiCong) với mô hình hạt độc lập:
    //    mỗi cột có 1 hạt trên (giá trị 5) và 4 hạt dưới (giá trị 1)
    @Test
    public void kiemTraKyNangTheoMoHinhHat() {
        System.out.println("[1] Kỹ năng khớp mô hình hạt");
        for (int s = 0; s <= 9; s++) {
            for (int d = 1; d <= 9; d++) {
                kiemTra(KyNang.khiTru(s, d) == truTheoHat(s, d), "trừ: S=" + s + ", d=" + d);
                kiemTra(KyNang.khiCong(s, d) == congTheoHat(s, d), "cộng: S=" + s + ", d=" + d);
            }
        }
    }

    /** Thêm x trực tiếp được khi hạt trên và hạt dưới đều không tràn. */
    private static boolean themTrucTiep(int s, int x) {
        return s / 5 + x / 5 <= 1 && s % 5 + x % 5 <= 4;
    }

    /** Bớt x trực tiếp được khi hạt trên và hạt dưới đều không thiếu. */
    private static boolean botTrucTiep(int s, int x) {
        return s / 5 >= x / 5 && s % 5 >= x % 5;
    }

    private static KyNang congTheoHat(int s, int d) {
        if (themTrucTiep(s, d)) return KyNang.TRUC_TIEP;
        if (s + d < 10) return KyNang.BAN_NHO;                               // +5 − (5 − d)
        return botTrucTiep(s, 10 - d) ? KyNang.BAN_LON : KyNang.KET_HOP;    // +10 − (10 − d)
    }

    private static KyNang truTheoHat(int s, int d) {
        if (botTrucTiep(s, d)) return KyNang.TRUC_TIEP;
        if (s >= d) return KyNang.BAN_NHO;                                   // −5 + (5 − d)
        return themTrucTiep(s, 10 - d) ? KyNang.BAN_LON : KyNang.KET_HOP;   // −10 + (10 − d)
    }

    // 2. Bàn tính ảo trừ đúng, và phân loại đúng các ví dụ đã biết
    @Test
    public void kiemTraBanTinhAo() {
        System.out.println("[2] Bàn tính ảo (phép trừ)");
        Random r = new Random(1);
        for (int i = 0; i < 20000; i++) {
            long a = Math.floorMod(r.nextLong(), 1_000_000_000_000_000_000L);
            long b = Math.floorMod(r.nextLong(), a + 1);
            BanTinhAo bt = new BanTinhAo(a);
            bt.tru(b);
            kiemTra(bt.giaTri() == a - b, a + " - " + b);
        }

        try {
            new BanTinhAo(5).tru(7);
            kiemTra(false, "5 - 7 phải báo lỗi số âm");
        } catch (ArithmeticException e) {
            kiemTra(true, "");
        }

        // 52 − 27: chục 5−2 bạn nhỏ (số 5 chỉ có hạt trên); đơn vị 2−7 kết hợp; chục bị mượn 3−1 trực tiếp
        kiemTra(kyNang(new BanTinhAo(52).tru(27)).equals(
                List.of(KyNang.BAN_NHO, KyNang.KET_HOP, KyNang.TRUC_TIEP)), "52 - 27");
        // 82 − 27: chục 8−2 trực tiếp; đơn vị 2−7 kết hợp; chục bị mượn 6−1 trực tiếp
        kiemTra(kyNang(new BanTinhAo(82).tru(27)).equals(
                List.of(KyNang.TRUC_TIEP, KyNang.KET_HOP, KyNang.TRUC_TIEP)), "82 - 27");
        // 55 − 8: đơn vị 5−8 bạn lớn; chục đang 5 bị mượn 1 → bạn nhỏ
        kiemTra(kyNang(new BanTinhAo(55).tru(8)).equals(
                List.of(KyNang.BAN_LON, KyNang.BAN_NHO)), "55 - 8");
        // 1003 − 7: mượn dây chuyền qua hai cột 0
        BanTinhAo bt = new BanTinhAo(1003);
        kiemTra(kyNang(bt.tru(7)).equals(
                List.of(KyNang.KET_HOP, KyNang.BAN_LON, KyNang.BAN_LON, KyNang.TRUC_TIEP)), "1003 - 7");
        kiemTra(bt.giaTri() == 996, "1003 - 7 = 996");
    }

    // 3. Cam kết level ở mọi cấu hình, cả hai chế độ
    @Test
    public void kiemTraCamKetLevel() {
        System.out.println("[3] Cam kết level");
        int[][] cauHinh = {{1, 1}, {2, 1}, {2, 2}, {3, 2}, {3, 3}, {4, 4}, {4, 1}, {6, 6}, {18, 18}, {18, 1}};
        for (CheDo cheDo : CheDo.values()) {
            PhepTru pt = new PhepTru(new Random(2024), cheDo);
            for (int level = 1; level <= 4; level++) {
                KyNang mucTieu = KyNang.tuLevel(level);
                int cauCoMuonKhongTrucTiep = 0;
                int tong = 0;
                for (int[] ch : cauHinh) {
                    if (level >= 3 && ch[0] == 1 && ch[1] == 1) continue; // không làm được, test ở [5]
                    for (int n = 0; n < 5000; n++) {
                        Operation.CauHoi q = pt.generateQuestion(level, ch[0], ch[1]);
                        long a = q.soHang().get(0);
                        long b = -q.soHang().get(1); // số hạng thứ hai lưu dạng âm (= trừ)
                        kiemTra(q.soHang().get(1) < 0, "số trừ phải lưu dạng âm");
                        String ten = cheDo + " L" + level + " " + q.deBai();
                        tong++;

                        kiemTra(q.deBai().equals(a + " - " + b), ten + ": đề bài sai định dạng");
                        kiemTra(q.dapAn() == a - b && q.dapAn() >= 0, ten + ": đáp án sai hoặc âm");
                        kiemTra(Long.toString(a).length() == ch[0], ten + ": sai số chữ số của số bị trừ");
                        kiemTra(Long.toString(b).length() == ch[1], ten + ": sai số chữ số của số trừ");
                        kiemTra(kyNang(q.loiGiai()).equals(kyNang(new BanTinhAo(a).tru(b))),
                                ten + ": lời giải không khớp bàn tính ảo");

                        boolean cotDauTrucTiep = level >= 3 && ch[0] == ch[1];
                        boolean coBuocMucTieu = false;
                        boolean coMuonKhongTrucTiep = false;
                        for (BuocGay bg : q.loiGiai()) {
                            kiemTra(bg.laTru(), ten + ": bước không phải phép trừ " + bg);
                            if (bg.laNhoMuon()) {
                                if (bg.kyNang() != KyNang.TRUC_TIEP) coMuonKhongTrucTiep = true;
                                if (cheDo == CheDo.THUAN) {
                                    kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": bước mượn không trực tiếp " + bg);
                                } else {
                                    kiemTra(bg.kyNang().level() <= level, ten + ": bước mượn vượt level " + bg);
                                }
                            } else if (cotDauTrucTiep && bg.cot() == ch[0] - 1) {
                                kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": cột đầu phải trực tiếp " + bg);
                            } else {
                                kiemTra(bg.kyNang() == mucTieu, ten + ": bước chính sai kỹ năng " + bg);
                                coBuocMucTieu = true;
                            }
                        }
                        kiemTra(coBuocMucTieu, ten + ": không có bước nào dùng kỹ năng mục tiêu");
                        if (coMuonKhongTrucTiep) cauCoMuonKhongTrucTiep++;
                    }
                }
                if (level >= 3) {
                    System.out.printf("    %-8s level %d: %5.1f%% câu có bước mượn cần bạn nhỏ hoặc mượn dây chuyền%n",
                            cheDo, level, 100.0 * cauCoMuonKhongTrucTiep / tong);
                }
            }
        }
    }

    // 4. Chữ số d (bạn) được chọn đều nhau
    @Test
    public void kiemTraBanDuocLuyenDeu() {
        System.out.println("[4] Các bạn được luyện đều (90.000 câu mỗi level, đếm chữ số hàng đơn vị của số trừ)");
        PhepTru pt = new PhepTru(new Random(7), CheDo.THUAN);
        for (int level = 1; level <= 4; level++) {
            int digit1 = level >= 3 ? 2 : 1; // level 3, 4 cần cột bên trái để mượn
            int[] dem = new int[10];
            for (int n = 0; n < 90000; n++) {
                dem[(int) (Math.abs(pt.generateQuestion(level, digit1, 1).soHang().get(1)) % 10)]++;
            }
            int min = Integer.MAX_VALUE, max = 0;
            StringBuilder sb = new StringBuilder();
            for (int d = 1; d <= 9; d++) {
                if (dem[d] == 0) continue;
                min = Math.min(min, dem[d]);
                max = Math.max(max, dem[d]);
                sb.append(String.format(" −%d:%4.1f%%", d, 100.0 * dem[d] / 90000));
            }
            System.out.println("    level " + level + ":" + sb);
            kiemTra((double) max / min < 1.1, "level " + level + ": các bạn lệch nhau quá nhiều");
        }
    }

    // 5. Đầu vào sai phải báo lỗi rõ ràng
    @Test
    public void kiemTraDauVaoSai() {
        System.out.println("[5] Đầu vào sai");
        PhepTru pt = new PhepTru();
        int[][] sai = {{1, 1, 2}, {3, 1, 1}, {4, 1, 1}, {0, 2, 2}, {5, 2, 2}, {1, 0, 1}, {1, 2, 0}, {1, 19, 2}};
        for (int[] x : sai) {
            try {
                pt.generateQuestion(x[0], x[1], x[2]);
                kiemTra(false, "level=" + x[0] + ", digit1=" + x[1] + ", digit2=" + x[2] + " phải báo lỗi");
            } catch (IllegalArgumentException e) {
                kiemTra(true, "");
            }
        }
    }

    // 6. Cùng seed → cùng dãy câu hỏi
    @Test
    public void kiemTraSeed() {
        System.out.println("[6] Cùng seed thì cùng đề");
        PhepTru p1 = new PhepTru(new Random(42), CheDo.THUAN);
        PhepTru p2 = new PhepTru(new Random(42), CheDo.THUAN);
        for (int i = 0; i < 200; i++) {
            int level = 1 + i % 4;
            kiemTra(p1.generateQuestion(level, 3, 2).deBai().equals(p2.generateQuestion(level, 3, 2).deBai()),
                    "seed 42, câu " + i);
        }
    }

    @Test
    public void inViDuLoiGiai() {
        System.out.println("[7] Ví dụ lời giải");
        PhepTru pt = new PhepTru(new Random(3), CheDo.THUAN);
        int[][] viDu = {{1, 2, 2}, {2, 2, 2}, {3, 2, 1}, {3, 2, 2}, {4, 3, 2}};
        for (int[] x : viDu) {
            Operation.CauHoi q = pt.generateQuestion(x[0], x[1], x[2]);
            System.out.println("    Level " + x[0] + ": " + q.deBai() + " = " + q.dapAn());
            for (BuocGay b : q.loiGiai()) System.out.println("        " + b.moTa());
        }
    }

    private static List<KyNang> kyNang(List<BuocGay> buoc) {
        List<KyNang> ds = new ArrayList<>();
        for (BuocGay b : buoc) ds.add(b.kyNang());
        return ds;
    }
}

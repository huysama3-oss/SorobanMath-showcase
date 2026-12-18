package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Bộ test cho PhepCong (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuPhepCong"
 */
public class KiemThuPhepCong extends KiemThuCoSo {

    // 1. KyNang.khiCong phải cho kết quả giống hệt bộ lọc kiemTraLevelCong cũ ở cả 90 cặp (S, d)
    @Test
    public void kiemTraKyNangKhopBoLocCu() {
        System.out.println("[1] KyNang.khiCong khớp bộ lọc cũ");
        for (int s = 0; s <= 9; s++) {
            for (int d = 1; d <= 9; d++) {
                int level = KyNang.khiCong(s, d).level();
                for (int l = 1; l <= 4; l++) {
                    kiemTra(boLocCu(l, s, d) == (l == level),
                            "S=" + s + ", d=" + d + ", level " + l);
                }
            }
        }
    }

    private static boolean boLocCu(int level, int S, int d) {
        switch (level) {
            case 1: return (S + d < 10) && ((S % 5 + d % 5) < 5);
            case 2: return (S < 5) && (d < 5) && ((S % 5 + d % 5) >= 5);
            case 3: return (S + d >= 10) && ((S + d) % 5 <= S % 5);
            case 4: return (S + d >= 10) && ((S + d) % 5 > S % 5);
            default: return false;
        }
    }

    // 2. Bàn tính ảo cộng đúng, và phân loại đúng các ví dụ đã biết
    @Test
    public void kiemTraBanTinhAo() {
        System.out.println("[2] Bàn tính ảo");
        Random r = new Random(1);
        for (int i = 0; i < 20000; i++) {
            long a = Math.floorMod(r.nextLong(), 1_000_000_000_000_000_000L);
            long b = Math.floorMod(r.nextLong(), 1_000_000_000_000_000_000L);
            BanTinhAo bt = new BanTinhAo(a);
            bt.cong(b);
            kiemTra(bt.giaTri() == a + b, a + " + " + b);
        }

        // 96 + 54: nhớ từ hàng đơn vị vào hàng chục đang là 4 → bạn nhỏ
        List<KyNang> buoc96 = kyNang(new BanTinhAo(96).cong(54));
        kiemTra(buoc96.equals(List.of(KyNang.BAN_LON, KyNang.TRUC_TIEP, KyNang.BAN_LON, KyNang.BAN_NHO)),
                "96 + 54 → " + buoc96);

        // 954 + 56: nhớ vào hàng trăm đang là 9 → nhớ dây chuyền (bạn lớn ở bước nhớ)
        List<BuocGay> buoc954 = new BanTinhAo(954).cong(56);
        kiemTra(buoc954.stream().anyMatch(b -> b.laNhoMuon() && b.kyNang() == KyNang.BAN_LON),
                "954 + 56 phải có nhớ dây chuyền");
    }

    // 3. Cam kết level ở mọi cấu hình, cả hai chế độ nhớ
    @Test
    public void kiemTraCamKetLevel() {
        System.out.println("[3] Cam kết level");
        int[][] cauHinh = {{1, 1}, {2, 2}, {3, 2}, {2, 3}, {3, 3}, {4, 4}, {1, 4}, {4, 1}, {6, 6}, {18, 18}};
        for (CheDo cheDo : CheDo.values()) {
            PhepCong pc = new PhepCong(new Random(2024), cheDo);
            for (int level = 1; level <= 4; level++) {
                KyNang mucTieu = KyNang.tuLevel(level);
                int cauCoNhoKhongTrucTiep = 0;
                int tong = 0;
                for (int[] ch : cauHinh) {
                    for (int n = 0; n < 5000; n++) {
                        Operation.CauHoi q = pc.generateQuestion(level, ch[0], ch[1]);
                        long a = q.soHang().get(0);
                        long b = q.soHang().get(1);
                        String ten = cheDo + " L" + level + " " + q.deBai();
                        tong++;

                        kiemTra(q.deBai().equals(a + " + " + b), ten + ": đề bài sai định dạng");
                        kiemTra(q.dapAn() == a + b, ten + ": đáp án sai");
                        kiemTra(Long.toString(a).length() == ch[0], ten + ": sai số chữ số của số thứ nhất");
                        kiemTra(Long.toString(b).length() == ch[1], ten + ": sai số chữ số của số thứ hai");
                        kiemTra(kyNang(q.loiGiai()).equals(kyNang(new BanTinhAo(a).cong(b))),
                                ten + ": lời giải không khớp bàn tính ảo");

                        boolean coBuocMucTieu = false;
                        boolean coNhoKhongTrucTiep = false;
                        for (BuocGay bg : q.loiGiai()) {
                            if (bg.laNhoMuon()) {
                                if (bg.kyNang() != KyNang.TRUC_TIEP) coNhoKhongTrucTiep = true;
                                if (cheDo == CheDo.THUAN) {
                                    kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": bước nhớ không trực tiếp " + bg);
                                } else {
                                    kiemTra(bg.kyNang().level() <= level, ten + ": bước nhớ vượt level " + bg);
                                }
                            } else if (bg.cot() >= ch[0]) {
                                kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": cộng vào cột trống phải trực tiếp " + bg);
                            } else {
                                kiemTra(bg.kyNang() == mucTieu, ten + ": bước chính sai kỹ năng " + bg);
                                coBuocMucTieu = true;
                            }
                        }
                        kiemTra(coBuocMucTieu, ten + ": không có bước nào dùng kỹ năng mục tiêu");
                        if (coNhoKhongTrucTiep) cauCoNhoKhongTrucTiep++;
                    }
                }
                if (level >= 3) {
                    System.out.printf("    %-8s level %d: %5.1f%% câu có bước nhớ cần bạn nhỏ hoặc nhớ dây chuyền%n",
                            cheDo, level, 100.0 * cauCoNhoKhongTrucTiep / tong);
                }
            }
        }
    }

    // 4. Chữ số d (bạn) được chọn đều nhau
    @Test
    public void kiemTraBanDuocLuyenDeu() {
        System.out.println("[4] Các bạn được luyện đều (số 1 chữ số, 90.000 câu mỗi level)");
        PhepCong pc = new PhepCong(new Random(7), CheDo.THUAN);
        for (int level = 1; level <= 4; level++) {
            int[] dem = new int[10];
            for (int n = 0; n < 90000; n++) {
                dem[(int) (long) pc.generateQuestion(level, 1, 1).soHang().get(1)]++;
            }
            int min = Integer.MAX_VALUE, max = 0;
            StringBuilder sb = new StringBuilder();
            for (int d = 1; d <= 9; d++) {
                if (dem[d] == 0) continue;
                min = Math.min(min, dem[d]);
                max = Math.max(max, dem[d]);
                sb.append(String.format(" +%d:%4.1f%%", d, 100.0 * dem[d] / 90000));
            }
            System.out.println("    level " + level + ":" + sb);
            kiemTra((double) max / min < 1.1, "level " + level + ": các bạn lệch nhau quá nhiều");
        }
    }

    // 5. Đầu vào sai phải báo lỗi rõ ràng
    @Test
    public void kiemTraDauVaoSai() {
        System.out.println("[5] Đầu vào sai");
        PhepCong pc = new PhepCong();
        int[][] sai = {{0, 2, 2}, {5, 2, 2}, {1, 0, 2}, {1, 2, 0}, {1, 19, 2}, {1, -1, 2}};
        for (int[] x : sai) {
            try {
                pc.generateQuestion(x[0], x[1], x[2]);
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
        PhepCong p1 = new PhepCong(new Random(42), CheDo.THUAN);
        PhepCong p2 = new PhepCong(new Random(42), CheDo.THUAN);
        for (int i = 0; i < 200; i++) {
            int level = 1 + i % 4;
            kiemTra(p1.generateQuestion(level, 3, 2).deBai().equals(p2.generateQuestion(level, 3, 2).deBai()),
                    "seed 42, câu " + i);
        }
    }

    @Test
    public void inViDuLoiGiai() {
        System.out.println("[7] Ví dụ lời giải");
        PhepCong pc = new PhepCong(new Random(3), CheDo.THUAN);
        for (int level = 1; level <= 4; level++) {
            Operation.CauHoi q = pc.generateQuestion(level, 2, 2);
            System.out.println("    Level " + level + ": " + q.deBai() + " = " + q.dapAn());
            for (BuocGay b : q.loiGiai()) System.out.println("        " + b.moTa());
        }
    }

    private static List<KyNang> kyNang(List<BuocGay> buoc) {
        List<KyNang> ds = new ArrayList<>();
        for (BuocGay b : buoc) ds.add(b.kyNang());
        return ds;
    }
}

package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho PhepNhan (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuPhepNhan"
 */
public class KiemThuPhepNhan extends KiemThuCoSo {

    // 1. Lời giải các ví dụ trong tài liệu
    @Test
    public void kiemTraLoiGiai() {
        System.out.println("[1] Lời giải các ví dụ trong tài liệu");
        kiemTra(bay(PhepNhan.giai(36, 4)).equals(List.of(Set.of(Bay.TICH_RIENG_HAI_CHU_SO), Set.of(Bay.TICH_RIENG_HAI_CHU_SO))),
                "36 × 4: hai tích riêng 12 và 24");
        List<BuocTinh> b42 = PhepNhan.giai(42, 3);
        kiemTra(bay(b42).equals(List.of(Set.of(Bay.TICH_RIENG_HAI_CHU_SO), Set.of(Bay.TICH_RIENG_MOT_CHU_SO))),
                "42 × 3: 12 rồi 06");
        kiemTra(b42.get(1).moTa().startsWith("2 × 3 = 06"), "42 × 3: bước 2 phải ghi 06, nhận " + b42.get(1).moTa());
        kiemTra(PhepNhan.giai(34, 26).size() == 4, "34 × 26 phải có 4 tích riêng");
        long giua = PhepNhan.giai(205, 43).stream().filter(b -> b.cacBay().contains(Bay.SO_0_GIUA)).count();
        kiemTra(giua == 2, "205 × 43: số 0 ở giữa nhân với 4 và 3 → 2 bước nhảy cột, nhận " + giua);
        long cuoi = PhepNhan.giai(350, 47).stream().filter(b -> b.cacBay().contains(Bay.SO_0_CUOI)).count();
        kiemTra(cuoi == 2, "350 × 47: số 0 ở cuối → 2 bước, nhận " + cuoi);

        // Cộng dồn tích riêng: 42 × 3 = 12 (hàng chục) rồi 06 (hàng đơn vị) → 126
        List<BuocGay> gay = PhepNhan.congDon(42, 3);
        kiemTra(giaTri(gay) == 126 && gay.get(0).viTriSoHang() == 1 && gay.get(gay.size() - 1).viTriSoHang() == 2,
                "42 × 3: cộng dồn 120 rồi 6 ra 126");
    }

    // 2. Cam kết level ở nhiều cấu hình
    @Test
    public void kiemTraCamKet() {
        System.out.println("[2] Cam kết level");
        int[][] cauHinh = {{1, 1}, {2, 1}, {1, 2}, {3, 1}, {2, 2}, {3, 2}, {3, 3}, {4, 4}, {1, 5}, {9, 9}};
        PhepNhan pn = new PhepNhan(new Random(2024));
        for (int level = 1; level <= 3; level++) {
            int buocMotChuSo = 0, buocSo0 = 0, tongBuoc = 0;
            for (int[] ch : cauHinh) {
                if (level >= 2 && ch[0] == 1 && ch[1] == 1) continue; // không làm được, test ở [3]
                for (int n = 0; n < 5000; n++) {
                    Operation.CauHoi q = pn.generateQuestion(level, ch[0], ch[1]);
                    long a = q.soHang().get(0);
                    long b = q.soHang().get(1);
                    String sa = Long.toString(a), sb = Long.toString(b);
                    String ten = "L" + level + " " + q.deBai();

                    kiemTra(q.deBai().equals(a + " × " + b), ten + ": đề bài sai định dạng");
                    kiemTra(q.dapAn() == a * b && q.soDu() == 0, ten + ": đáp án sai");
                    kiemTra(sa.length() == ch[0] && sb.length() == ch[1], ten + ": sai số chữ số");
                    kiemTra(a != 1 && b != 1, ten + ": thừa số bằng 1");
                    // Cộng dồn tích riêng trên bàn tính: các bước gảy cộng lại đúng bằng tích, theo thứ tự tích riêng
                    kiemTra(giaTri(q.loiGiai()) == a * b, ten + ": cộng dồn tích riêng phải ra đúng tích");
                    int truoc = 0;
                    for (BuocGay bg : q.loiGiai()) {
                        kiemTra(bg.viTriSoHang() >= truoc && bg.viTriSoHang() >= 1 && bg.viTriSoHang() <= ch[0] * ch[1],
                                ten + ": bước gảy phải theo thứ tự tích riêng");
                        truoc = bg.viTriSoHang();
                    }
                    kiemTra(q.buocTinh().size() == ch[0] * ch[1], ten + ": phải có " + ch[0] * ch[1] + " tích riêng");

                    // Phân loại độc lập từ chữ số
                    boolean coSo0 = sa.contains("0") || sb.contains("0");
                    boolean coTichNho = false, moiTichLon = true;
                    int idx = 0;
                    for (int i = 0; i < sa.length(); i++) {
                        for (int j = 0; j < sb.length(); j++) {
                            int x = sa.charAt(i) - '0', y = sb.charAt(j) - '0';
                            boolean giua = (x == 0 && i > 0 && i < sa.length() - 1) || (y == 0 && j > 0 && j < sb.length() - 1);
                            Bay mongDoi = (x == 0 || y == 0) ? (giua ? Bay.SO_0_GIUA : Bay.SO_0_CUOI)
                                    : (x * y < 10 ? Bay.TICH_RIENG_MOT_CHU_SO : Bay.TICH_RIENG_HAI_CHU_SO);
                            if (x * y < 10) moiTichLon = false;
                            if (x != 0 && y != 0 && x * y < 10) coTichNho = true;
                            kiemTra(q.buocTinh().get(idx).cacBay().equals(Set.of(mongDoi)),
                                    ten + ": bước " + (idx + 1) + " phải là " + mongDoi);
                            if (mongDoi == Bay.TICH_RIENG_MOT_CHU_SO) buocMotChuSo++;
                            if (mongDoi == Bay.SO_0_GIUA || mongDoi == Bay.SO_0_CUOI) buocSo0++;
                            tongBuoc++;
                            idx++;
                        }
                    }
                    switch (level) {
                        case 1 -> kiemTra(!coSo0 && moiTichLon, ten + ": level 1 phải mọi tích riêng ≥ 10, không có 0");
                        case 2 -> kiemTra(!coSo0 && coTichNho, ten + ": level 2 phải có tích riêng < 10, không có 0");
                        default -> {
                            kiemTra(coSo0, ten + ": level 3 phải có số 0");
                            // Có thừa số từ 3 chữ số thì phải có số 0 ở giữa (bẫy nhảy cột thật)
                            boolean coGiua = so0OGiua(sa) || so0OGiua(sb);
                            if (sa.length() >= 3 || sb.length() >= 3) kiemTra(coGiua, ten + ": phải có số 0 ở giữa");
                            // Không có câu hai thừa số cùng tròn chục
                            kiemTra(!(sa.length() >= 2 && sb.length() >= 2 && sa.endsWith("0") && sb.endsWith("0")),
                                    ten + ": hai thừa số cùng tròn chục");
                        }
                    }
                }
            }
            System.out.printf("    level %d: %4.1f%% tích riêng 1 chữ số, %4.1f%% bước gặp số 0%n",
                    level, 100.0 * buocMotChuSo / tongBuoc, 100.0 * buocSo0 / tongBuoc);
        }
    }

    // 3. Đầu vào sai
    @Test
    public void kiemTraDauVaoSai() {
        System.out.println("[3] Đầu vào sai");
        PhepNhan pn = new PhepNhan();
        int[][] sai = {{0, 2, 1}, {4, 2, 1}, {1, 0, 1}, {1, 2, 0}, {1, 10, 1}, {3, 1, 1}, {2, 1, 1}};
        for (int[] x : sai) {
            try {
                pn.generateQuestion(x[0], x[1], x[2]);
                kiemTra(false, "level=" + x[0] + ", digit1=" + x[1] + ", digit2=" + x[2] + " phải báo lỗi");
            } catch (IllegalArgumentException e) {
                kiemTra(true, "");
            }
        }
    }

    // 4. Cùng seed → cùng đề
    @Test
    public void kiemTraSeed() {
        System.out.println("[4] Cùng seed thì cùng đề");
        PhepNhan p1 = new PhepNhan(new Random(42));
        PhepNhan p2 = new PhepNhan(new Random(42));
        for (int i = 0; i < 300; i++) {
            int level = 1 + i % 3;
            kiemTra(p1.generateQuestion(level, 3, 2).deBai().equals(p2.generateQuestion(level, 3, 2).deBai()), "câu " + i);
        }
    }

    @Test
    public void inViDu() {
        System.out.println("[5] Ví dụ lời giải");
        PhepNhan pn = new PhepNhan(new Random(3));
        int[][] viDu = {{1, 2, 1}, {2, 2, 1}, {2, 2, 2}, {3, 3, 2}};
        for (int[] x : viDu) {
            Operation.CauHoi q = pn.generateQuestion(x[0], x[1], x[2]);
            System.out.println("    Level " + x[0] + ": " + q.deBai() + " = " + q.dapAn());
            for (BuocTinh b : q.buocTinh()) System.out.println("        " + b.moTa());
        }
    }

    /** Giá trị cộng dồn của các bước gảy (bước nhớ đã nằm trong ±d·10^cột của bước chính). */
    private static long giaTri(List<BuocGay> buoc) {
        long v = 0;
        for (BuocGay b : buoc) {
            if (b.laNhoMuon()) continue;
            long p = 1;
            for (int k = 0; k < b.cot(); k++) p *= 10;
            v += (b.laTru() ? -1 : 1) * b.chuSo() * p;
        }
        return v;
    }

    private static boolean so0OGiua(String so) {
        for (int i = 1; i < so.length() - 1; i++) if (so.charAt(i) == '0') return true;
        return false;
    }

    private static List<Set<Bay>> bay(List<BuocTinh> buoc) {
        return buoc.stream().map(BuocTinh::cacBay).toList();
    }
}

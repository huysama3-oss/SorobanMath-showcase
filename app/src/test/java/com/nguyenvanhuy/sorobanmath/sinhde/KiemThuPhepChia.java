package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho PhepChia (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuPhepChia"
 *
 * Test tự cài lại phép chia dài và hai cách nhẩm thương một cách độc lập (dựa trên chuỗi chữ số),
 * rồi so từng bước với lời giải của PhepChia.
 */
public class KiemThuPhepChia extends KiemThuCoSo {

    private static final PhepChia.CachUocThuong A = PhepChia.CachUocThuong.CHU_SO_DAU;
    private static final PhepChia.CachUocThuong B = PhepChia.CachUocThuong.LAM_TRON;

    // ---------- Cài đặt độc lập để đối chiếu ----------

    /** Thương thử: lấy phần đầu của r (theo chuỗi), chia cho chữ số đầu (cách A) hoặc chữ số đầu đã làm tròn (cách B). */
    private static int uocDocLap(long r, long soChia, PhepChia.CachUocThuong cach) {
        String sc = Long.toString(soChia), sr = Long.toString(r);
        if (sc.length() == 1) return (int) (r / soChia);
        long dau = Long.parseLong(sr.substring(0, sr.length() - (sc.length() - 1)));
        int d1 = sc.charAt(0) - '0', d2 = sc.charAt(1) - '0';
        int chia = (cach == B && d2 >= 5) ? d1 + 1 : d1;
        return (int) Math.max(1, Math.min(9, dau / chia));
    }

    /** Các bẫy mong đợi ở từng bước, tính bằng phép chia dài độc lập. */
    private static List<Set<Bay>> bayMongDoi(long soBiChia, long soChia, PhepChia.CachUocThuong cach) {
        List<Set<Bay>> ds = new ArrayList<>();
        String s = Long.toString(soBiChia);
        long r = 0;
        boolean batDau = false;
        for (int i = 0; i < s.length(); i++) {
            r = r * 10 + (s.charAt(i) - '0');
            if (!batDau && r < soChia) continue;
            batDau = true;
            long q = r / soChia;
            Set<Bay> bay = EnumSet.noneOf(Bay.class);
            if (q == 0) {
                bay.add(Bay.THUONG_CO_SO_0);
            } else {
                int u = uocDocLap(r, soChia, cach);
                bay.add(u == q ? Bay.THUONG_DUNG_NGAY : (u > q ? Bay.SUA_THUONG_BOT : Bay.SUA_THUONG_THEM));
                if (Math.abs(u - q) >= 2) bay.add(Bay.SUA_THUONG_NHIEU);
            }
            r -= q * soChia;
            if (r > 0 && i < s.length() - 1) bay.add(Bay.SO_DU_TAM);
            ds.add(bay);
        }
        if (r > 0) ds.add(EnumSet.of(Bay.CHIA_CO_DU));
        return ds;
    }

    private static List<Set<Bay>> bay(List<BuocTinh> buoc) {
        List<Set<Bay>> ds = new ArrayList<>();
        for (BuocTinh b : buoc) ds.add(b.cacBay());
        return ds;
    }

    private static boolean coBay(List<Set<Bay>> ds, Bay bay) {
        return ds.stream().anyMatch(s -> s.contains(bay));
    }

    // ---------- Các nhóm test ----------

    // 1. Các ví dụ trong tài liệu và các phản ví dụ đã bàn
    @Test
    public void kiemTraViDu() {
        System.out.println("[1] Ví dụ trong tài liệu và phản ví dụ");
        long[][] viDu = {{84, 4}, {96, 3}, {72, 4}, {816, 4}, {612, 3}, {672, 21}, {896, 32}, {1160, 29},
                {1786, 47}, {15876, 132}, {580, 29}, {950, 19}, {437, 23}, {1311, 23}};
        for (long[] x : viDu) {
            for (PhepChia.CachUocThuong cach : PhepChia.CachUocThuong.values()) {
                kiemTra(bay(PhepChia.giai(x[0], x[1], cach)).equals(bayMongDoi(x[0], x[1], cach)),
                        x[0] + " : " + x[1] + " (" + cach + ") lời giải không khớp");
            }
        }
        // Một vài điểm cụ thể đã nêu khi phân tích tài liệu
        kiemTra(!coBay(bay(PhepChia.giai(84, 4, A)), Bay.SO_DU_TAM), "84 : 4 không có số dư tạm");
        kiemTra(coBay(bay(PhepChia.giai(72, 4, A)), Bay.SO_DU_TAM), "72 : 4 có số dư tạm (7 : 4 dư 3)");
        kiemTra(coBay(bay(PhepChia.giai(816, 4, A)), Bay.THUONG_CO_SO_0), "816 : 4 = 204 có số 0 ở thương");
        kiemTra(coBay(bay(PhepChia.giai(1160, 29, A)), Bay.SUA_THUONG_BOT), "1160 : 29 cách A: thử 5, bớt còn 4");
        kiemTra(coBay(bay(PhepChia.giai(1160, 29, B)), Bay.SUA_THUONG_THEM), "1160 : 29 cách B: thử 3, thêm thành 4");
        kiemTra(!coBay(bay(PhepChia.giai(580, 29, A)), Bay.SUA_THUONG_BOT), "580 : 29 cách A: đúng ngay");
        kiemTra(coBay(bay(PhepChia.giai(580, 29, B)), Bay.SUA_THUONG_THEM), "580 : 29 cách B: phải thêm");
        kiemTra(coBay(bay(PhepChia.giai(950, 19, A)), Bay.SUA_THUONG_NHIEU), "950 : 19 cách A: bớt 4 đơn vị");
        kiemTra(!coBay(bay(PhepChia.giai(950, 19, B)), Bay.SUA_THUONG_NHIEU), "950 : 19 cách B: chỉ thêm 1");
        kiemTra(coBay(bay(PhepChia.giai(437, 23, A)), Bay.SUA_THUONG_BOT), "437 : 23 tận cùng 3 vẫn phải sửa thương");
        kiemTra(coBay(bay(PhepChia.giai(15876, 132, A)), Bay.CHIA_CO_DU), "15876 : 132 = 120 dư 36");
    }

    // 2. Cam kết level ở nhiều cấu hình, cả hai cách nhẩm
    @Test
    public void kiemTraCamKet() {
        System.out.println("[2] Cam kết level");
        int[][] cauHinh = {{1, 1}, {2, 1}, {3, 1}, {4, 1}, {2, 2}, {3, 2}, {4, 2}, {5, 2}, {3, 3}, {4, 3}, {5, 3},
                {6, 3}, {10, 4}, {18, 1}, {18, 9}};
        for (PhepChia.CachUocThuong cach : PhepChia.CachUocThuong.values()) {
          for (boolean coDu : new boolean[]{false, true}) {
            PhepChia pc = new PhepChia(new Random(2024), cach, coDu);
            for (int level = 1; level <= 4; level++) {
                int[] duoiSoChia = new int[10];
                int soCauHaiChuSo = 0;
                for (int[] ch : cauHinh) {
                    if ((level == 3 || level == 4) && ch[1] == 1) continue; // không làm được, test ở [3]
                    if (level == 2 && ch[0] == ch[1]) continue;
                    for (int n = 0; n < (coDu ? 800 : 2000); n++) {
                        Operation.CauHoi q;
                        try {
                            q = pc.generateQuestion(level, ch[0], ch[1]);
                        } catch (IllegalStateException e) {
                            kiemTra(false, cach + " L" + level + " " + ch[0] + "/" + ch[1] + ": " + e.getMessage());
                            break;
                        }
                        long a = q.soHang().get(0);
                        long b = q.soHang().get(1);
                        String ten = cach + (coDu ? " có dư" : "") + " L" + level + " " + q.deBai();

                        kiemTra(q.deBai().equals(a + " : " + b), ten + ": đề bài sai định dạng");
                        kiemTra(q.dapAn() * b + q.soDu() == a && q.soDu() < b, ten + ": thương hoặc số dư sai");
                        kiemTra(q.dapAn() >= 2, ten + ": thương phải ≥ 2");
                        kiemTra(Long.toString(a).length() == ch[0] && Long.toString(b).length() == ch[1], ten + ": sai số chữ số");
                        kiemTra(q.loiGiai().isEmpty(), ten + ": phép chia không có bước gảy hạt");
                        kiemTra(coDu == (q.soDu() > 0), ten + ": có dư đúng theo tùy chọn coDu");

                        List<Set<Bay>> mongDoi = bayMongDoi(a, b, cach);
                        kiemTra(bay(q.buocTinh()).equals(mongDoi), ten + ": các bước không khớp cài đặt độc lập");

                        boolean coSo0 = coBay(mongDoi, Bay.THUONG_CO_SO_0);
                        boolean coSua = coBay(mongDoi, Bay.SUA_THUONG_BOT) || coBay(mongDoi, Bay.SUA_THUONG_THEM);
                        boolean suaNhieu = coBay(mongDoi, Bay.SUA_THUONG_NHIEU);
                        kiemTra(coSo0 == Long.toString(q.dapAn()).contains("0"), ten + ": bẫy số 0 không khớp thương");
                        switch (level) {
                            case 1 -> kiemTra(!coSo0 && !coSua, ten + ": level 1 không được có 0 hay sửa thương");
                            case 2 -> kiemTra(coSo0 && !coSua, ten + ": level 2 phải có 0, không sửa thương");
                            case 3 -> kiemTra(coSua && !suaNhieu, ten + ": level 3 phải sửa đúng 1 đơn vị");
                            default -> kiemTra(suaNhieu, ten + ": level 4 phải sửa từ 2 đơn vị");
                        }
                        if (ch[1] == 2) {
                            duoiSoChia[(int) (b % 10)]++;
                            soCauHaiChuSo++;
                        }
                    }
                }
                if (soCauHaiChuSo > 0 && !coDu) {
                    StringBuilder sb = new StringBuilder();
                    for (int t = 0; t <= 9; t++) sb.append(String.format(" %d:%2.0f%%", t, 100.0 * duoiSoChia[t] / soCauHaiChuSo));
                    System.out.printf("    %-10s level %d, số chia 2 chữ số theo chữ số tận cùng:%s%n", cach, level, sb);
                }
            }
          }
        }
    }

    // 3. Đầu vào sai
    @Test
    public void kiemTraDauVaoSai() {
        System.out.println("[3] Đầu vào sai");
        PhepChia pc = new PhepChia();
        int[][] sai = {{0, 2, 1}, {5, 2, 1}, {1, 0, 1}, {1, 2, 0}, {1, 19, 1}, {1, 2, 3}, {3, 3, 1}, {4, 5, 1}, {2, 2, 2}, {2, 3, 3}};
        for (int[] x : sai) {
            try {
                pc.generateQuestion(x[0], x[1], x[2]);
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
        PhepChia p1 = new PhepChia(new Random(42), B);
        PhepChia p2 = new PhepChia(new Random(42), B);
        for (int i = 0; i < 300; i++) {
            int level = 1 + i % 4;
            kiemTra(p1.generateQuestion(level, 4, 2).deBai().equals(p2.generateQuestion(level, 4, 2).deBai()), "câu " + i);
        }
    }

    // 6. Xếp loại theo cả hai cách nhẩm: khớp với cài đặt độc lập (so từng bước của cách A và cách B),
    //    các ví dụ đã bàn, và generateTheoLoai luôn ra đúng loại
    @Test
    public void kiemTraXepLoaiCaHaiCach() {
        System.out.println("[6] Xếp loại theo cả hai cách nhẩm");
        kiemTra(PhepChia.thuocLoai(PhepChia.LoaiCau.SUA_NHIEU, 1653, 29), "1653 : 29: bước 2 cả hai cách đều sửa, cách A sửa 2");
        kiemTra(PhepChia.thuocLoai(PhepChia.LoaiCau.DUNG_NGAY_KHONG_0, 1312, 32), "1312 : 32: hai cách đều đúng ngay");
        for (PhepChia.LoaiCau loai : PhepChia.LoaiCau.values()) {
            kiemTra(!PhepChia.thuocLoai(loai, 580, 29), "580 : 29 có bước tùy cách (A đúng, B sai) và số 0: không thuộc loại " + loai);
        }
        kiemTra(PhepChia.thuocLoai(PhepChia.LoaiCau.MOT_SO_0, 2416, 8) && !PhepChia.thuocLoai(PhepChia.LoaiCau.MOT_SO_0, 2400, 8),
                "2416 : 8 = 302 có một số 0; 2400 : 8 = 300 có hai");

        Random r = new Random(5);
        int[][] cauHinh = {{3, 1}, {4, 1}, {3, 2}, {4, 2}, {5, 2}, {6, 3}};
        for (int[] ch : cauHinh) {
            for (int n = 0; n < 3000; n++) {
                long soChia = ch[1] == 1 ? 2 + r.nextInt(8) : (long) Math.pow(10, ch[1] - 1) + r.nextInt((int) (9 * Math.pow(10, ch[1] - 1)));
                long soBiChia = (long) Math.pow(10, ch[0] - 1) + (long) (r.nextDouble() * 9 * Math.pow(10, ch[0] - 1));
                if (soBiChia < soChia) continue;
                List<Set<Bay>> a = bayMongDoi(soBiChia, soChia, A), b = bayMongDoi(soBiChia, soChia, B);
                int so0 = 0, tuyCach = 0, sua = 0;
                boolean nhieu = false;
                for (int i = 0; i < a.size(); i++) {
                    if (a.get(i).contains(Bay.CHIA_CO_DU)) continue;
                    if (a.get(i).contains(Bay.THUONG_CO_SO_0)) { so0++; continue; }
                    boolean saiA = !a.get(i).contains(Bay.THUONG_DUNG_NGAY), saiB = !b.get(i).contains(Bay.THUONG_DUNG_NGAY);
                    if (saiA && saiB) {
                        sua++;
                        nhieu |= a.get(i).contains(Bay.SUA_THUONG_NHIEU) || b.get(i).contains(Bay.SUA_THUONG_NHIEU);
                    } else if (saiA || saiB) {
                        tuyCach++;
                    }
                }
                kiemTra(PhepChia.phanLoai(soBiChia, soChia).equals(new PhepChia.PhanLoai(so0, tuyCach, sua, nhieu)),
                        soBiChia + " : " + soChia + ": xếp loại không khớp cài đặt độc lập");
                kiemTra(PhepChia.giaiCaHaiCach(soBiChia, soChia).size() == a.size(), soBiChia + " : " + soChia + ": số bước lời giải");
            }
        }

        for (boolean coDu : new boolean[]{false, true}) {
            PhepChia pc = new PhepChia(new Random(8), A, coDu);
            for (PhepChia.LoaiCau loai : PhepChia.LoaiCau.values()) {
                boolean sua = loai == PhepChia.LoaiCau.MOT_BUOC_SUA_1 || loai == PhepChia.LoaiCau.SUA_1 || loai == PhepChia.LoaiCau.SUA_NHIEU;
                int[] ch = sua ? new int[]{5, 2} : new int[]{4, 1};
                for (int n = 0; n < 300; n++) {
                    Operation.CauHoi q = pc.generateTheoLoai(loai, ch[0], ch[1]);
                    long a = q.soHang().get(0), b = q.soHang().get(1);
                    String ten = loai + (coDu ? " có dư " : " ") + q.deBai();
                    kiemTra(PhepChia.thuocLoai(loai, a, b), ten + ": sai loại");
                    kiemTra(q.dapAn() * b + q.soDu() == a && (q.soDu() > 0) == coDu, ten + ": thương, số dư sai");
                    kiemTra(Long.toString(a).length() == ch[0] && Long.toString(b).length() == ch[1], ten + ": sai số chữ số");
                }
            }
        }
        // Bước tùy cách ghi cả hai cách nhẩm
        String moTa = PhepChia.giaiCaHaiCach(1653, 29).get(0).moTa();
        System.out.println("    1653 : 29, bước 1: " + moTa);
        kiemTra(moTa.contains("Nhìn chữ số đầu") && moTa.contains("Làm tròn"), "bước tùy cách phải ghi cả hai cách");
    }

    @Test
    public void inViDu() {
        System.out.println("[5] Ví dụ lời giải");
        long[][] viDu = {{72, 4}, {816, 4}, {1160, 29}, {950, 19}, {15876, 132}};
        for (long[] x : viDu) {
            for (PhepChia.CachUocThuong cach : PhepChia.CachUocThuong.values()) {
                if (x[1] < 10 && cach == B) continue; // số chia 1 chữ số: hai cách như nhau
                System.out.println("    " + x[0] + " : " + x[1] + " (" + cach + ")");
                for (BuocTinh b : PhepChia.giai(x[0], x[1], cach)) System.out.println("        " + b.moTa());
            }
        }
    }
}

package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho MatDo (mật độ kỹ năng mục tiêu) và uuTien (dựng câu quanh điểm em hay sai), JUnit 4.
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuMatDo"
 */
public class KiemThuMatDo extends KiemThuCoSo {

    private static final int[][] CAU_HINH_CONG = {{1, 1}, {2, 2}, {3, 2}, {2, 3}, {3, 3}, {5, 5}, {1, 4}, {4, 1}, {18, 18}};
    private static final int[][] CAU_HINH_TRU = {{1, 1}, {2, 1}, {2, 2}, {3, 2}, {3, 3}, {5, 5}, {4, 1}, {18, 18}};

    // 1. Cộng: mọi bước ≤ level, số cột dùng kỹ năng mục tiêu đúng theo MatDo, nhớ đúng chế độ
    @Test
    public void kiemTraCamKetCong() {
        System.out.println("[1] Cam kết MatDo – phép cộng");
        for (MatDo matDo : MatDo.values()) {
            for (CheDo cheDo : CheDo.values()) {
                PhepCong pc = new PhepCong(new Random(11), cheDo, matDo);
                for (int level = 1; level <= 4; level++) {
                    KyNang mucTieu = KyNang.tuLevel(level);
                    int cauCoCotOnTap = 0, tong = 0;
                    for (int[] ch : CAU_HINH_CONG) {
                        int soCotChung = Math.min(ch[0], ch[1]);
                        for (int n = 0; n < 3000; n++) {
                            Operation.CauHoi q = pc.generateQuestion(level, ch[0], ch[1]);
                            long a = q.soHang().get(0), b = q.soHang().get(1);
                            String ten = matDo + " " + cheDo + " L" + level + " " + q.deBai();
                            tong++;
                            kiemTra(q.dapAn() == a + b, ten + ": đáp án sai");
                            kiemTra(Long.toString(a).length() == ch[0] && Long.toString(b).length() == ch[1],
                                    ten + ": sai số chữ số");
                            int soCotMucTieu = 0;
                            boolean coCotOnTap = false;
                            for (BuocGay bg : q.loiGiai()) {
                                if (bg.laNhoMuon()) {
                                    kiemTra(cheDo == CheDo.TICH_LUY ? bg.kyNang().level() <= level
                                            : bg.kyNang() == KyNang.TRUC_TIEP, ten + ": bước nhớ sai chế độ " + bg);
                                } else if (bg.cot() >= soCotChung) {
                                    kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": cộng vào cột trống phải trực tiếp " + bg);
                                } else {
                                    kiemTra(bg.kyNang().level() <= level, ten + ": bước chính vượt level " + bg);
                                    if (bg.kyNang() == mucTieu) soCotMucTieu++;
                                    else coCotOnTap = true;
                                }
                            }
                            kiemTra(soCotMucTieu >= matDo.soCotMucTieu(soCotChung),
                                    ten + ": chỉ " + soCotMucTieu + " cột dùng kỹ năng mục tiêu");
                            if (coCotOnTap) cauCoCotOnTap++;
                        }
                    }
                    if (matDo == MatDo.GIOI_THIEU || level == 1) {
                        kiemTra(cauCoCotOnTap == 0, matDo + " L" + level + ": không được có cột ôn tập");
                    } else {
                        kiemTra(cauCoCotOnTap > tong / 10, matDo + " L" + level + ": phải có trộn kỹ năng cũ");
                    }
                }
            }
        }
    }

    // 2. Trừ: như cộng, thêm: kết quả không âm, cột đầu (cùng số chữ số, level 3, 4) không mượn
    @Test
    public void kiemTraCamKetTru() {
        System.out.println("[2] Cam kết MatDo – phép trừ");
        for (MatDo matDo : MatDo.values()) {
            for (CheDo cheDo : CheDo.values()) {
                PhepTru pt = new PhepTru(new Random(12), cheDo, matDo);
                for (int level = 1; level <= 4; level++) {
                    KyNang mucTieu = KyNang.tuLevel(level);
                    int cauCoCotOnTap = 0, tong = 0;
                    for (int[] ch : CAU_HINH_TRU) {
                        if (level >= 3 && ch[0] == 1 && ch[1] == 1) continue;
                        boolean cotDauKhongMuon = level >= 3 && ch[0] == ch[1];
                        int soCotChon = cotDauKhongMuon ? ch[1] - 1 : ch[1];
                        for (int n = 0; n < 3000; n++) {
                            Operation.CauHoi q = pt.generateQuestion(level, ch[0], ch[1]);
                            long a = q.soHang().get(0), b = -q.soHang().get(1);
                            String ten = matDo + " " + cheDo + " L" + level + " " + q.deBai();
                            tong++;
                            kiemTra(q.dapAn() == a - b && q.dapAn() >= 0, ten + ": đáp án sai hoặc âm");
                            kiemTra(Long.toString(a).length() == ch[0] && Long.toString(b).length() == ch[1],
                                    ten + ": sai số chữ số");
                            int soCotMucTieu = 0;
                            boolean coCotOnTap = false;
                            for (BuocGay bg : q.loiGiai()) {
                                if (bg.laNhoMuon()) {
                                    kiemTra(cheDo == CheDo.TICH_LUY ? bg.kyNang().level() <= level
                                            : bg.kyNang() == KyNang.TRUC_TIEP, ten + ": bước mượn sai chế độ " + bg);
                                } else if (bg.cot() >= soCotChon) {
                                    // Cột đầu không có chỗ mượn
                                    kiemTra(bg.kyNang().level() <= KyNang.BAN_NHO.level(), ten + ": cột đầu không được mượn " + bg);
                                    if (matDo == MatDo.GIOI_THIEU) {
                                        kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, ten + ": cột đầu phải trực tiếp " + bg);
                                    }
                                } else {
                                    kiemTra(bg.kyNang().level() <= level, ten + ": bước chính vượt level " + bg);
                                    if (bg.kyNang() == mucTieu) soCotMucTieu++;
                                    else coCotOnTap = true;
                                }
                            }
                            kiemTra(soCotMucTieu >= matDo.soCotMucTieu(soCotChon),
                                    ten + ": chỉ " + soCotMucTieu + " cột dùng kỹ năng mục tiêu");
                            if (coCotOnTap) cauCoCotOnTap++;
                        }
                    }
                    if (matDo == MatDo.GIOI_THIEU || level == 1) {
                        kiemTra(cauCoCotOnTap == 0, matDo + " L" + level + ": không được có cột ôn tập");
                    } else {
                        kiemTra(cauCoCotOnTap > tong / 10, matDo + " L" + level + ": phải có trộn kỹ năng cũ");
                    }
                }
            }
        }
    }

    // 3. CUNG_CO, HOA_TRON phải mở rộng kho đề so với GIOI_THIEU
    @Test
    public void kiemTraKhoDeLonHon() {
        System.out.println("[3] Số đề khác nhau trong 20.000 câu (cộng 2 + 2 chữ số / trừ 2 − 2 chữ số)");
        for (int level = 2; level <= 4; level++) {
            StringBuilder sb = new StringBuilder("    level " + level + ":");
            int[] dem = new int[MatDo.values().length];
            for (MatDo matDo : MatDo.values()) {
                Set<String> cong = new HashSet<>(), tru = new HashSet<>();
                PhepCong pc = new PhepCong(new Random(3), CheDo.THUAN, matDo);
                PhepTru pt = new PhepTru(new Random(3), CheDo.THUAN, matDo);
                for (int i = 0; i < 20000; i++) {
                    cong.add(pc.generateQuestion(level, 2, 2).deBai());
                    tru.add(pt.generateQuestion(level, 2, 2).deBai());
                }
                dem[matDo.ordinal()] = cong.size();
                sb.append(String.format("  %s %d / %d", matDo, cong.size(), tru.size()));
            }
            System.out.println(sb);
            kiemTra(dem[MatDo.HOA_TRON.ordinal()] > 2 * dem[MatDo.GIOI_THIEU.ordinal()],
                    "level " + level + ": HOA_TRON phải có nhiều đề hơn hẳn GIOI_THIEU");
        }
    }

    // 4. uuTien ở cộng, trừ: bạn hiếm được đưa vào câu, và câu vẫn đúng mọi cam kết
    @Test
    public void kiemTraUuTienCongTru() {
        System.out.println("[4] uuTien – cộng, trừ (bạn hiếm)");
        // Bạn lớn +1 chỉ gảy được khi cột đang 9; bạn lớn −1 chỉ khi cột đang 0
        HoSoHocSinh.Ban cong1 = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 1);
        HoSoHocSinh.Ban tru1 = new HoSoHocSinh.Ban(true, KyNang.BAN_LON, 1);
        HoSoHocSinh.Ban congTrucTiep4 = new HoSoHocSinh.Ban(false, KyNang.TRUC_TIEP, 4);
        for (MatDo matDo : MatDo.values()) {
            PhepCong pc = new PhepCong(new Random(5), CheDo.THUAN, matDo);
            PhepTru pt = new PhepTru(new Random(5), CheDo.THUAN, matDo);
            int coCong = 0, coCongKhong = 0, coTru = 0, coTruKhong = 0, coOnTap = 0;
            int n = 5000;
            for (int i = 0; i < n; i++) {
                Set<DiemLuyen> uuTien = Set.of(cong1, tru1, congTrucTiep4, Bay.SUA_THUONG_BOT);
                Operation.CauHoi q1 = pc.generateQuestion(3, 3, 3, uuTien);
                Operation.CauHoi q2 = pt.generateQuestion(3, 3, 3, uuTien);
                Operation.CauHoi q3 = pc.generateQuestion(3, 3, 3);
                Operation.CauHoi q4 = pt.generateQuestion(3, 3, 3);
                kiemTra(q1.dapAn() == q1.soHang().get(0) + q1.soHang().get(1), "uuTien cộng: đáp án sai");
                kiemTra(q2.dapAn() >= 0, "uuTien trừ: đáp án âm");
                for (Operation.CauHoi q : List.of(q1, q2)) {
                    for (BuocGay bg : q.loiGiai()) {
                        kiemTra(bg.kyNang().level() <= 3, "uuTien: bước vượt level " + bg);
                        if (bg.laNhoMuon()) kiemTra(bg.kyNang() == KyNang.TRUC_TIEP, "uuTien: bước nhớ/mượn không trực tiếp " + bg);
                    }
                }
                Set<DiemLuyen> d1 = HoSoHocSinh.cacDiem(q1);
                if (d1.contains(cong1)) coCong++;
                if (d1.contains(congTrucTiep4)) coOnTap++;
                if (HoSoHocSinh.cacDiem(q2).contains(tru1)) coTru++;
                if (HoSoHocSinh.cacDiem(q3).contains(cong1)) coCongKhong++;
                if (HoSoHocSinh.cacDiem(q4).contains(tru1)) coTruKhong++;
            }
            System.out.printf("    %-10s bạn lớn +1: %4.1f%% → %4.1f%%   bạn lớn −1: %4.1f%% → %4.1f%%   trực tiếp +4 (ôn): %4.1f%%%n",
                    matDo, 100.0 * coCongKhong / n, 100.0 * coCong / n, 100.0 * coTruKhong / n, 100.0 * coTru / n,
                    100.0 * coOnTap / n);
            kiemTra(coCong > n * 0.5, matDo + ": uuTien phải đưa bạn lớn +1 vào phần lớn câu cộng");
            kiemTra(coTru > n * 0.5, matDo + ": uuTien phải đưa bạn lớn −1 vào phần lớn câu trừ");
            if (matDo == MatDo.GIOI_THIEU) {
                kiemTra(coOnTap == 0, "GIOI_THIEU: không có cột ôn tập nên không đặt được trực tiếp +4");
            }
        }
    }

    // 5. uuTien ở chuỗi
    @Test
    public void kiemTraUuTienChuoi() {
        System.out.println("[5] uuTien – chuỗi 5 số, 2 chữ số, level 3");
        HoSoHocSinh.Ban cong1 = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 1);
        HoSoHocSinh.Ban truKetHop = new HoSoHocSinh.Ban(true, KyNang.KET_HOP, 6); // level 4: phải bị bỏ qua
        for (CheDo cheDo : CheDo.values()) {
            Chuoi c = new Chuoi(5, true, new Random(8), cheDo);
            int co = 0, coKhong = 0, n = 3000;
            for (int i = 0; i < n; i++) {
                Operation.CauHoi q = c.generateQuestion(3, 2, 2, Set.of(cong1, truKetHop));
                long tong = 0;
                for (long x : q.soHang()) tong += x;
                kiemTra(q.dapAn() == tong, "chuỗi uuTien: đáp án sai");
                for (BuocGay bg : q.loiGiai()) {
                    if (!bg.laNhoMuon()) kiemTra(bg.kyNang().level() <= 3, "chuỗi uuTien: bước vượt level " + bg);
                }
                if (HoSoHocSinh.cacDiem(q).contains(cong1)) co++;
                if (HoSoHocSinh.cacDiem(c.generateQuestion(3, 2, 2)).contains(cong1)) coKhong++;
            }
            System.out.printf("    %-8s câu có bạn lớn +1: %4.1f%% → %4.1f%%%n", cheDo, 100.0 * coKhong / n, 100.0 * co / n);
            kiemTra(co > n * 0.95, cheDo + ": chuỗi có uuTien phải gần như luôn chứa bạn lớn +1");
        }
        // Không tạo được câu có bạn ưu tiên thì vẫn trả về câu bình thường (chuỗi chỉ cộng, bạn trừ)
        Chuoi chiCong = new Chuoi(3, false, new Random(9), CheDo.THUAN);
        Operation.CauHoi q = chiCong.generateQuestion(3, 2, 2, Set.of(new HoSoHocSinh.Ban(true, KyNang.BAN_LON, 1)));
        kiemTra(q.soHang().stream().allMatch(x -> x >= 0), "chuỗi chỉ cộng không được có số trừ");
    }

    // 6. BoDe với hồ sơ: học sinh yếu bạn hiếm (bạn lớn +1) phải được luyện nhiều hơn hẳn
    @Test
    public void kiemTraBoDeBanHiem() {
        System.out.println("[6] BoDe – học sinh hay sai bạn lớn +1 (bạn hiếm), cộng 2 chữ số level 3 HOA_TRON");
        HoSoHocSinh.Ban banYeu = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 1);
        double coHoSo = tiLeCauChuaBan(banYeu, true);
        double khongHoSo = tiLeCauChuaBan(banYeu, false);
        System.out.printf("    Câu chứa bạn lớn +1: không dùng hồ sơ %.1f%%, có dùng hồ sơ %.1f%%%n",
                100 * khongHoSo, 100 * coHoSo);
        kiemTra(coHoSo > khongHoSo * 3, "dùng hồ sơ phải ra câu chứa bạn hiếm nhiều hơn hẳn");
    }

    private static double tiLeCauChuaBan(HoSoHocSinh.Ban banYeu, boolean dungHoSo) {
        Random hocSinh = new Random(99);
        HoSoHocSinh hoSo = new HoSoHocSinh();
        BoDe boDe = new BoDe.Builder()
                .them("Cộng", new PhepCong(new Random(10), CheDo.THUAN, MatDo.HOA_TRON), 3, 2, 2, 1)
                .random(new Random(10))
                .build();
        int soCau = 0, chuaBanYeu = 0;
        for (int buoi = 0; buoi < 40; buoi++) {
            for (BoDe.CauTrongDe c : boDe.tao(20, dungHoSo ? hoSo : null)) {
                boolean coBanYeu = HoSoHocSinh.cacDiem(c.cauHoi()).contains(banYeu);
                hoSo.ghiNhan(c.cauHoi(), hocSinh.nextDouble() >= (coBanYeu ? 0.6 : 0.05));
                if (buoi >= 10) {
                    soCau++;
                    if (coBanYeu) chuaBanYeu++;
                }
            }
        }
        return (double) chuaBanYeu / soCau;
    }

    // 7. Cùng seed → cùng câu, ở mọi MatDo và khi có uuTien
    @Test
    public void kiemTraSeed() {
        System.out.println("[7] Cùng seed thì cùng đề");
        Set<DiemLuyen> uuTien = Set.of(new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 1),
                new HoSoHocSinh.Ban(true, KyNang.BAN_NHO, 3), new HoSoHocSinh.Ban(false, KyNang.TRUC_TIEP, 2));
        for (MatDo matDo : MatDo.values()) {
            PhepCong c1 = new PhepCong(new Random(42), CheDo.TICH_LUY, matDo);
            PhepCong c2 = new PhepCong(new Random(42), CheDo.TICH_LUY, matDo);
            PhepTru t1 = new PhepTru(new Random(42), CheDo.TICH_LUY, matDo);
            PhepTru t2 = new PhepTru(new Random(42), CheDo.TICH_LUY, matDo);
            for (int i = 0; i < 200; i++) {
                int level = 1 + i % 4;
                kiemTra(c1.generateQuestion(level, 3, 3, uuTien).deBai().equals(c2.generateQuestion(level, 3, 3, uuTien).deBai()),
                        matDo + " cộng, câu " + i);
                kiemTra(t1.generateQuestion(level, 3, 3, uuTien).deBai().equals(t2.generateQuestion(level, 3, 3, uuTien).deBai()),
                        matDo + " trừ, câu " + i);
            }
        }
    }

    @Test
    public void inViDu() {
        System.out.println("[8] Ví dụ cộng 3 + 3 chữ số level 3, và trừ 3 − 3 chữ số level 4");
        for (MatDo matDo : MatDo.values()) {
            PhepCong pc = new PhepCong(new Random(1), CheDo.THUAN, matDo);
            PhepTru pt = new PhepTru(new Random(1), CheDo.THUAN, matDo);
            List<String> ds = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                ds.add(moTa(pc.generateQuestion(3, 3, 3)));
                ds.add(moTa(pt.generateQuestion(4, 3, 3)));
            }
            System.out.println("    " + matDo + ": " + String.join("   ", ds));
        }
    }

    /** Ví dụ "468 + 753 [BL BL BL]": kỹ năng các bước chính từ trái sang phải. */
    private static String moTa(Operation.CauHoi q) {
        StringBuilder sb = new StringBuilder(q.deBai()).append(" [");
        String[] viet = {"TT", "BN", "BL", "KH"};
        List<String> buoc = new ArrayList<>();
        for (BuocGay bg : q.loiGiai()) if (!bg.laNhoMuon()) buoc.add(viet[bg.kyNang().ordinal()]);
        return sb.append(String.join(" ", buoc)).append("]").toString();
    }
}

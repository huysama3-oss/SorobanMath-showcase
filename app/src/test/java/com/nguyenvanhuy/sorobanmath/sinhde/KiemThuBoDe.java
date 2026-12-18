package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho BoDe và HoSoHocSinh (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuBoDe"
 */
public class KiemThuBoDe extends KiemThuCoSo {

    // 1. Số câu mỗi phần đúng theo tỉ trọng
    @Test
    public void kiemTraPhanBo() {
        System.out.println("[1] Phân bổ số câu theo tỉ trọng");
        BoDe boDe = new BoDe.Builder()
                .onTap("Cộng", new PhepCong(new Random(1), CheDo.THUAN), 3, 2, 2)
                .random(new Random(1))
                .build();
        kiemTra(boDe.cacPhan().size() == 3, "onTap level 3 phải tạo 3 phần");
        kiemTra(boDe.cacPhan().get(0).level() == 3 && Math.abs(boDe.cacPhan().get(0).trongSo() - 0.6) < 1e-9,
                "level mới chiếm 60%");
        kiemTra(Math.abs(boDe.cacPhan().get(1).trongSo() - 0.2) < 1e-9
                && Math.abs(boDe.cacPhan().get(2).trongSo() - 0.2) < 1e-9, "mỗi level ôn chiếm 20%");

        // 20 câu → 12 / 4 / 4;  7 câu → 4,2 / 1,4 / 1,4 → 4 / 2 / 1 (hòa thì phần trước được ưu tiên)
        int[][] mongDoi = {{20, 12, 4, 4}, {7, 4, 2, 1}, {1, 1, 0, 0}, {10, 6, 2, 2}, {3, 2, 1, 0}};
        for (int[] md : mongDoi) {
            Map<Integer, Integer> dem = demTheoLevel(boDe.tao(md[0]));
            kiemTra(dem.getOrDefault(3, 0) == md[1] && dem.getOrDefault(1, 0) == md[2] && dem.getOrDefault(2, 0) == md[3],
                    md[0] + " câu: mong đợi level3/level1/level2 = " + md[1] + "/" + md[2] + "/" + md[3] + ", nhận " + dem);
        }

        BoDe baPhan = new BoDe.Builder()
                .them("A", new PhepCong(new Random(2), CheDo.THUAN), 1, 2, 2, 1)
                .them("B", new PhepTru(new Random(2), CheDo.THUAN), 2, 2, 2, 1)
                .them("C", new Chuoi(4, true, new Random(2), CheDo.THUAN), 3, 2, 2, 2)
                .build();
        for (int soCau = 1; soCau <= 40; soCau++) {
            List<BoDe.CauTrongDe> de = baPhan.tao(soCau);
            kiemTra(de.size() == soCau, soCau + " câu: sai tổng số câu");
            long c = de.stream().filter(x -> x.phan().ten().equals("C")).count();
            kiemTra(Math.abs(c - soCau / 2.0) <= 1, soCau + " câu: phần C phải chiếm khoảng một nửa, nhận " + c);
        }
    }

    // 2. Không có câu trùng liền kề; câu mới được dùng hết trước khi lặp
    @Test
    public void kiemTraKhongTrung() {
        System.out.println("[2] Không trùng câu");
        // Mỗi phần này chỉ có đúng 10 câu khác nhau
        Operation[] phepTinh = {
            new PhepCong(new Random(3), CheDo.THUAN), new PhepCong(new Random(4), CheDo.THUAN),
            new PhepTru(new Random(5), CheDo.THUAN)
        };
        int[] level = {2, 4, 2};
        for (int k = 0; k < phepTinh.length; k++) {
            for (boolean coHoSo : new boolean[]{false, true}) {
                BoDe boDe = new BoDe.Builder().them("P", phepTinh[k], level[k], 1, 1, 1).random(new Random(k)).build();
                for (int lan = 0; lan < 200; lan++) {
                    List<BoDe.CauTrongDe> de = boDe.tao(25, coHoSo ? new HoSoHocSinh() : null);
                    Set<String> muoiCauDau = new HashSet<>();
                    for (int i = 0; i < de.size(); i++) {
                        String deBai = de.get(i).cauHoi().deBai();
                        if (i > 0) kiemTra(!deBai.equals(de.get(i - 1).cauHoi().deBai()), "câu " + (i + 1) + " trùng câu liền trước: " + deBai);
                        if (i < 10) muoiCauDau.add(deBai);
                    }
                    kiemTra(muoiCauDau.size() == 10, "10 câu đầu phải khác nhau hết, nhận " + muoiCauDau.size());
                }
            }
        }
        // Phần có nhiều câu: cả bộ 30 câu không lặp
        BoDe lon = new BoDe.Builder()
                .onTap("Cộng", new PhepCong(new Random(6), CheDo.THUAN), 3, 2, 2)
                .them("Chuỗi", new Chuoi(5, true, new Random(6), CheDo.THUAN), 2, 2, 2, 1)
                .build();
        for (int lan = 0; lan < 200; lan++) {
            Set<String> daCo = new HashSet<>();
            for (BoDe.CauTrongDe c : lon.tao(30)) daCo.add(c.cauHoi().deBai());
            kiemTra(daCo.size() == 30, "bộ 30 câu nhiều lựa chọn không được lặp, chỉ có " + daCo.size() + " câu khác nhau");
        }
    }

    // 3. Thứ tự: xen kẽ hay đi lần lượt từng phần
    @Test
    public void kiemTraThuTu() {
        System.out.println("[3] Thứ tự các phần");
        BoDe lanLuot = new BoDe.Builder()
                .onTap("Cộng", new PhepCong(new Random(7), CheDo.THUAN), 3, 2, 2)
                .xenKe(false)
                .build();
        List<BoDe.CauTrongDe> de = lanLuot.tao(20);
        for (int i = 0; i < de.size(); i++) {
            kiemTra(de.get(i).thuTu() == i + 1, "thuTu phải chạy từ 1");
            if (i > 0) {
                int truoc = lanLuot.cacPhan().indexOf(de.get(i - 1).phan());
                int nay = lanLuot.cacPhan().indexOf(de.get(i).phan());
                kiemTra(nay >= truoc, "xenKe(false): các phần phải đi lần lượt");
            }
        }

        BoDe xenKe = new BoDe.Builder()
                .onTap("Cộng", new PhepCong(new Random(8), CheDo.THUAN), 3, 2, 2)
                .random(new Random(8))
                .build();
        int soBoXenKe = 0;
        for (int lan = 0; lan < 100; lan++) {
            List<BoDe.CauTrongDe> x = xenKe.tao(20);
            int doiPhan = 0;
            for (int i = 1; i < x.size(); i++) if (x.get(i).phan() != x.get(i - 1).phan()) doiPhan++;
            if (doiPhan > 2) soBoXenKe++; // đi lần lượt thì chỉ đổi phần đúng 2 lần
        }
        kiemTra(soBoXenKe >= 95, "xenKe(true): hầu hết các bộ phải xen kẽ, chỉ có " + soBoXenKe + "/100");
    }

    // 4. Cấu hình sai phải báo lỗi ngay khi dựng bộ đề
    @Test
    public void kiemTraCauHinhSai() {
        System.out.println("[4] Cấu hình sai");
        Runnable[] sai = {
            () -> new BoDe.Builder().them("Trừ", new PhepTru(), 3, 1, 1, 1),           // trừ 1 chữ số không mượn được
            () -> new BoDe.Builder().them("Cộng", new PhepCong(), 5, 2, 2, 1),          // level không tồn tại
            () -> new BoDe.Builder().them("Cộng", new PhepCong(), 1, 2, 2, 0),          // tỉ trọng 0
            () -> new BoDe.Builder().them("Cộng", new PhepCong(), 1, 2, 2, -1),         // tỉ trọng âm
            () -> new BoDe.Builder().them("Chuỗi", new Chuoi(10, false), 1, 1, 1, 1),   // chuỗi không khả thi
            () -> new BoDe.Builder().onTap("Trừ", new PhepTru(), 4, 1, 1),             // level 3, 4 trừ 1 chữ số
            () -> new BoDe.Builder().them("Cộng", new PhepCong(), 1, 2, 2, 1).build().tao(0)
        };
        for (int i = 0; i < sai.length; i++) {
            try {
                sai[i].run();
                kiemTra(false, "cấu hình sai số " + (i + 1) + " phải báo lỗi");
            } catch (IllegalArgumentException e) {
                kiemTra(true, "");
            }
        }
        try {
            new BoDe.Builder().build();
            kiemTra(false, "bộ đề rỗng phải báo lỗi");
        } catch (IllegalStateException e) {
            kiemTra(true, "");
        }
    }

    // 5. Hồ sơ học sinh
    @Test
    public void kiemTraHoSo() {
        System.out.println("[5] Hồ sơ học sinh");
        HoSoHocSinh hoSo = new HoSoHocSinh();
        HoSoHocSinh.Ban banLon9 = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 9);
        kiemTra(Math.abs(hoSo.tiLeSai(banLon9) - 0.25) < 1e-9, "bạn chưa gặp có tỉ lệ sai 25%");

        // 96 + 54: hai bước chính đều là bạn lớn (+5 ở hàng chục, +4 ở hàng đơn vị)
        Operation.CauHoi q = new Operation.CauHoi("96 + 54", 150, List.of(96L, 54L), new BanTinhAo(96).cong(54));
        Set<DiemLuyen> cacDiem = HoSoHocSinh.cacDiem(q);
        kiemTra(cacDiem.equals(Set.of(new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 5),
                new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 4))), "96 + 54 phải có bạn lớn +5 và +4 (không tính bước nhớ), nhận " + cacDiem);

        for (int i = 0; i < 5; i++) hoSo.ghiNhan(q, false);
        HoSoHocSinh.Ban banLon5 = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 5);
        double saiNhieu = hoSo.tiLeSai(banLon5);
        kiemTra(saiNhieu > 0.6, "sai 5 lần liền thì tỉ lệ sai phải cao, nhận " + saiNhieu);
        for (int i = 0; i < 20; i++) hoSo.ghiNhan(q, true);
        double saiIt = hoSo.tiLeSai(banLon5);
        kiemTra(saiIt < 0.15, "đúng 20 lần liền sau đó thì tỉ lệ sai phải giảm mạnh (kết quả cũ nhạt dần), nhận " + saiIt);

        HoSoHocSinh nap = new HoSoHocSinh(hoSo.xuat());
        kiemTra(nap.tiLeSai(banLon5) == hoSo.tiLeSai(banLon5) && nap.xuat().equals(hoSo.xuat()), "xuất rồi nạp lại phải giữ nguyên");

        // Câu không có lời giải có độ khó mặc định
        kiemTra(Math.abs(hoSo.doKho(new Operation.CauHoi("3 x 4", 12)) - 0.25) < 1e-9, "câu không có lời giải có độ khó 25%");
    }

    // 6. Mô phỏng một học sinh yếu đúng một bạn: bộ đề có hồ sơ phải ra câu chứa bạn đó nhiều hơn,
    //    và hồ sơ phải tìm ra đúng bạn đó
    @Test
    public void kiemTraChonCauTheoHoSo() {
        System.out.println("[6] Chọn câu theo điểm yếu (mô phỏng học sinh hay sai bạn lớn +9)");
        HoSoHocSinh.Ban banYeu = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 9);
        double coHoSo = tiLeCauChuaBan(banYeu, true);
        double khongHoSo = tiLeCauChuaBan(banYeu, false);
        System.out.printf("    Câu chứa bạn lớn +9: không dùng hồ sơ %.0f%%, có dùng hồ sơ %.0f%%%n", 100 * khongHoSo, 100 * coHoSo);
        kiemTra(coHoSo > khongHoSo * 1.8, "dùng hồ sơ phải ra câu chứa bạn yếu nhiều hơn hẳn");
    }

    private static double tiLeCauChuaBan(HoSoHocSinh.Ban banYeu, boolean dungHoSo) {
        Random hocSinh = new Random(99);
        HoSoHocSinh hoSo = new HoSoHocSinh();
        BoDe boDe = new BoDe.Builder()
                .them("Cộng", new PhepCong(new Random(10), CheDo.THUAN), 3, 2, 2, 1)
                .random(new Random(10))
                .build();
        int soCau = 0, chuaBanYeu = 0;
        for (int buoi = 0; buoi < 30; buoi++) {
            for (BoDe.CauTrongDe c : boDe.tao(20, dungHoSo ? hoSo : null)) {
                boolean coBanYeu = HoSoHocSinh.cacDiem(c.cauHoi()).contains(banYeu);
                boolean dung = hocSinh.nextDouble() >= (coBanYeu ? 0.6 : 0.05);
                hoSo.ghiNhan(c.cauHoi(), dung);
                if (buoi >= 5) {           // bỏ 5 buổi đầu (hồ sơ còn ít dữ liệu)
                    soCau++;
                    if (coBanYeu) chuaBanYeu++;
                }
            }
        }
        List<DiemLuyen> yeuNhat = hoSo.diemYeuNhat(3, 3);
        kiemTra(!yeuNhat.isEmpty() && yeuNhat.get(0).equals(banYeu),
                (dungHoSo ? "có" : "không") + " dùng hồ sơ: bạn yếu nhất phải là " + banYeu.ten() + ", nhận "
                        + yeuNhat.stream().map(DiemLuyen::ten).toList());
        return (double) chuaBanYeu / soCau;
    }

    // 6b. Hồ sơ theo dõi bẫy nhân/chia, và mã lưu trữ đọc lại được
    @Test
    public void kiemTraBayNhanChia() {
        System.out.println("[6b] Bẫy nhân/chia trong hồ sơ (mô phỏng học sinh hay sai khi phải bớt thương)");
        for (Bay b : Bay.values()) kiemTra(DiemLuyen.tuMa(b.ma()) == b, "mã " + b.ma() + " phải đọc lại được");
        for (KyNang k : KyNang.values()) {
            for (boolean laTru : new boolean[]{false, true}) {
                HoSoHocSinh.Ban ban = new HoSoHocSinh.Ban(laTru, k, 7);
                kiemTra(DiemLuyen.tuMa(ban.ma()).equals(ban), "mã " + ban.ma() + " phải đọc lại được");
            }
        }
        try {
            DiemLuyen.tuMa("XYZ");
            kiemTra(false, "mã sai phải báo lỗi");
        } catch (IllegalArgumentException e) {
            kiemTra(true, "");
        }

        double coHoSo = tiLeCauCoBay(Bay.SUA_THUONG_BOT, true);
        double khongHoSo = tiLeCauCoBay(Bay.SUA_THUONG_BOT, false);
        System.out.printf("    Câu phải bớt thương: không dùng hồ sơ %.0f%%, có dùng hồ sơ %.0f%%%n", 100 * khongHoSo, 100 * coHoSo);
        // Câu "bớt thương" vốn đã chiếm gần nửa (làm tròn: nửa bớt nửa thêm), nên đo chênh lệch tuyệt đối
        kiemTra(coHoSo > khongHoSo + 0.08, "dùng hồ sơ phải ra câu có bẫy yếu nhiều hơn hẳn");
    }

    private static double tiLeCauCoBay(Bay bayYeu, boolean dungHoSo) {
        Random hocSinh = new Random(77);
        HoSoHocSinh hoSo = new HoSoHocSinh();
        BoDe boDe = new BoDe.Builder()
                // Làm tròn khi nhẩm: câu phải sửa thương có khi bớt, có khi thêm, nên hồ sơ chọn được câu "bớt"
                .them("Chia sửa thương, có dư", new PhepChia(new Random(12), PhepChia.CachUocThuong.LAM_TRON, true), 3, 3, 2, 1)
                .random(new Random(12))
                .build();
        int soCau = 0, coBayYeu = 0;
        for (int buoi = 0; buoi < 30; buoi++) {
            for (BoDe.CauTrongDe c : boDe.tao(20, dungHoSo ? hoSo : null)) {
                boolean coBay = HoSoHocSinh.cacDiem(c.cauHoi()).contains(bayYeu);
                hoSo.ghiNhan(c.cauHoi(), hocSinh.nextDouble() >= (coBay ? 0.6 : 0.05));
                if (buoi >= 5) {
                    soCau++;
                    if (coBay) coBayYeu++;
                }
            }
        }
        // "Sửa thương từ 2 đơn vị" luôn đi kèm "bớt" (bước bớt 4 đơn vị cũng là bước bớt), nên học sinh
        // yếu khâu bớt thương sẽ bị báo cả hai; một trong hai đứng đầu, và "bớt" phải nằm trong top 2.
        List<DiemLuyen> yeuNhat = hoSo.diemYeuNhat(3, 3);
        String ten = (dungHoSo ? "có" : "không") + " dùng hồ sơ: " + yeuNhat.stream().map(DiemLuyen::ten).toList();
        kiemTra(yeuNhat.size() >= 2, ten + ": phải có ít nhất 2 điểm yếu");
        kiemTra(yeuNhat.get(0) == bayYeu || yeuNhat.get(0) == Bay.SUA_THUONG_NHIEU, ten + ": đứng đầu phải là bẫy sửa thương");
        kiemTra(yeuNhat.subList(0, 2).contains(bayYeu), ten + ": " + bayYeu.ten() + " phải nằm trong top 2");
        return (double) coBayYeu / soCau;
    }

    // 7. Cùng seed → cùng bộ đề
    @Test
    public void kiemTraSeed() {
        System.out.println("[7] Cùng seed thì cùng bộ đề");
        List<String> a = deBai(taoBoDeMau(42).tao(20));
        List<String> b = deBai(taoBoDeMau(42).tao(20));
        kiemTra(a.equals(b), "cùng seed phải ra cùng bộ đề");
    }

    private static BoDe taoBoDeMau(long seed) {
        return new BoDe.Builder()
                .onTap("Cộng 2 chữ số", new PhepCong(new Random(seed), CheDo.THUAN), 3, 2, 2)
                .onTap("Trừ 2 chữ số", new PhepTru(new Random(seed), CheDo.THUAN), 2, 2, 2)
                .them("Chuỗi 4 số", new Chuoi(4, true, new Random(seed), CheDo.THUAN), 2, 2, 2, 0.5)
                .them("Nhân 2×1 có 06", new PhepNhan(new Random(seed)), 2, 2, 1, 0.5)
                .them("Chia 2 chữ số, sửa thương", new PhepChia(new Random(seed), PhepChia.CachUocThuong.LAM_TRON), 3, 3, 2, 0.5)
                .random(new Random(seed))
                .build();
    }

    @Test
    public void inViDu() {
        System.out.println("[8] Ví dụ một bộ đề 12 câu");
        for (BoDe.CauTrongDe c : taoBoDeMau(5).tao(12)) {
            System.out.printf("    %2d. [%s] %s%n", c.thuTu(), c.phan().ten(), c.cauHoi().deBai());
        }
    }

    private static Map<Integer, Integer> demTheoLevel(List<BoDe.CauTrongDe> de) {
        Map<Integer, Integer> dem = new HashMap<>();
        for (BoDe.CauTrongDe c : de) dem.merge(c.phan().level(), 1, Integer::sum);
        return dem;
    }

    private static List<String> deBai(List<BoDe.CauTrongDe> de) {
        List<String> ds = new ArrayList<>();
        for (BoDe.CauTrongDe c : de) ds.add(c.cauHoi().deBai());
        return ds;
    }
}

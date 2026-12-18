package com.nguyenvanhuy.sorobanmath.sinhde;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Bộ test cho Chuoi (JUnit 4).
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.KiemThuChuoi"
 */
public class KiemThuChuoi extends KiemThuCoSo {

    // {soSoHang, coPhepTru (1 = có), digit1, digit2}
    private static final int[][] CAU_HINH = {
        {2, 1, 1, 1}, {3, 1, 1, 1}, {5, 1, 1, 1}, {5, 1, 2, 2}, {5, 1, 3, 2}, {5, 1, 2, 3},
        {10, 1, 2, 2}, {20, 1, 3, 3}, {100, 1, 1, 1}, {5, 1, 15, 15},
        {3, 0, 1, 1}, {5, 0, 2, 2}, {10, 0, 3, 2}
    };

    // 1. Cam kết ở mọi cấu hình, mọi level, cả hai chế độ
    @Test
    public void kiemTraCamKet() {
        System.out.println("[1] Cam kết của chuỗi");
        for (CheDo cheDo : CheDo.values()) {
            for (int level = 1; level <= 4; level++) {
                KyNang mucTieu = KyNang.tuLevel(level);
                long soBuocChinh = 0, soBuocMucTieu = 0, soSoSau = 0, soSoTru = 0;
                int[] banMucTieu = new int[10];

                for (int[] ch : CAU_HINH) {
                    int n = ch[0];
                    boolean coTru = ch[1] == 1;
                    if (!coTru && level <= 2 && n > 5) continue; // chỉ cộng ở level 1, 2 thì chuỗi dài không khả thi
                    Chuoi chuoi = new Chuoi(n, coTru, new Random(2024L * level + n), cheDo);

                    for (int k = 0; k < 1000; k++) {
                        Operation.CauHoi q;
                        try {
                            q = chuoi.generateQuestion(level, ch[2], ch[3]);
                        } catch (IllegalStateException e) {
                            kiemTra(false, cheDo + " L" + level + " cấu hình " + java.util.Arrays.toString(ch)
                                    + ": " + e.getMessage());
                            break;
                        }
                        String ten = cheDo + " L" + level + " " + q.deBai();
                        List<Long> soHang = q.soHang();

                        // Hình dạng đề
                        kiemTra(soHang.size() == n, ten + ": sai số số hạng");
                        kiemTra(soHang.get(0) > 0 && soChuSo(soHang.get(0)) == ch[2], ten + ": số đầu sai");
                        StringBuilder deBai = new StringBuilder().append(soHang.get(0));
                        long tong = soHang.get(0);
                        for (int i = 1; i < n; i++) {
                            long x = soHang.get(i);
                            kiemTra(soChuSo(Math.abs(x)) == ch[3], ten + ": số thứ " + (i + 1) + " sai số chữ số");
                            kiemTra(coTru || x > 0, ten + ": có phép trừ dù đã tắt");
                            deBai.append(x >= 0 ? " + " : " - ").append(Math.abs(x));
                            tong += x;
                            soSoSau++;
                            if (x < 0) soSoTru++;
                        }
                        kiemTra(q.deBai().equals(deBai.toString()), ten + ": đề bài sai định dạng");
                        kiemTra(q.dapAn() == tong && q.dapAn() >= 0, ten + ": đáp án sai hoặc âm");

                        // Gảy lại độc lập trên bàn tính mới: không bao giờ âm, lời giải phải khớp
                        List<BuocGay> gayLai = new ArrayList<>();
                        try {
                            BanTinhAo bt = new BanTinhAo(soHang.get(0));
                            for (int i = 1; i < n; i++) {
                                long x = soHang.get(i);
                                gayLai.addAll(x >= 0 ? bt.cong(x) : bt.tru(-x));
                            }
                            kiemTra(bt.giaTri() == q.dapAn(), ten + ": gảy lại ra kết quả khác");
                        } catch (ArithmeticException e) {
                            kiemTra(false, ten + ": tổng tạm thời bị âm");
                        }
                        kiemTra(gayLai.equals(q.loiGiai()), ten + ": lời giải không khớp khi gảy lại");

                        // Từng bước
                        boolean coBuocMucTieu = false;
                        for (BuocGay b : q.loiGiai()) {
                            kiemTra(b.viTriSoHang() >= 1 && b.viTriSoHang() < n, ten + ": viTriSoHang sai " + b);
                            kiemTra(b.laTru() == (soHang.get(b.viTriSoHang()) < 0), ten + ": dấu của bước sai " + b);
                            if (b.laNhoMuon()) {
                                if (cheDo == CheDo.THUAN) {
                                    kiemTra(b.kyNang() == KyNang.TRUC_TIEP, ten + ": bước nhớ/mượn không trực tiếp " + b);
                                } else {
                                    kiemTra(b.kyNang().level() <= level, ten + ": bước nhớ/mượn vượt level " + b);
                                }
                            } else {
                                kiemTra(b.kyNang().level() <= level, ten + ": bước chính vượt level " + b);
                                soBuocChinh++;
                                if (b.kyNang() == mucTieu) {
                                    coBuocMucTieu = true;
                                    soBuocMucTieu++;
                                    banMucTieu[b.chuSo()]++;
                                }
                            }
                        }
                        kiemTra(coBuocMucTieu, ten + ": không có bước nào dùng kỹ năng mục tiêu");
                    }
                }

                StringBuilder ban = new StringBuilder();
                for (int d = 1; d <= 9; d++) {
                    if (banMucTieu[d] > 0) ban.append(String.format(" %d:%.0f%%", d, 100.0 * banMucTieu[d] / soBuocMucTieu));
                }
                System.out.printf("    %-8s level %d: %4.1f%% bước chính dùng kỹ năng mục tiêu, %4.1f%% số là phép trừ | bạn:%s%n",
                        cheDo, level, 100.0 * soBuocMucTieu / soBuocChinh, 100.0 * soSoTru / soSoSau, ban);
            }
        }
    }

    // 2. Cấu hình không thể tạo được phải báo lỗi rõ ràng, không treo máy
    @Test
    public void kiemTraKhongKhaThi() {
        System.out.println("[2] Cấu hình không khả thi");
        for (int level = 1; level <= 2; level++) {
            try {
                new Chuoi(10, false, new Random(1), CheDo.THUAN).generateQuestion(level, 1, 1);
                kiemTra(false, "level " + level + ": 10 số một chữ số chỉ cộng không nhớ phải báo lỗi");
            } catch (IllegalStateException e) {
                kiemTra(e.getMessage().contains("bật phép trừ"), "thông báo lỗi phải gợi ý cách sửa");
            }
        }
    }

    // 3. Đầu vào sai
    @Test
    public void kiemTraDauVaoSai() {
        System.out.println("[3] Đầu vào sai");
        int[] soSoHangSai = {1, 0, 101};
        for (int n : soSoHangSai) {
            try {
                new Chuoi(n, true);
                kiemTra(false, "soSoHang=" + n + " phải báo lỗi");
            } catch (IllegalArgumentException e) {
                kiemTra(true, "");
            }
        }
        Chuoi chuoi = new Chuoi(5, true);
        int[][] sai = {{0, 2, 2}, {5, 2, 2}, {1, 0, 2}, {1, 2, 0}, {1, 16, 2}, {1, 2, 16}};
        for (int[] x : sai) {
            try {
                chuoi.generateQuestion(x[0], x[1], x[2]);
                kiemTra(false, "level=" + x[0] + ", digit1=" + x[1] + ", digit2=" + x[2] + " phải báo lỗi");
            } catch (IllegalArgumentException e) {
                kiemTra(true, "");
            }
        }
    }

    // 4. Cùng seed → cùng dãy câu hỏi
    @Test
    public void kiemTraSeed() {
        System.out.println("[4] Cùng seed thì cùng đề");
        Chuoi c1 = new Chuoi(5, true, new Random(42), CheDo.THUAN);
        Chuoi c2 = new Chuoi(5, true, new Random(42), CheDo.THUAN);
        for (int i = 0; i < 200; i++) {
            int level = 1 + i % 4;
            kiemTra(c1.generateQuestion(level, 2, 2).deBai().equals(c2.generateQuestion(level, 2, 2).deBai()),
                    "seed 42, câu " + i);
        }
    }

    @Test
    public void inViDu() {
        System.out.println("[5] Ví dụ lời giải (5 số, 2 chữ số, có trừ, chế độ THUAN)");
        Chuoi chuoi = new Chuoi(5, true, new Random(11), CheDo.THUAN);
        for (int level = 1; level <= 4; level++) {
            Operation.CauHoi q = chuoi.generateQuestion(level, 2, 2);
            System.out.println("    Level " + level + ": " + q.deBai() + " = " + q.dapAn());
            for (int i = 1; i < q.soHang().size(); i++) {
                long x = q.soHang().get(i);
                System.out.println("      " + (x < 0 ? "− " : "+ ") + Math.abs(x));
                for (BuocGay b : q.loiGiai()) {
                    if (b.viTriSoHang() == i) System.out.println("          " + b.moTa());
                }
            }
        }
    }

    private static int soChuSo(long x) {
        return Long.toString(x).length();
    }
}

package com.nguyenvanhuy.sorobanmath.question;

import com.nguyenvanhuy.sorobanmath.scores.LocalScores;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;
import com.nguyenvanhuy.sorobanmath.sinhde.KiemThuCoSo;
import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;
import com.nguyenvanhuy.sorobanmath.sinhde.Operation;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepChia;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepNhan;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho QuestionMaker (cầu nối giữa app và bộ sinh đề sinhde), JUnit 4.
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.question.*"
 */
public class QuestionMakerTest extends KiemThuCoSo {


    // 1. Nhân level 1–4 theo giai đoạn (LevelStages.multiplication): đúng số chữ số, đúng loại câu, đáp án;
    //    số nhân ra đều nhau, đủ nhiều đáp án khác nhau (phép chia: 6b, 6c)
    @Test
    public void nhanTheoGiaiDoan() {
        QuestionMaker maker = new QuestionMaker(new Random(1));
        for (int level = 1; level <= 4; level++) {
            for (int dung = 0; dung <= 15; dung++) {
                LevelStages.MultiplicationStage gd = LevelStages.multiplication(level, dung);
                for (int n = 0; n < 100; n++) {
                    Question q = maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_MUL, level), 0, dung);
                    String ten = "nhân L" + level + " đúng " + dung + " " + q.inlineText();
                    List<Long> so = q.cauHoi().soHang();
                    kiemTra(q.operator() == QuestionMaker.OP_MUL && q.level() == level, ten + ": sai phép hoặc level");
                    kiemTraDapAn(q, ten);
                    kiemTra(soChuSo(so.get(0)) == gd.digits1() && soChuSo(so.get(1)) == gd.digits2(),
                            ten + ": phải là " + gd.digits1() + "×" + gd.digits2());
                    kiemTra(PhepNhan.thuocLoai(gd.type(), so.get(0), so.get(1)), ten + ": phải là loại " + gd.type());
                    kiemTra(so.get(0) != 1 && so.get(1) != 1, ten + ": thừa số không bằng 1");
                }
            }
            for (int dung : level == 1 ? new int[]{0, 8} : new int[]{0, 3, 8}) {
                LevelStages.MultiplicationStage gd = LevelStages.multiplication(level, dung);
                java.util.Map<Long, Integer> soNhan = new java.util.HashMap<>();
                Set<Long> dapAn = new HashSet<>();
                int n = 3000;
                for (int i = 0; i < n; i++) {
                    Question q = maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_MUL, level), 0, dung);
                    soNhan.merge(q.cauHoi().soHang().get(1), 1, Integer::sum);
                    dapAn.add(q.answer());
                }
                double trungBinh = (double) n / soNhan.size();
                int nhieuNhat = java.util.Collections.max(soNhan.values());
                System.out.printf("    nhân L%d %-50s số nhân %2d (nhiều nhất %.1f× trung bình), đáp án khác nhau %4d/%d%n",
                        level, gd, soNhan.size(), nhieuNhat / trungBinh, dapAn.size(), n);
                int canCo = gd.digits2() == 1 ? 8 : 60;
                kiemTra(soNhan.size() >= canCo, "nhân L" + level + " " + gd + ": phải có ít nhất " + canCo + " số nhân");
                kiemTra(nhieuNhat <= 3 * trungBinh, "nhân L" + level + " " + gd + ": số nhân ra không đều");
                kiemTra(dapAn.size() >= 200, "nhân L" + level + " " + gd + ": quá ít đáp án khác nhau");
            }
        }
    }

    // 1b. Cộng, trừ, chuỗi level 1–4 theo giai đoạn (LevelStages): số chữ số và kỹ năng từng cột đúng mô tả,
    //     với mọi số câu đúng 0–15, có và không có điểm yếu
    @Test
    public void giaiDoanCongTruChuoi() {
        // Kỹ năng từng cột (đã sắp xếp) của mỗi giai đoạn; level 2 giai đoạn 1, 2 có hai khả năng
        int[][][][] mongDoi = {
                {{{1, 1}}, {{1, 1, 2}}},
                {{{1, 2, 2}, {1, 1, 2}}, {{2, 2, 2}, {1, 2, 2}}, {{2, 2, 2, 3}}},
                {{{2, 2, 3, 3}}, {{2, 3, 3, 3}}, {{2, 3, 3, 3, 4}}},
                {{{3, 3, 3, 4}}, {{3, 3, 4, 4}}, {{3, 3, 4, 4, 4}}},
        };
        Set<DiemLuyen> moiBan = new HashSet<>();
        for (KyNang k : KyNang.values()) {
            for (int d = 1; d <= 9; d++) {
                moiBan.add(new HoSoHocSinh.Ban(false, k, d));
                moiBan.add(new HoSoHocSinh.Ban(true, k, d));
            }
        }
        QuestionMaker maker = new QuestionMaker(new Random(10));
        for (int op : new int[]{QuestionMaker.OP_ADD, QuestionMaker.OP_SUB, QuestionMaker.OP_CHAIN}) {
            for (int level = 1; level <= 4; level++) {
                for (int dung = 0; dung <= 15; dung++) {
                    int[][] luaChon = mongDoi[level - 1][LevelStages.stage(level, dung)];
                    if (op == QuestionMaker.OP_CHAIN) luaChon = botCotChuoi(luaChon);
                    int soCot = luaChon[0].length;
                    for (int n = 0; n < 150; n++) {
                        Set<DiemLuyen> yeu = n % 2 == 0 ? Set.of() : moiBan;
                        Question q = maker.next(QuestionSetup.ofLevel(op, level), 0, dung, yeu);
                        String ten = "phép " + op + " L" + level + " đúng " + dung + " " + q.inlineText();
                        kiemTra(q.level() == level, ten + ": level của câu phải là level đang chọn");
                        kiemTraDapAn(q, ten);
                        for (long x : q.cauHoi().soHang()) kiemTra(soChuSo(x) == soCot, ten + ": mọi số phải có " + soCot + " chữ số");
                        if (op == QuestionMaker.OP_CHAIN) kiemTra(q.cauHoi().soHang().size() == QuestionMaker.CHAIN_LENGTH, ten + ": 5 số");
                        int[] cot = kyNangTungCot(q, soCot);
                        if (op == QuestionMaker.OP_SUB) {
                            // Cột đầu không mượn được: trực tiếp hoặc bạn nhỏ; các cột còn lại vẫn có kỹ năng cao nhất của giai đoạn
                            kiemTra(cot[soCot - 1] <= 2, ten + ": cột đầu phép trừ phải là trực tiếp/bạn nhỏ");
                            int caoNhat = luaChon[0][soCot - 1];
                            kiemTra(Arrays.stream(cot).max().getAsInt() == caoNhat, ten + ": phải có cột " + caoNhat);
                        } else {
                            int[] sapXep = cot.clone();
                            Arrays.sort(sapXep);
                            boolean khop = false;
                            for (int[] lc : luaChon) khop |= Arrays.equals(lc, sapXep);
                            kiemTra(khop, ten + ": kỹ năng từng cột " + Arrays.toString(sapXep));
                        }
                    }
                }
            }
        }
    }

    // 1c. Tùy chỉnh "Tất cả kỹ năng" cộng, trừ, chuỗi: khó dần, đầu ván kỹ năng thấp hơn hẳn cuối ván
    @Test
    public void tuyChinhKhoDan() {
        QuestionMaker maker = new QuestionMaker(new Random(12));
        for (int op : new int[]{QuestionMaker.OP_ADD, QuestionMaker.OP_SUB, QuestionMaker.OP_CHAIN}) {
            QuestionSetup s = new QuestionSetup(op, QuestionMaker.LEVEL_CUSTOM, 4, 3, QuestionMaker.SKILL_ALL, QuestionMaker.ALL_MIXED_OPS);
            double dau = 0, cuoi = 0;
            int n = 1500;
            for (int i = 0; i < n; i++) {
                dau += kyNangCaoNhat(maker.next(s, 0, 0));
                cuoi += kyNangCaoNhat(maker.next(s, 1, 0));
            }
            dau /= n;
            cuoi /= n;
            kiemTra(dau < 2 && cuoi > 3, "phép " + op + ": kỹ năng trung bình đầu ván " + dau + ", cuối ván " + cuoi);
        }
    }

    // 3. Tùy chỉnh: mọi số chữ số ô chọn cho phép × mọi kỹ năng đều sinh được câu, đúng số chữ số và kỹ năng
    @Test
    public void tuyChinhMoiCauHinh() {
        QuestionMaker maker = new QuestionMaker(new Random(3));
        for (int op = 0; op <= QuestionMaker.OP_CHAIN; op++) {
            for (int d1 = 1; d1 <= QuestionMaker.MAX_DIVIDEND_DIGITS; d1++) {
                for (int d2 = 1; d2 <= 6; d2++) {
                    for (int skill = 0; skill <= Math.max(QuestionMaker.skillCount(op), 0) + 1; skill++) {
                        QuestionSetup s = new QuestionSetup(op, QuestionMaker.LEVEL_CUSTOM, d1, d2, skill, QuestionMaker.ALL_MIXED_OPS);
                        boolean kyNangHopLe = op != QuestionMaker.OP_ALL && QuestionMaker.skillValid(op, skill, d1, d2);
                        for (int n = 0; n < 15; n++) {
                            Question q;
                            try {
                                q = maker.next(s, 1, 0);
                            } catch (RuntimeException e) {
                                kiemTra(false, s + ": " + e);
                                continue;
                            }
                            String ten = s + " " + q.inlineText();
                            kiemTraDapAn(q, ten);
                            int[] d = QuestionMaker.digitsFor(q.operator(), d1, d2);
                            List<Long> so = q.cauHoi().soHang();
                            kiemTra(soChuSo(so.get(0)) == d[0], ten + ": số đầu phải có " + d[0] + " chữ số");
                            kiemTra(soChuSo(so.get(1)) == d[1], ten + ": số thứ hai phải có " + d[1] + " chữ số");
                            if (kyNangHopLe && (op == QuestionMaker.OP_ADD || op == QuestionMaker.OP_SUB || op == QuestionMaker.OP_CHAIN)) {
                                kiemTra(kyNangCaoNhat(q) == skill, ten + ": phải đúng kỹ năng đã chọn");
                            }
                        }
                    }
                }
            }
        }
    }

    // 3b. Tùy chỉnh Tính chuỗi: mọi số lượng số 3–10 × số chữ số × kỹ năng đều sinh được câu đúng độ dài;
    //     kỷ lục 5 số giữ mã bảng cũ, độ dài khác là bảng riêng
    @Test
    public void tuyChinhDoDaiChuoi() {
        QuestionMaker maker = new QuestionMaker(new Random(4));
        for (int len = QuestionMaker.MIN_CHAIN_LENGTH; len <= QuestionMaker.MAX_CHAIN_LENGTH; len++) {
            for (int d1 = 1; d1 <= 6; d1++) {
                for (int skill = 0; skill <= QuestionMaker.skillCount(QuestionMaker.OP_CHAIN); skill++) {
                    QuestionSetup s = new QuestionSetup(QuestionMaker.OP_CHAIN, QuestionMaker.LEVEL_CUSTOM, d1, d1, skill,
                            QuestionMaker.ALL_MIXED_OPS, len);
                    boolean kyNangHopLe = QuestionMaker.skillValid(QuestionMaker.OP_CHAIN, skill, d1, d1);
                    for (int n = 0; n < 15; n++) {
                        Question q;
                        try {
                            q = maker.next(s, 1, 0);
                        } catch (RuntimeException e) {
                            kiemTra(false, s + ": " + e);
                            continue;
                        }
                        String ten = s + " " + q.inlineText();
                        kiemTraDapAn(q, ten);
                        List<Long> so = q.cauHoi().soHang();
                        kiemTra(so.size() == len, ten + ": chuỗi phải có " + len + " số");
                        for (long x : so) kiemTra(soChuSo(x) == d1, ten + ": mọi số phải có " + d1 + " chữ số");
                        if (kyNangHopLe) kiemTra(kyNangCaoNhat(q) == skill, ten + ": phải đúng kỹ năng đã chọn");
                    }
                }
            }
        }
        // Level 1–4 luôn 5 số dù đã chọn độ dài khác cho Tùy chỉnh
        Question q = maker.next(new QuestionSetup(QuestionMaker.OP_CHAIN, 2, 1, 1, 0, QuestionMaker.ALL_MIXED_OPS, 10), 1, 0);
        kiemTra(q.cauHoi().soHang().size() == QuestionMaker.CHAIN_LENGTH, "level 1–4: chuỗi phải có 5 số");

        QuestionSetup nam = new QuestionSetup(QuestionMaker.OP_CHAIN, QuestionMaker.LEVEL_CUSTOM, 2, 2, 0, QuestionMaker.ALL_MIXED_OPS);
        QuestionSetup muoi = new QuestionSetup(QuestionMaker.OP_CHAIN, QuestionMaker.LEVEL_CUSTOM, 2, 2, 0, QuestionMaker.ALL_MIXED_OPS, 10);
        kiemTra(LocalScores.boardKey(1, null, nam, null, null).equals("v2_m1_op5_lv5_d2x2_s0"),
                "bảng 5 số giữ tên cũ: " + LocalScores.boardKey(1, null, nam, null, null));
        kiemTra(LocalScores.boardKey(1, null, muoi, null, null).equals("v2_m1_op5_lv5_d2x2_s0_n10"),
                "bảng 10 số: " + LocalScores.boardKey(1, null, muoi, null, null));
    }

    // 4. Danh sách kỹ năng của ô chọn: luôn có ít nhất một, và loại đúng cấu hình không làm được
    @Test
    public void danhSachKyNang() {
        kiemTra(QuestionMaker.validSkills(QuestionMaker.OP_SUB, 1, 1).equals(List.of(1, 2)),
                "trừ 1 − 1 chữ số không có bạn lớn, kết hợp (không có cột để mượn)");
        kiemTra(QuestionMaker.validSkills(QuestionMaker.OP_MUL, 1, 1).equals(List.of(1)),
                "nhân 1 × 1 chữ số chỉ có level 1 (không có tích riêng 06, không có số 0)");
        kiemTra(QuestionMaker.validSkills(QuestionMaker.OP_DIV, 3, 1).equals(List.of(1, 2)),
                "chia cho số 1 chữ số không phải sửa thương");
        kiemTra(QuestionMaker.validSkills(QuestionMaker.OP_DIV, 4, 2).equals(List.of(1, 2, 3, 4)),
                "chia 4 : 2 chữ số có đủ 4 kỹ năng, không có chia có dư");
        kiemTra(QuestionMaker.skillCount(QuestionMaker.OP_ALL) == 0, "Tổng hợp không chọn kỹ năng");
    }

    // 5. Tổng hợp chỉ ra các phép đã bật, ở mọi tổ hợp; không bật phép nào thì dùng đủ 4
    @Test
    public void tongHopTheoPhepDaChon() {
        QuestionMaker maker = new QuestionMaker(new Random(5));
        for (int mask = 0; mask <= QuestionMaker.ALL_MIXED_OPS; mask += 2) {
            Set<Integer> gap = new HashSet<>();
            for (int i = 0; i < 400; i++) {
                QuestionSetup s = new QuestionSetup(QuestionMaker.OP_ALL, 1 + i % 4, 1, 1, 0, mask);
                gap.add(maker.next(s, 1, 0).operator());
            }
            Set<Integer> mongDoi = new HashSet<>();
            for (int op : QuestionMaker.MIXABLE_OPS) if (mask == 0 || (mask & QuestionMaker.bit(op)) != 0) mongDoi.add(op);
            kiemTra(gap.equals(mongDoi), "mask " + Integer.toBinaryString(mask) + ": ra " + gap + ", cần " + mongDoi);
        }
    }

    // 6. Dạng hiển thị giữ đúng định dạng cũ mà AppFormat, lịch sử, phiếu in đang dùng
    @Test
    public void dangHienThi() {
        Question cong = new Question(QuestionMaker.OP_ADD, 1, new Operation.CauHoi("12 + 34", 46, List.of(12L, 34L), List.of()));
        kiemTra(cong.text().equals("12\n+34"), "cộng xếp dọc: " + cong.text().replace("\n", "|"));
        kiemTra(cong.inlineText().equals("12 + 34 ="), "cộng một dòng: " + cong.inlineText());
        Question tru = new Question(QuestionMaker.OP_SUB, 1, new Operation.CauHoi("50 - 8", 42, List.of(50L, -8L), List.of()));
        kiemTra(tru.text().equals("50\n−8"), "trừ xếp dọc: " + tru.text().replace("\n", "|"));
        Question nhan = new Question(QuestionMaker.OP_MUL, 1, new Operation.CauHoi("42 × 3", 126, List.of(42L, 3L), List.of()));
        kiemTra(nhan.text().equals("42 x 3"), "nhân đặt ngang, dùng \" x \" để AppFormat đổi ký hiệu: " + nhan.text());
        Question chia = new Question(QuestionMaker.OP_DIV, 1, new Operation.CauHoi("84 : 4", 21, List.of(84L, 4L), List.of()));
        kiemTra(chia.text().equals("84 : 4"), "chia đặt ngang: " + chia.text());
        Question chuoi = new Question(QuestionMaker.OP_CHAIN, 1,
                new Operation.CauHoi("35 + 12 - 7", 40, List.of(35L, 12L, -7L), List.of()));
        kiemTra(chuoi.text().equals("35\n12\n−7"), "chuỗi xếp dọc: " + chuoi.text().replace("\n", "|"));
        kiemTra(chuoi.inlineText().equals("35 + 12 - 7 ="), "chuỗi một dòng: " + chuoi.inlineText());
        kiemTra(String.join(",", chuoi.signs()).equals(",+,-"), "dấu của chuỗi");
    }

    // 6b. Phép chia level 1–4 theo giai đoạn (LevelStages.division): đúng số chữ số, đúng loại câu (theo cả hai
    //     cách nhẩm), thương và số dư đúng; có dư chỉ khi bật. Mọi Tùy chỉnh hợp lệ đều sinh được, đúng kỹ năng.
    @Test
    public void chiaTheoGiaiDoanVaCoDu() {
        for (boolean coDu : new boolean[]{false, true}) {
            QuestionMaker maker = new QuestionMaker(new Random(9), coDu);
            for (int level = 1; level <= 4; level++) {
                for (int dung = 0; dung <= 15; dung++) {
                    LevelStages.DivisionStage gd = LevelStages.division(level, dung);
                    for (int n = 0; n < 60; n++) {
                        Question q = maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_DIV, level), 0, dung);
                        String ten = (coDu ? "có dư " : "") + "L" + level + " đúng " + dung + " " + q.inlineText();
                        List<Long> so = q.cauHoi().soHang();
                        kiemTra(q.level() == level, ten + ": level của câu phải là level đang chọn");
                        kiemTra(soChuSo(so.get(0)) == gd.dividendDigits() && soChuSo(so.get(1)) == gd.divisorDigits(),
                                ten + ": phải là " + gd.dividendDigits() + "÷" + gd.divisorDigits());
                        kiemTra(PhepChia.thuocLoai(gd.type(), so.get(0), so.get(1)), ten + ": phải là loại " + gd.type());
                        kiemTra((q.remainder() > 0) == coDu, ten + ": có dư phải đúng tùy chọn");
                        kiemTra(q.answer() * so.get(1) + q.remainder() == so.get(0) && q.remainder() < so.get(1), ten + ": thương, số dư sai");
                        kiemTra(q.answer() >= 2, ten + ": thương phải ≥ 2");
                    }
                }
            }
            for (int d1 = 1; d1 <= QuestionMaker.MAX_DIVIDEND_DIGITS; d1++) {
                for (int d2 = 1; d2 <= 6; d2++) {
                    for (int skill = 0; skill <= 4; skill++) {
                        QuestionSetup s = new QuestionSetup(QuestionMaker.OP_DIV, QuestionMaker.LEVEL_CUSTOM, d1, d2, skill,
                                QuestionMaker.ALL_MIXED_OPS);
                        boolean kyNangHopLe = QuestionMaker.skillValid(QuestionMaker.OP_DIV, skill, d1, d2);
                        for (int n = 0; n < 5; n++) {
                            try {
                                Question q = maker.next(s, 1, 0);
                                List<Long> so = q.cauHoi().soHang();
                                if (kyNangHopLe) {
                                    kiemTra(PhepChia.thuocLoai(PhepChia.loaiTheoLevel(skill), so.get(0), so.get(1)),
                                            s + " " + q.inlineText() + ": phải đúng kỹ năng đã chọn");
                                }
                            } catch (RuntimeException e) {
                                kiemTra(false, (coDu ? "có dư " : "") + s + ": " + e);
                                break;
                            }
                        }
                    }
                }
            }
            Question nhan = maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_MUL, 2), 1, 0);
            kiemTra(nhan.remainder() == 0, "phép nhân không có số dư");
        }
    }

    // 6e. Nhân, chia nhắm điểm yếu: câu có điểm yếu ra nhiều hơn hẳn, mà vẫn đúng level/giai đoạn
    @Test
    public void nhanChiaNhamDiemYeu() {
        Object[][] truongHop = {
                // {phép, level, số câu đúng (giai đoạn), điểm yếu}
                {QuestionMaker.OP_MUL, 4, 0, com.nguyenvanhuy.sorobanmath.sinhde.Bay.TICH_RIENG_MOT_CHU_SO},
                {QuestionMaker.OP_DIV, 3, 5, com.nguyenvanhuy.sorobanmath.sinhde.Bay.THUONG_CO_SO_0},
                {QuestionMaker.OP_DIV, 4, 5, com.nguyenvanhuy.sorobanmath.sinhde.Bay.SUA_THUONG_THEM},
        };
        QuestionMaker maker = new QuestionMaker(new Random(15));
        for (Object[] th : truongHop) {
            int op = (int) th[0], level = (int) th[1], dung = (int) th[2];
            DiemLuyen yeu = (DiemLuyen) th[3];
            int co = 0, khong = 0, n = 2000;
            for (int i = 0; i < n; i++) {
                Question nham = maker.next(QuestionSetup.ofLevel(op, level), 1, dung, Set.of(yeu));
                Question thuong = maker.next(QuestionSetup.ofLevel(op, level), 1, dung);
                if (HoSoHocSinh.cacDiem(nham.cauHoi()).contains(yeu)) co++;
                if (HoSoHocSinh.cacDiem(thuong.cauHoi()).contains(yeu)) khong++;
                if (op == QuestionMaker.OP_DIV) {
                    LevelStages.DivisionStage gd = LevelStages.division(level, dung);
                    List<Long> so = nham.cauHoi().soHang();
                    kiemTra(PhepChia.thuocLoai(gd.type(), so.get(0), so.get(1)), yeu + ": câu nhắm điểm yếu vẫn phải đúng giai đoạn");
                }
            }
            System.out.printf("    phép %d L%d, câu có %s: không nhắm %.1f%%, có nhắm %.1f%%%n",
                    op, level, yeu.ten(), 100.0 * khong / n, 100.0 * co / n);
            kiemTra(co > khong + n * 0.15, op + " " + yeu + ": nhắm điểm yếu phải ra câu chứa điểm đó nhiều hơn hẳn");
        }
    }

    // 6d. Phiếu in (tối đa 100 câu): không lặp câu, cố không trùng đáp án; cấu hình rất ít câu vẫn ra đủ phiếu
    @Test
    public void phieuInItLap() {
        QuestionMaker maker = new QuestionMaker(new Random(14));
        for (int op = QuestionMaker.OP_ADD; op <= QuestionMaker.OP_CHAIN; op++) {
            for (int level = 1; level <= 4; level++) {
                for (int soCau : new int[]{30, 100}) {
                    Set<String> cau = new HashSet<>(), dapAn = new HashSet<>();
                    for (int i = 0; i < soCau; i++) {
                        maker.nextForSheet(QuestionSetup.ofLevel(op, level), LevelRamp.progress(i, soCau), i, cau, dapAn);
                    }
                    System.out.printf("    phiếu phép %d L%d %3d câu: lặp câu %d, trùng đáp án %d%n",
                            op, level, soCau, soCau - cau.size(), soCau - dapAn.size());
                    kiemTra(cau.size() == soCau, "phép " + op + " L" + level + " " + soCau + " câu: không được lặp câu");
                }
            }
        }
        // Tùy chỉnh 1 chữ số chỉ có vài chục câu: phiếu 100 câu vẫn ra đủ (đành lặp)
        Set<String> cau = new HashSet<>(), dapAn = new HashSet<>();
        QuestionSetup it = new QuestionSetup(QuestionMaker.OP_ADD, QuestionMaker.LEVEL_CUSTOM, 1, 1, 1, QuestionMaker.ALL_MIXED_OPS);
        for (int i = 0; i < 100; i++) kiemTraDapAn(maker.nextForSheet(it, 1, i, cau, dapAn), "1 chữ số câu " + i);
        System.out.printf("    phiếu cộng 1 chữ số trực tiếp 100 câu: %d câu khác nhau, %d đáp án khác nhau%n", cau.size(), dapAn.size());
    }

    // 6c. Phép chia ít lặp: mỗi giai đoạn có nhiều số chia, số chia ra đều nhau; một ván 10 câu hiếm khi
    //     có đáp án trùng (chưa tính lớp chặn trùng đáp án của màn chơi)
    @Test
    public void chiaItLap() {
        QuestionMaker maker = new QuestionMaker(new Random(13));
        for (int level = 1; level <= 4; level++) {
            for (int dung : new int[]{0, 3, 8}) {
                if (level == 1 && dung == 3) continue; // level 1 chỉ có 2 giai đoạn
                LevelStages.DivisionStage gd = LevelStages.division(level, dung);
                java.util.Map<Long, Integer> soChia = new java.util.HashMap<>();
                Set<Long> dapAn = new HashSet<>();
                int n = 3000;
                for (int i = 0; i < n; i++) {
                    Question q = maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_DIV, level), 0, dung);
                    soChia.merge(q.cauHoi().soHang().get(1), 1, Integer::sum);
                    dapAn.add(q.answer());
                }
                int nhieuNhat = java.util.Collections.max(soChia.values());
                double trungBinh = (double) n / soChia.size();
                String ten = "L" + level + " " + gd;
                System.out.printf("    %-60s số chia %3d (nhiều nhất %.1f× trung bình), đáp án khác nhau %4d/%d%n",
                        ten, soChia.size(), nhieuNhat / trungBinh, dapAn.size(), n);
                int canCo = gd.divisorDigits() == 1 ? 8 : 15;
                kiemTra(soChia.size() >= canCo, ten + ": phải có ít nhất " + canCo + " số chia, có " + soChia.size());
                kiemTra(nhieuNhat <= 3 * trungBinh, ten + ": số chia ra không đều, nhiều nhất " + nhieuNhat + " lần");
                kiemTra(dapAn.size() >= 50, ten + ": quá ít đáp án khác nhau: " + dapAn.size());
            }
        }
        // Ván 20 câu, em đúng hết, ra câu như màn chơi (nextFresh): đếm ván có đáp án lặp lại.
        // So với không chặn (next) để thấy lớp chặn cần thiết thế nào
        for (int op : new int[]{QuestionMaker.OP_ADD, QuestionMaker.OP_SUB, QuestionMaker.OP_CHAIN, QuestionMaker.OP_MUL, QuestionMaker.OP_DIV}) {
            for (int level = 1; level <= 4; level++) {
                int vanLap = 0, vanLapKhongChan = 0, soVan = 300;
                for (int v = 0; v < soVan; v++) {
                    java.util.ArrayDeque<Long> ganDay = new java.util.ArrayDeque<>();
                    Set<Long> daRa = new HashSet<>(), daRaKhongChan = new HashSet<>();
                    String truoc = "";
                    boolean lap = false, lapKhongChan = false;
                    for (int i = 0; i < 20; i++) {
                        QuestionSetup s = QuestionSetup.ofLevel(op, level);
                        Question q = maker.nextFresh(s, 0, i, Set.of(), truoc, ganDay);
                        truoc = q.inlineText();
                        QuestionMaker.remember(ganDay, q.answer());
                        lap |= !daRa.add(q.answer());
                        lapKhongChan |= !daRaKhongChan.add(maker.next(s, 0, i).answer());
                    }
                    if (lap) vanLap++;
                    if (lapKhongChan) vanLapKhongChan++;
                }
                System.out.printf("    phép %d L%d: ván 20 câu có đáp án lặp: %.1f%% (không chặn: %.1f%%)%n",
                        op, level, 100.0 * vanLap / soVan, 100.0 * vanLapKhongChan / soVan);
                kiemTra(vanLap <= soVan * 0.02, "phép " + op + " L" + level + ": quá nhiều ván có đáp án lặp: " + vanLap + "/" + soVan);
            }
        }
    }

    // 7. Mã bảng kỷ lục: có tiền tố v2, tổ hợp phép và kỹ năng Tùy chỉnh, không quá 64 ký tự
    @Test
    public void khoaBangXepHang() {
        kiemTra(LocalScores.boardKey(1, null, QuestionSetup.ofLevel(1, 2), null, null).equals("v2_m1_op1_lv2"),
                "level thường");
        int congTru = QuestionMaker.bit(QuestionMaker.OP_ADD) | QuestionMaker.bit(QuestionMaker.OP_SUB);
        kiemTra(LocalScores.boardKey(2, null, new QuestionSetup(0, 3, 1, 1, 0, congTru), null, 60)
                .equals("v2_m2_op0k12_lv3"), "Tổng hợp chỉ cộng trừ");
        kiemTra(LocalScores.boardKey(1, null, new QuestionSetup(0, 3, 1, 1, 0, QuestionMaker.ALL_MIXED_OPS), null, null)
                .equals("v2_m1_op0_lv3"), "Tổng hợp đủ 4 phép không có k");
        kiemTra(LocalScores.boardKey(1, null, new QuestionSetup(2, 5, 2, 4, 3, QuestionMaker.ALL_MIXED_OPS), null, null)
                .equals("v2_m1_op2_lv5_d4x2_s3"), "Tùy chỉnh trừ: số bị trừ trước, có kỹ năng");
        String dai = LocalScores.boardKey(4, 1, new QuestionSetup(0, 5, 7, 6, 0, congTru), 100, null);
        kiemTra(dai.length() <= 64, "khóa dài nhất vẫn ≤ 64 ký tự: " + dai);
    }

    private static void kiemTraDapAn(Question q, String ten) {
        List<Long> so = q.cauHoi().soHang();
        long dung;
        switch (q.operator()) {
            case QuestionMaker.OP_MUL: dung = so.get(0) * so.get(1); break;
            case QuestionMaker.OP_DIV: dung = so.get(0) / so.get(1); break;
            default: dung = 0; for (long x : so) dung += x; break;
        }
        kiemTra(q.answer() == dung, ten + ": đáp án " + q.answer() + ", đúng là " + dung);
        kiemTra(q.answer() >= 0, ten + ": đáp án âm");
    }

    /** Level của kỹ năng khó nhất trong các bước gảy chính (cộng, trừ, chuỗi). */
    private static int kyNangCaoNhat(Question q) {
        int max = 0;
        for (BuocGay b : q.cauHoi().loiGiai()) {
            if (!b.laNhoMuon()) max = Math.max(max, b.kyNang().level());
        }
        return max;
    }

    /** Tính chuỗi bớt 1 cột: cột của kỹ năng nhiều cột nhất, bằng nhau thì kỹ năng thấp hơn (mảng đã sắp xếp). */
    private static int[][] botCotChuoi(int[][] luaChon) {
        int[][] kq = new int[luaChon.length][];
        for (int i = 0; i < luaChon.length; i++) {
            int[] a = luaChon[i];
            int bo = a[0], nhieuNhat = 0;
            for (int l : a) {
                int dem = (int) Arrays.stream(a).filter(x -> x == l).count();
                if (dem > nhieuNhat) { bo = l; nhieuNhat = dem; } // a tăng dần nên bằng nhau thì giữ level thấp hơn
            }
            int viTri = 0;
            while (a[viTri] != bo) viTri++;
            int[] b = new int[a.length - 1];
            for (int j = 0, k = 0; j < a.length; j++) if (j != viTri) b[k++] = a[j];
            kq[i] = b;
        }
        return kq;
    }

    /** Level của kỹ năng khó nhất ở từng cột (0 = hàng đơn vị), chỉ tính bước gảy chính. */
    private static int[] kyNangTungCot(Question q, int soCot) {
        int[] cot = new int[soCot];
        for (BuocGay b : q.cauHoi().loiGiai()) {
            if (!b.laNhoMuon()) cot[b.cot()] = Math.max(cot[b.cot()], b.kyNang().level());
        }
        return cot;
    }

    private static int soChuSo(long x) {
        return Long.toString(Math.abs(x)).length();
    }
}

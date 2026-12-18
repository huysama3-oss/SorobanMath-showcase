package com.nguyenvanhuy.sorobanmath.progress;

import com.nguyenvanhuy.sorobanmath.question.Question;
import com.nguyenvanhuy.sorobanmath.question.QuestionFactory;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.question.QuestionSetup;
import com.nguyenvanhuy.sorobanmath.sinhde.Bay;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;
import com.nguyenvanhuy.sorobanmath.sinhde.KiemThuCoSo;
import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;

import org.junit.Test;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Bộ test cho quá trình luyện tập: chẩn đoán từng bước (StepTracker), tiến độ level (LevelProgress),
 * lưu hồ sơ (ProfileCodec), chia lỗi (HoSoHocSinh), thời gian mục tiêu và ra đề theo điểm yếu. JUnit 4.
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.progress.*"
 */
public class PracticeProgressTest extends KiemThuCoSo {

    private static final int COLUMNS = 12;
    private static final HoSoHocSinh.Ban CONG_5_BAN_LON = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 5);
    private static final HoSoHocSinh.Ban CONG_4_BAN_LON = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 4);

    /** Câu cộng/trừ/chuỗi cho sẵn, sinh lời giải bằng bàn tính ảo như bộ sinh đề. */
    private static Question cau(int op, long... soHang) {
        return QuestionFactory.of(op, soHang);
    }

    /** Bàn tính 12 cột đang hiện value, hàng đơn vị lệch sang trái shift cột. */
    private static String board(long value, int shift) {
        String s = BigInteger.valueOf(value).multiply(BigInteger.TEN.pow(shift)).toString();
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < COLUMNS; i++) sb.append('0');
        return sb.append(s).toString();
    }

    // 1. 96 + 54 gảy đúng: 96 → 146 → 150 (kể cả trạng thái thừa giữa bước bạn lớn) → mọi bước đúng
    @Test
    public void ganDungMoiBuoc() {
        Question q = cau(QuestionMaker.OP_ADD, 96, 54);
        for (int shift : new int[]{0, 2, 5}) {
            StepTracker t = new StepTracker(q);
            for (long v : new long[]{0, 6, 96, 196, 146, 156, 150}) t.observe(board(v, shift));
            kiemTra(t.result() == StepTracker.Result.ALL_STEPS_OK, "lệch " + shift + " cột: phải là mọi bước đúng, nhận " + t.result());
            kiemTra(t.failedStep() == -1, "không có bước sai");
        }
    }

    // 2. 96 + 54 sai ở hàng đơn vị (146 rồi ra 140): bước sai là +4 bạn lớn; bước +5 trước đó ghi đúng
    @Test
    public void saiOHangDonVi() {
        Question q = cau(QuestionMaker.OP_ADD, 96, 54);
        StepTracker t = new StepTracker(q);
        for (long v : new long[]{90, 96, 146, 140}) t.observe(board(v, 1));
        kiemTra(t.result() == StepTracker.Result.FAILED_STEP, "phải biết bước sai, nhận " + t.result());
        BuocGay sai = q.cauHoi().loiGiai().get(t.failedStep());
        kiemTra(!sai.laNhoMuon() && sai.cot() == 0 && sai.chuSo() == 4, "bước sai phải là hàng đơn vị +4, nhận " + sai);

        Map<DiemLuyen, Double> loi = StepTracker.blame(q, false, t, new HoSoHocSinh());
        kiemTra(loi.get(CONG_4_BAN_LON) == 1.0, "bạn lớn +4 nhận trọn lỗi: " + loi);
        kiemTra(loi.get(CONG_5_BAN_LON) == 0.0, "bạn lớn +5 (đã làm đúng) không có lỗi: " + loi);
    }

    // 3. Sai ngay bước đầu (đặt 96 rồi gảy sai hàng chục): bước sai là hàng chục; các bước sau không ghi
    @Test
    public void saiBuocDauKhongGhiBuocSau() {
        Question q = cau(QuestionMaker.OP_ADD, 96, 54);
        StepTracker t = new StepTracker(q);
        for (long v : new long[]{96, 136, 140}) t.observe(board(v, 0));
        BuocGay sai = q.cauHoi().loiGiai().get(t.failedStep());
        kiemTra(sai.cot() == 1 && sai.chuSo() == 5, "bước sai phải là hàng chục +5, nhận " + sai);
        Map<DiemLuyen, Double> loi = StepTracker.blame(q, false, t, new HoSoHocSinh());
        kiemTra(loi.size() == 1 && loi.get(CONG_5_BAN_LON) == 1.0, "chỉ ghi bước sai, không ghi bước chưa làm tới: " + loi);
    }

    // 4. Không đủ dữ liệu: không đặt số đầu, hoặc đặt rồi không gảy tiếp, hoặc nhân chia
    @Test
    public void khongDuDuLieu() {
        Question q = cau(QuestionMaker.OP_ADD, 96, 54);
        StepTracker chuaDat = new StepTracker(q);
        chuaDat.observe(board(150, 0));
        kiemTra(chuaDat.result() == StepTracker.Result.NOT_TRACKED, "chưa đặt số đầu: không chẩn đoán");
        StepTracker datRoiThoi = new StepTracker(q);
        datRoiThoi.observe(board(96, 0));
        kiemTra(datRoiThoi.result() == StepTracker.Result.NOT_TRACKED, "đặt số đầu rồi không gảy tiếp: không chẩn đoán");

        Question chia = new QuestionMaker(new Random(1)).next(QuestionSetup.ofLevel(QuestionMaker.OP_DIV, 1), 1, 0);
        StepTracker t = new StepTracker(chia);
        t.observe(board(chia.cauHoi().soHang().get(0), 0));
        t.observe(board(1, 0));
        kiemTra(t.result() == StepTracker.Result.NOT_TRACKED, "chia: chưa chẩn đoán bằng hạt");

        // Không biết bước sai: chia đúng 1 lỗi cho các điểm trong câu
        Map<DiemLuyen, Double> loi = StepTracker.blame(q, false, chuaDat, new HoSoHocSinh());
        double tong = 0;
        for (double x : loi.values()) tong += x;
        kiemTra(Math.abs(tong - 1) < 1e-9, "không biết bước sai thì tổng phần lỗi là 1, nhận " + tong);
    }

    // 5. Tính chuỗi 35 + 12 − 7: mốc 35, 45, 47, 40; sai ở −7 (ra 44)
    @Test
    public void chuoiSaiOSoTru() {
        Question q = cau(QuestionMaker.OP_CHAIN, 35, 12, -7);
        StepTracker t = new StepTracker(q);
        for (long v : new long[]{35, 45, 47, 44}) t.observe(board(v, 0));
        BuocGay sai = q.cauHoi().loiGiai().get(t.failedStep());
        kiemTra(sai.laTru() && sai.chuSo() == 7 && sai.viTriSoHang() == 2, "bước sai phải là −7 của số thứ ba, nhận " + sai);
    }

    // 6. Học sinh "giỏi" mô phỏng trên mọi cấp độ cộng, trừ, chuỗi: gảy từng bước (có trạng thái thừa) → luôn đúng hết
    //    Học sinh sai đúng một bước rồi làm tiếp: tìm đúng bước sai ở gần như mọi câu, không bao giờ đổ lỗi cho bước trước đó
    @Test
    public void moPhongHocSinh() {
        QuestionMaker maker = new QuestionMaker(new Random(6));
        Random r = new Random(7);
        int dungViTri = 0, sauBuocThat = 0, tong = 0;
        for (int op : new int[]{QuestionMaker.OP_ADD, QuestionMaker.OP_SUB, QuestionMaker.OP_CHAIN}) {
            for (int level = 1; level <= 4; level++) {
                for (int n = 0; n < 300; n++) {
                    Question q = maker.next(QuestionSetup.ofLevel(op, level), 1, n % 12); // đủ mọi giai đoạn (LevelStages)
                    List<BuocGay> steps = q.cauHoi().loiGiai();
                    int shift = r.nextInt(3);

                    StepTracker gioi = new StepTracker(q);
                    long v = q.cauHoi().soHang().get(0);
                    gioi.observe(board(v, shift));
                    for (BuocGay b : steps) {
                        if (b.laNhoMuon()) continue;
                        long delta = (b.laTru() ? -1 : 1) * b.chuSo() * pow10(b.cot());
                        gioi.observe(board(v + delta + 7 * pow10(b.cot()), shift)); // trạng thái thừa giữa chừng
                        v += delta;
                        gioi.observe(board(v, shift));
                    }
                    kiemTra(gioi.result() == StepTracker.Result.ALL_STEPS_OK, q.inlineText() + ": học sinh giỏi phải đúng hết");

                    // Sai ở bước chính thứ k: gảy lệch 1 đơn vị ở cột đó rồi làm tiếp đúng các bước sau
                    int soBuocChinh = 0;
                    for (BuocGay b : steps) if (!b.laNhoMuon()) soBuocChinh++;
                    int k = r.nextInt(soBuocChinh);
                    StepTracker sai = new StepTracker(q);
                    v = q.cauHoi().soHang().get(0);
                    sai.observe(board(v, 0));
                    int idx = 0, buocSaiThat = -1;
                    for (int i = 0; i < steps.size(); i++) {
                        BuocGay b = steps.get(i);
                        if (b.laNhoMuon()) continue;
                        v += (b.laTru() ? -1 : 1) * b.chuSo() * pow10(b.cot());
                        if (idx == k) {
                            v += pow10(b.cot()); // gảy dư 1 hạt
                            buocSaiThat = i;
                        }
                        idx++;
                        if (v >= 0) sai.observe(board(v, 0));
                    }
                    tong++;
                    kiemTra(sai.result() == StepTracker.Result.FAILED_STEP, q.inlineText() + ": phải tìm ra có bước sai");
                    if (sai.failedStep() == buocSaiThat) dungViTri++;
                    else if (sai.failedStep() < buocSaiThat) kiemTra(false, q.inlineText() + ": không được đổ lỗi cho bước đã làm đúng trước đó");
                    else sauBuocThat++;
                }
            }
        }
        // Tìm nhầm sang bước sau chỉ xảy ra khi số sau lúc sai tình cờ trùng mốc kế tiếp (chuỗi số nhỏ,
        // ví dụ 6 + 1 + 1 − 1: gảy 9 thay vì 8 rồi −1 ra đúng 8). Chỉ nhìn số trên bàn tính thì không phân biệt được
        System.out.printf("    Mô phỏng sai một bước: tìm đúng bước sai %.1f%%, nhầm sang bước sau %.1f%% (%d câu)%n",
                100.0 * dungViTri / tong, 100.0 * sauBuocThat / tong, tong);
        kiemTra(dungViTri > tong * 0.95, "phải tìm đúng bước sai ở gần như mọi câu");
    }

    private static long pow10(int n) {
        long v = 1;
        for (int i = 0; i < n; i++) v *= 10;
        return v;
    }

    // 7. Tiêu chí đạt level: đủ 20 câu, đúng ≥ 18, tốc độ ≥ 100%; lưu rồi đọc lại giữ nguyên
    @Test
    public void tienDoLevel() {
        LevelProgress p = new LevelProgress();
        for (int i = 0; i < 19; i++) p.add(true, 4000, 5000);
        kiemTra(!p.mastered(), "chưa đủ 20 câu thì chưa đạt");
        p.add(true, 4000, 5000);
        kiemTra(p.mastered() && p.speedPercent() == 125, "20/20 đúng, nhanh hơn mục tiêu: đạt, tốc độ 125%, nhận " + p.speedPercent());
        p.add(false, 3000, 5000);
        p.add(false, 3000, 5000);
        kiemTra(p.count() == 20 && p.correctCount() == 18 && p.mastered(), "chỉ giữ 20 câu gần nhất; 18/20 vẫn đạt");
        p.add(false, 3000, 5000);
        kiemTra(!p.mastered(), "17/20 thì chưa đạt");

        LevelProgress cham = new LevelProgress();
        for (int i = 0; i < 20; i++) cham.add(true, 6000, 5000);
        kiemTra(!cham.mastered() && cham.speedPercent() == 83, "đúng hết nhưng chậm hơn mục tiêu thì chưa đạt");

        LevelProgress doc = LevelProgress.parse(p.serialize());
        kiemTra(doc.serialize().equals(p.serialize()) && doc.correctCount() == p.correctCount(), "lưu rồi đọc lại phải giữ nguyên");
        kiemTra(LevelProgress.parse("1:abc:3,x,1:4000:5000").count() == 1, "dữ liệu hỏng thì bỏ qua phần hỏng");
        kiemTra(new LevelProgress().speedPercent() == -1, "chưa có câu đúng thì tốc độ là −1");
    }

    // 8. Hồ sơ lưu thành chuỗi rồi đọc lại giữ nguyên tỉ lệ sai, kể cả bẫy nhân chia; mã lạ bị bỏ qua
    @Test
    public void luuHoSo() {
        HoSoHocSinh hoSo = new HoSoHocSinh();
        Question q = cau(QuestionMaker.OP_ADD, 96, 54);
        hoSo.ghiNhan(q.cauHoi(), false);
        hoSo.ghiNhanTrongSo(Map.of(Bay.SUA_THUONG_BOT, 0.5));
        HoSoHocSinh doc = ProfileCodec.decode(ProfileCodec.encode(hoSo));
        for (DiemLuyen d : List.of(CONG_4_BAN_LON, CONG_5_BAN_LON, Bay.SUA_THUONG_BOT)) {
            kiemTra(Math.abs(doc.tiLeSai(d) - hoSo.tiLeSai(d)) < 1e-3, "đọc lại phải giữ tỉ lệ sai của " + d.ma());
        }
        kiemTra(ProfileCodec.decode("BAY:KHONG_CO=1;1|rác|BAN:+:BAN_LON:4=2;1").xuat().size() == 1, "mã lạ, phần hỏng bị bỏ qua");
        kiemTra(ProfileCodec.decode("").xuat().isEmpty() && ProfileCodec.decode(null).xuat().isEmpty(), "chuỗi rỗng là hồ sơ trống");
    }

    // 9. Chia lỗi theo độ yếu: tổng 1, điểm yếu hơn nhận phần lớn hơn; ghi theo phần lỗi
    @Test
    public void chiaLoi() {
        HoSoHocSinh hoSo = new HoSoHocSinh();
        hoSo.ghiNhanTrongSo(Map.of(CONG_4_BAN_LON, 1.0));
        hoSo.ghiNhanTrongSo(Map.of(CONG_4_BAN_LON, 1.0));
        Map<DiemLuyen, Double> loi = hoSo.chiaLoiTheoDoYeu(cau(QuestionMaker.OP_ADD, 96, 54).cauHoi());
        kiemTra(Math.abs(loi.get(CONG_4_BAN_LON) + loi.get(CONG_5_BAN_LON) - 1) < 1e-9, "tổng phần lỗi là 1");
        kiemTra(loi.get(CONG_4_BAN_LON) > loi.get(CONG_5_BAN_LON), "điểm hay sai nhận phần lỗi lớn hơn: " + loi);

        HoSoHocSinh moi = new HoSoHocSinh();
        moi.ghiNhanTrongSo(Map.of(CONG_5_BAN_LON, 0.0));
        kiemTra(moi.xuat().get(CONG_5_BAN_LON).soLan() == 1 && moi.xuat().get(CONG_5_BAN_LON).soLanSai() == 0,
                "phần lỗi 0 là một lần làm đúng");
    }

    // 10. Thời gian mục tiêu theo khối lượng thao tác
    @Test
    public void thoiGianMucTieu() {
        kiemTra(cau(QuestionMaker.OP_ADD, 96, 54).targetTimeMs() == 2000 + 2 * 1500, "96 + 54: 2 bước gảy chính → 5 giây");
        kiemTra(cau(QuestionMaker.OP_CHAIN, 35, 12, -7).targetTimeMs() == 2000 + 3 * 1500, "35 + 12 − 7: 3 bước → 6,5 giây");
    }

    // 10b. Phép nhân 42 × 13: bàn tính trống, cộng dồn tích riêng 04 (hàng trăm), 12, 02 (hàng chục), 06:
    //      400 → 500 → 520 → 540 → 546. Sai ở tích riêng cuối (2 × 3): lỗi chia đôi giữa bước gảy và bẫy 06
    @Test
    public void nhanCongDonTichRieng() {
        Question q = QuestionFactory.multiplication(42, 13);
        for (int shift : new int[]{0, 3}) {
            StepTracker dung = new StepTracker(q);
            for (long v : new long[]{400, 500, 520, 540, 546}) dung.observe(board(v, shift));
            kiemTra(dung.result() == StepTracker.Result.ALL_STEPS_OK, "nhân gảy đúng, lệch " + shift + " cột: " + dung.result());
        }

        StepTracker sai = new StepTracker(q);
        for (long v : new long[]{400, 500, 520, 540, 548}) sai.observe(board(v, 0));
        BuocGay buoc = q.cauHoi().loiGiai().get(sai.failedStep());
        kiemTra(buoc.chuSo() == 6 && buoc.cot() == 0 && buoc.viTriSoHang() == 4, "bước sai phải là +6 của tích riêng 2 × 3, nhận " + buoc);
        Map<DiemLuyen, Double> loi = StepTracker.blame(q, false, sai, new HoSoHocSinh());
        kiemTra(loi.get(new HoSoHocSinh.Ban(false, KyNang.TRUC_TIEP, 6)) == 0.5, "bước gảy +6 nhận nửa lỗi: " + loi);
        kiemTra(loi.get(Bay.TICH_RIENG_MOT_CHU_SO) == 0.5, "bẫy 06 của tích riêng đó nhận nửa lỗi: " + loi);

        StepTracker khongGay = new StepTracker(q);
        khongGay.observe(board(0, 0));
        kiemTra(khongGay.result() == StepTracker.Result.NOT_TRACKED, "chưa gảy tích riêng nào: không chẩn đoán");
    }

    // 11. Ra đề theo điểm yếu: bạn hiếm (bạn lớn +1, chỉ gảy được khi cột đang 9) xuất hiện nhiều hơn hẳn
    @Test
    public void raDeTheoDiemYeu() {
        HoSoHocSinh.Ban hiem = new HoSoHocSinh.Ban(false, KyNang.BAN_LON, 1);
        QuestionMaker maker = new QuestionMaker(new Random(11));
        int co = 0, khong = 0, n = 3000;
        for (int i = 0; i < n; i++) {
            if (HoSoHocSinh.cacDiem(maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_ADD, 3), 1, 10, Set.of(hiem)).cauHoi()).contains(hiem)) co++;
            if (HoSoHocSinh.cacDiem(maker.next(QuestionSetup.ofLevel(QuestionMaker.OP_ADD, 3), 1, 10).cauHoi()).contains(hiem)) khong++;
        }
        System.out.printf("    Câu có bạn lớn +1: không nhắm %.1f%%, có nhắm %.1f%%%n", 100.0 * khong / n, 100.0 * co / n);
        kiemTra(co > khong * 1.5, "nhắm điểm yếu phải ra câu chứa điểm đó nhiều hơn hẳn");
    }
}

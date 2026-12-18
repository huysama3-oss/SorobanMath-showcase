package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * Sinh câu hỏi trừ hai số theo level kỹ năng soroban:
 *   1 – trực tiếp, 2 – bạn nhỏ, 3 – bạn lớn, 4 – bạn lớn kết hợp bạn nhỏ.
 *
 * Kết quả luôn không âm, nên số trừ (digit2) không được nhiều chữ số hơn số bị trừ (digit1).
 *
 * Cam kết của class (đã có test kiểm chứng trong KiemThuPhepTru):
 *  1. Ở cột mà cả hai số đều có chữ số ("cột chung"), mọi bước chính dùng kỹ năng có level ≤ level
 *     đã chọn, và số cột dùng đúng kỹ năng của level theo MatDo:
 *       - GIOI_THIEU (mặc định): mọi cột chung.
 *       - CUNG_CO:  ít nhất một nửa số cột chung (làm tròn lên).
 *       - HOA_TRON: ít nhất một cột chung.
 *     Ngoại lệ: ở level 3, 4 mà hai số có cùng số chữ số thì cột đầu tiên không có cột nào
 *     bên trái để mượn, nên không tính vào các cột trên; cột đó là bước trực tiếp (GIOI_THIEU)
 *     hoặc trực tiếp/bạn nhỏ (CUNG_CO, HOA_TRON).
 *  2. Bước bị mượn 1 ở cột trái (chỉ xuất hiện ở level 3, 4):
 *       - CheDo.THUAN:    luôn gảy trực tiếp, không bao giờ mượn dây chuyền.
 *       - CheDo.TICH_LUY: được dùng mọi kỹ năng đã học, kể cả mượn dây chuyền.
 *  3. Chọn "bạn" (chữ số d của số trừ) trước, đều nhau, rồi mới chọn S,
 *     để bạn nào cũng được luyện ngang nhau.
 *  4. generateQuestion(..., uuTien): nếu đặt được, câu chứa một bạn trừ trong uuTien (xem hàm đó).
 */
public class PhepTru implements Operation {

    /** Hiệu của hai số 18 chữ số vẫn vừa kiểu long. */
    public static final int SO_CHU_SO_TOI_DA = 18;

    /** Ràng buộc chữ số còn lại trên cột sau bước chính, khi cột này sắp bị mượn 1. */
    private enum RangBuoc {
        KHONG,       // không ràng buộc
        KHAC_0,      // còn ít nhất 1 để cho mượn (không mượn dây chuyền)
        KHAC_0_VA_5  // như trên, và bị mượn 1 phải gảy trực tiếp (5 − 1 cần bạn nhỏ)
    }

    /** Một "bạn": chữ số d, kèm các chữ số S có thể đứng trên cột trước khi trừ d. */
    private record LuaChon(int d, int[] cacS) {}

    /** Khóa tra bảng. chuSoDau: cột này là chữ số đầu của số bị trừ (S phải ≥ 1). */
    private record Khoa(KyNang kyNang, boolean chuSoDau, RangBuoc rangBuoc) {}

    /** Bảng tra tính sẵn một lần cho cả app (4 kỹ năng × 2 × 3 = 24 danh sách). */
    private static final Map<Khoa, List<LuaChon>> BANG = taoBang();

    private final Random random;
    private final CheDo cheDo;
    private final MatDo matDo;

    public PhepTru() {
        this(new Random(), CheDo.THUAN, MatDo.GIOI_THIEU);
    }

    /** Truyền Random có seed, ví dụ new Random(42), để test luôn ra cùng một dãy câu hỏi. */
    public PhepTru(Random random, CheDo cheDo) {
        this(random, cheDo, MatDo.GIOI_THIEU);
    }

    /** matDo: bao nhiêu cột chung phải dùng kỹ năng mục tiêu (xem MatDo). */
    public PhepTru(Random random, CheDo cheDo, MatDo matDo) {
        this.random = Objects.requireNonNull(random);
        this.cheDo = Objects.requireNonNull(cheDo);
        this.matDo = Objects.requireNonNull(matDo);
    }

    @Override
    public int soLevel() {
        return KyNang.values().length;
    }

    @Override
    public String tenLevel(int level) {
        return KyNang.tuLevel(level).ten();
    }

    @Override
    public String loiCauHinh(int level, int digit1, int digit2) {
        String loi = Operation.loiChung(level, soLevel(), digit1, digit2, SO_CHU_SO_TOI_DA);
        if (loi != null) return loi;
        if (digit2 > digit1) {
            return "Số trừ (digit2 = " + digit2 + ") không được nhiều chữ số hơn số bị trừ (digit1 = "
                    + digit1 + "), vì kết quả sẽ âm";
        }
        if (level >= KyNang.BAN_LON.level() && digit1 == 1 && digit2 == 1) {
            return "Level " + level + " cần mượn ở cột bên trái nên không làm được với 1 chữ số trừ 1 chữ số."
                    + " Hãy cho digit1 > digit2, hoặc cả hai từ 2 chữ số trở lên";
        }
        return null;
    }

    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2) {
        return generateQuestion(level, digit1, digit2, Set.of());
    }

    /**
     * uuTien: các bạn trừ (HoSoHocSinh.Ban) em hay sai. Một bạn có level ≤ level đã chọn được đặt
     * vào một cột chung có thể chọn kỹ năng; nếu ở cột đó không gảy được bạn này (vì ràng buộc mượn,
     * chữ số đầu) thì cột đó chọn như bình thường. Điểm luyện khác bị bỏ qua.
     */
    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2, Set<? extends DiemLuyen> uuTien) {
        batBuocHopLe(level, digit1, digit2);
        KyNang mucTieu = KyNang.tuLevel(level);
        // Level 3, 4: kỹ năng mục tiêu có S < d nên phải mượn 1 ở cột bên trái
        boolean mucTieuCoMuon = mucTieu.level() >= KyNang.BAN_LON.level();
        boolean cungSoChuSo = digit1 == digit2;
        // Hai số cùng số chữ số: cột đầu không có cột bên trái để mượn, nên không dùng được bạn lớn,
        // kết hợp. Khi đó các cột chọn được kỹ năng (kể cả mục tiêu) chỉ là các cột chung bên dưới.
        boolean cotDauKhongMuon = mucTieuCoMuon && cungSoChuSo;
        int soCotChon = cotDauKhongMuon ? digit2 - 1 : digit2;
        boolean[] batBuoc = ChonCot.cotMucTieu(random, soCotChon, matDo.soCotMucTieu(soCotChon));
        HoSoHocSinh.Ban banUuTien = ChonCot.banUuTien(random, uuTien, true, mucTieu, matDo);
        int cotUuTien = ChonCot.cotChoBan(random, banUuTien, mucTieu, batBuoc);
        return dung(digit1, digit2, banUuTien, cotUuTien, viTri ->
                // Cột đầu không có chỗ để mượn: chỉ trực tiếp hoặc bạn nhỏ (GIOI_THIEU: trực tiếp)
                viTri >= soCotChon ? (matDo == MatDo.GIOI_THIEU ? KyNang.TRUC_TIEP
                        : KyNang.values()[random.nextInt(KyNang.BAN_NHO.level())])
                        : batBuoc[viTri] ? mucTieu
                        : ChonCot.kyNangOnTap(random, mucTieu));
    }

    /**
     * Câu trừ hai số cùng cot.length chữ số, cột viTri (0 = hàng đơn vị) dùng đúng kỹ năng cot[viTri]
     * (lộ trình từng giai đoạn của level, xem question.LevelStages). Cột đầu không có cột bên trái để
     * mượn nên phải là trực tiếp hoặc bạn nhỏ. Bước bị mượn vẫn theo CheDo.
     * uuTien: nếu có bạn em hay sai cùng kỹ năng với một cột thì đặt bạn đó vào cột ấy.
     */
    public CauHoi generateTheoCot(KyNang[] cot, Set<? extends DiemLuyen> uuTien) {
        int n = cot.length;
        batBuocHopLe(KyNang.TRUC_TIEP.level(), n, n);
        if (cot[n - 1].level() >= KyNang.BAN_LON.level()) {
            throw new IllegalArgumentException("Cột đầu của phép trừ không mượn được, không dùng được " + cot[n - 1].ten());
        }
        ChonCot.UuTienCot ut = ChonCot.uuTienTheoCot(random, uuTien, true, cot);
        return dung(n, n, ut == null ? null : ut.ban(), ut == null ? -1 : ut.cot(), viTri -> cot[viTri]);
    }

    /**
     * Dựng câu từ hàng đơn vị lên. kyNangCot: kỹ năng của từng cột chung (trừ cột ưu tiên), gọi đúng
     * một lần mỗi cột theo thứ tự từ hàng đơn vị. Cột đầu của số bị trừ không được dùng bạn lớn, kết hợp.
     */
    private CauHoi dung(int digit1, int digit2, HoSoHocSinh.Ban banUuTien, int cotUuTien,
                        IntFunction<KyNang> kyNangCot) {
        boolean thuan = cheDo == CheDo.THUAN;
        long soBiTru = 0;
        long soTru = 0;
        long luyThua = 1;
        boolean biMuon = false; // cột này bị cột bên phải mượn 1 (trực tiếp hoặc dây chuyền)
        // Đi từ hàng đơn vị (viTri = 0) lên, để biết cột nào sẽ bị cột bên phải mượn
        for (int viTri = 0; viTri < digit1; viTri++, luyThua *= 10) {
            boolean chuSoDau = viTri == digit1 - 1;
            boolean muonRa;

            if (viTri < digit2) {
                KyNang kyNang = viTri == cotUuTien ? banUuTien.kyNang() : kyNangCot.apply(viTri);
                RangBuoc rangBuoc = (biMuon && thuan) ? RangBuoc.KHAC_0_VA_5 : RangBuoc.KHONG;
                // Cột đầu bị mượn thì phải còn lại ≥ 1 để không ra số âm
                if (chuSoDau && biMuon) rangBuoc = thuan ? RangBuoc.KHAC_0_VA_5 : RangBuoc.KHAC_0;
                List<LuaChon> dsBan = BANG.get(new Khoa(kyNang, chuSoDau, rangBuoc));
                LuaChon ban = viTri == cotUuTien ? timBan(dsBan, banUuTien.chuSo()) : null;
                if (ban == null) ban = dsBan.get(random.nextInt(dsBan.size()));  // chọn d trước
                int s = ban.cacS()[random.nextInt(ban.cacS().length)];             // rồi mới chọn S
                soBiTru += s * luyThua;
                soTru += ban.d() * luyThua;
                // Mượn ở cột trái: bạn lớn/kết hợp, hoặc còn 0 mà bị mượn (dây chuyền, chỉ ở TICH_LUY)
                muonRa = s < ban.d() || (biMuon && s == ban.d());
            } else {
                // Cột chỉ có số bị trừ
                int c = chonChuSo(chuSoDau, biMuon && thuan);
                soBiTru += c * luyThua;
                muonRa = biMuon && c == 0;
            }
            biMuon = muonRa;
        }

        List<BuocGay> loiGiai = new BanTinhAo(soBiTru).tru(soTru);
        return new CauHoi(soBiTru + " - " + soTru, soBiTru - soTru,
                List.of(soBiTru, -soTru), loiGiai); // số âm = trừ, giống Chuoi
    }

    private static LuaChon timBan(List<LuaChon> dsBan, int d) {
        for (LuaChon lc : dsBan) if (lc.d() == d) return lc;
        return null;
    }

    /** Chữ số cho cột chỉ có số bị trừ. Nếu bước bị mượn vào cột này phải gảy trực tiếp thì tránh 0 và 5. */
    private int chonChuSo(boolean chuSoDau, boolean muonPhaiTrucTiep) {
        int[] ungVien = IntStream.rangeClosed(chuSoDau ? 1 : 0, 9)
                .filter(c -> !muonPhaiTrucTiep || biMuonTrucTiepDuoc(c))
                .toArray();
        return ungVien[random.nextInt(ungVien.length)];
    }

    /** Cột đang hiện chữ số này, bị mượn 1: gảy trực tiếp được trừ khi là 0 (mượn tiếp) hoặc 5 (cần bạn nhỏ). */
    private static boolean biMuonTrucTiepDuoc(int chuSo) {
        return chuSo != 0 && chuSo != 5;
    }

    private static boolean thoaMan(RangBuoc rangBuoc, int conLai) {
        return switch (rangBuoc) {
            case KHONG -> true;
            case KHAC_0 -> conLai != 0;
            case KHAC_0_VA_5 -> biMuonTrucTiepDuoc(conLai);
        };
    }

    private static Map<Khoa, List<LuaChon>> taoBang() {
        Map<Khoa, List<LuaChon>> bang = new HashMap<>();
        for (KyNang kyNang : KyNang.values()) {
            for (boolean chuSoDau : new boolean[]{false, true}) {
                for (RangBuoc rangBuoc : RangBuoc.values()) {
                    List<LuaChon> dsBan = new ArrayList<>();
                    for (int d = 1; d <= 9; d++) {
                        List<Integer> cacS = new ArrayList<>();
                        for (int s = chuSoDau ? 1 : 0; s <= 9; s++) {
                            if (KyNang.khiTru(s, d) != kyNang) continue;
                            int conLai = (s - d + 10) % 10; // chữ số trên cột sau bước chính
                            if (!thoaMan(rangBuoc, conLai)) continue;
                            cacS.add(s);
                        }
                        if (!cacS.isEmpty()) {
                            dsBan.add(new LuaChon(d, cacS.stream().mapToInt(Integer::intValue).toArray()));
                        }
                    }
                    if (dsBan.isEmpty()) {
                        throw new IllegalStateException("Không có cặp (S, d) nào cho " + kyNang
                                + ", chuSoDau=" + chuSoDau + ", rangBuoc=" + rangBuoc);
                    }
                    bang.put(new Khoa(kyNang, chuSoDau, rangBuoc), List.copyOf(dsBan));
                }
            }
        }
        return Map.copyOf(bang);
    }
}

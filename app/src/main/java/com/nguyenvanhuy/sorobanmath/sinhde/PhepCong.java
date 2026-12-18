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
 * Sinh câu hỏi cộng hai số theo level kỹ năng soroban:
 *   1 – trực tiếp, 2 – bạn nhỏ, 3 – bạn lớn, 4 – bạn lớn kết hợp bạn nhỏ.
 *
 * Cam kết của class (đã có test kiểm chứng trong KiemThuPhepCong):
 *  1. Ở cột mà cả hai số đều có chữ số ("cột chung"), mọi bước chính dùng kỹ năng có level ≤ level
 *     đã chọn, và số cột dùng đúng kỹ năng của level theo MatDo:
 *       - GIOI_THIEU (mặc định): mọi cột chung.
 *       - CUNG_CO:  ít nhất một nửa số cột chung (làm tròn lên).
 *       - HOA_TRON: ít nhất một cột chung.
 *  2. Ở cột chỉ số thứ hai có chữ số (cộng vào cột trống) thì luôn là gảy trực tiếp.
 *  3. Bước nhớ 1 sang cột trái (chỉ xuất hiện ở level 3, 4):
 *       - CheDo.THUAN:    luôn gảy trực tiếp, không bao giờ nhớ dây chuyền.
 *       - CheDo.TICH_LUY: được dùng mọi kỹ năng đã học, kể cả nhớ dây chuyền.
 *  4. Chọn "bạn" (chữ số d của số thứ hai) trước, đều nhau, rồi mới chọn S,
 *     để bạn nào cũng được luyện ngang nhau.
 *  5. generateQuestion(..., uuTien): nếu đặt được, câu chứa một bạn cộng trong uuTien (xem hàm đó).
 */
public class PhepCong implements Operation {

    /** Tổng hai số 18 chữ số vẫn vừa kiểu long. */
    public static final int SO_CHU_SO_TOI_DA = 18;

    /** Một "bạn": chữ số d, kèm các chữ số S có thể đứng trên cột trước khi cộng d. */
    private record LuaChon(int d, int[] cacS) {}

    /**
     * Khóa tra bảng.
     * chuSoDau: cột này là chữ số đầu của số thứ nhất (S phải ≥ 1).
     * nhoPhaiTrucTiep: cột này sẽ nhận nhớ 1 từ cột phải và bước nhớ đó phải gảy trực tiếp.
     */
    private record Khoa(KyNang kyNang, boolean chuSoDau, boolean nhoPhaiTrucTiep) {}

    /** Bảng tra tính sẵn một lần cho cả app (4 kỹ năng × 2 × 2 = 16 danh sách). */
    private static final Map<Khoa, List<LuaChon>> BANG = taoBang();

    private final Random random;
    private final CheDo cheDo;
    private final MatDo matDo;

    public PhepCong() {
        this(new Random(), CheDo.THUAN, MatDo.GIOI_THIEU);
    }

    /** Truyền Random có seed, ví dụ new Random(42), để test luôn ra cùng một dãy câu hỏi. */
    public PhepCong(Random random, CheDo cheDo) {
        this(random, cheDo, MatDo.GIOI_THIEU);
    }

    /** matDo: bao nhiêu cột chung phải dùng kỹ năng mục tiêu (xem MatDo). */
    public PhepCong(Random random, CheDo cheDo, MatDo matDo) {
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
        return Operation.loiChung(level, soLevel(), digit1, digit2, SO_CHU_SO_TOI_DA);
    }

    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2) {
        return generateQuestion(level, digit1, digit2, Set.of());
    }

    /**
     * uuTien: các bạn cộng (HoSoHocSinh.Ban) em hay sai. Một bạn có level ≤ level đã chọn được đặt
     * vào một cột chung; nếu ở cột đó không gảy được bạn này (vì ràng buộc nhớ, chữ số đầu) thì cột
     * đó chọn như bình thường. Điểm luyện khác (bạn trừ, bẫy nhân chia) bị bỏ qua.
     */
    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2, Set<? extends DiemLuyen> uuTien) {
        batBuocHopLe(level, digit1, digit2);
        KyNang mucTieu = KyNang.tuLevel(level);

        int soCotChung = Math.min(digit1, digit2);
        boolean[] batBuoc = ChonCot.cotMucTieu(random, soCotChung, matDo.soCotMucTieu(soCotChung));
        HoSoHocSinh.Ban banUuTien = ChonCot.banUuTien(random, uuTien, false, mucTieu, matDo);
        int cotUuTien = ChonCot.cotChoBan(random, banUuTien, mucTieu, batBuoc);
        return dung(digit1, digit2, banUuTien, cotUuTien,
                viTri -> batBuoc[viTri] ? mucTieu : ChonCot.kyNangOnTap(random, mucTieu));
    }

    /**
     * Câu cộng hai số cùng cot.length chữ số, cột viTri (0 = hàng đơn vị) dùng đúng kỹ năng cot[viTri]
     * (lộ trình từng giai đoạn của level, xem question.LevelStages). Bước nhớ vẫn theo CheDo.
     * uuTien: nếu có bạn em hay sai cùng kỹ năng với một cột thì đặt bạn đó vào cột ấy.
     */
    public CauHoi generateTheoCot(KyNang[] cot, Set<? extends DiemLuyen> uuTien) {
        int n = cot.length;
        batBuocHopLe(KyNang.TRUC_TIEP.level(), n, n);
        ChonCot.UuTienCot ut = ChonCot.uuTienTheoCot(random, uuTien, false, cot);
        return dung(n, n, ut == null ? null : ut.ban(), ut == null ? -1 : ut.cot(), viTri -> cot[viTri]);
    }

    /**
     * Dựng câu từ hàng đơn vị lên. kyNangCot: kỹ năng của từng cột chung (trừ cột ưu tiên), gọi đúng
     * một lần mỗi cột theo thứ tự từ hàng đơn vị.
     */
    private CauHoi dung(int digit1, int digit2, HoSoHocSinh.Ban banUuTien, int cotUuTien,
                        IntFunction<KyNang> kyNangCot) {
        int soCot = Math.max(digit1, digit2);
        long soThuNhat = 0;
        long soThuHai = 0;
        long luyThua = 1;
        boolean nhanNho = false; // cột này nhận nhớ 1 từ cột bên phải
        // Đi từ hàng đơn vị (viTri = 0) lên, để biết cột nào sẽ nhận nhớ từ cột bên phải
        for (int viTri = 0; viTri < soCot; viTri++, luyThua *= 10) {
            boolean coSo1 = viTri < digit1;
            boolean coSo2 = viTri < digit2;
            boolean nhoPhaiTrucTiep = nhanNho && cheDo == CheDo.THUAN;
            boolean nhoRa = false;

            if (coSo1 && coSo2) {
                KyNang kyNang = viTri == cotUuTien ? banUuTien.kyNang() : kyNangCot.apply(viTri);
                List<LuaChon> dsBan = BANG.get(new Khoa(kyNang, viTri == digit1 - 1, nhoPhaiTrucTiep));
                LuaChon ban = viTri == cotUuTien ? timBan(dsBan, banUuTien.chuSo()) : null;
                if (ban == null) ban = dsBan.get(random.nextInt(dsBan.size()));  // chọn d trước
                int s = ban.cacS()[random.nextInt(ban.cacS().length)];             // rồi mới chọn S
                soThuNhat += s * luyThua;
                soThuHai += ban.d() * luyThua;
                // Bạn lớn, kết hợp: nhớ 1 sang trái. (Nhớ dây chuyền chỉ có ở TICH_LUY, nơi bước nhớ
                // không bị ràng buộc, nên không cần theo dõi.)
                nhoRa = s + ban.d() >= 10;
            } else if (coSo1) {
                soThuNhat += chonChuSo(viTri == digit1 - 1, nhoPhaiTrucTiep) * luyThua;
            } else {
                soThuHai += chonChuSo(viTri == digit2 - 1, nhoPhaiTrucTiep) * luyThua;
            }
            // Cột chỉ có một số: ở THUAN đã tránh 4 và 9 nên không nhớ tiếp
            nhanNho = nhoRa;
        }

        List<BuocGay> loiGiai = new BanTinhAo(soThuNhat).cong(soThuHai);
        return new CauHoi(soThuNhat + " + " + soThuHai, soThuNhat + soThuHai,
                List.of(soThuNhat, soThuHai), loiGiai);
    }

    private static LuaChon timBan(List<LuaChon> dsBan, int d) {
        for (LuaChon lc : dsBan) if (lc.d() == d) return lc;
        return null;
    }

    /** Chữ số cho cột chỉ có một số. Nếu bước nhớ vào cột này phải gảy trực tiếp thì tránh 4 và 9. */
    private int chonChuSo(boolean chuSoDau, boolean nhoPhaiTrucTiep) {
        int[] ungVien = IntStream.rangeClosed(chuSoDau ? 1 : 0, 9)
                .filter(c -> !nhoPhaiTrucTiep || nhanNhoTrucTiepDuoc(c))
                .toArray();
        return ungVien[random.nextInt(ungVien.length)];
    }

    /** Cột đang hiện chữ số này, nhận thêm 1: gảy trực tiếp được trừ khi là 4 (cần bạn nhỏ) hoặc 9 (nhớ tiếp). */
    private static boolean nhanNhoTrucTiepDuoc(int chuSo) {
        return chuSo != 4 && chuSo != 9;
    }

    private static Map<Khoa, List<LuaChon>> taoBang() {
        Map<Khoa, List<LuaChon>> bang = new HashMap<>();
        for (KyNang kyNang : KyNang.values()) {
            for (boolean chuSoDau : new boolean[]{false, true}) {
                for (boolean nhoPhaiTrucTiep : new boolean[]{false, true}) {
                    List<LuaChon> dsBan = new ArrayList<>();
                    for (int d = 1; d <= 9; d++) {
                        List<Integer> cacS = new ArrayList<>();
                        for (int s = chuSoDau ? 1 : 0; s <= 9; s++) {
                            if (KyNang.khiCong(s, d) != kyNang) continue;
                            if (nhoPhaiTrucTiep && !nhanNhoTrucTiepDuoc((s + d) % 10)) continue;
                            cacS.add(s);
                        }
                        if (!cacS.isEmpty()) {
                            dsBan.add(new LuaChon(d, cacS.stream().mapToInt(Integer::intValue).toArray()));
                        }
                    }
                    if (dsBan.isEmpty()) {
                        throw new IllegalStateException("Không có cặp (S, d) nào cho " + kyNang
                                + ", chuSoDau=" + chuSoDau + ", nhoPhaiTrucTiep=" + nhoPhaiTrucTiep);
                    }
                    bang.put(new Khoa(kyNang, chuSoDau, nhoPhaiTrucTiep), List.copyOf(dsBan));
                }
            }
        }
        return Map.copyOf(bang);
    }
}

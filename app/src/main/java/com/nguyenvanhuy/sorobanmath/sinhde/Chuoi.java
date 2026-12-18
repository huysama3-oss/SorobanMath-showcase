package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Sinh câu hỏi tính chuỗi (nhiều số cộng/trừ liên tiếp) theo level kỹ năng soroban:
 *   1 – trực tiếp, 2 – bạn nhỏ, 3 – bạn lớn, 4 – bạn lớn kết hợp bạn nhỏ.
 *
 * Khác với PhepCong và PhepTru, ở chuỗi thì chữ số S trên mỗi cột là trạng thái bàn tính
 * sau tất cả các số trước đó. Vì vậy mỗi số tiếp theo được dựng dựa trên BanTinhAo.
 *
 * Cách dùng:
 *   - Constructor: soSoHang (tổng số dòng, kể cả số đầu), coPhepTru (có trộn phép trừ không).
 *   - generateQuestion(level, digit1, digit2):
 *       digit1 = số chữ số của số đầu tiên, digit2 = số chữ số của mỗi số sau.
 *
 * Cam kết của class (đã có test kiểm chứng trong KiemThuChuoi):
 *  1. Mọi bước gảy chính dùng kỹ năng có level ≤ level đã chọn.
 *  2. Mỗi câu có ít nhất một bước dùng đúng kỹ năng của level. Ở mỗi cột, nếu dùng được
 *     kỹ năng này thì bộ sinh ưu tiên chọn nó, và bù cho các bạn hiếm gặp
 *     (xem UU_TIEN_MUC_TIEU và CAN_BANG_BAN).
 *  3. Bước nhớ/mượn sang cột trái (chỉ có ở level 3, 4):
 *       - CheDo.THUAN:    luôn gảy trực tiếp, không bao giờ nhớ/mượn dây chuyền.
 *       - CheDo.TICH_LUY: được dùng mọi kỹ năng đã học, kể cả nhớ/mượn dây chuyền.
 *  4. Tổng tạm thời sau mỗi số không bao giờ âm.
 *  5. soHang: số âm nghĩa là trừ; dapAn = tổng các số hạng.
 *  6. generateQuestion(..., uuTien): nếu tạo được, câu chứa ít nhất một bạn trong uuTien.
 *
 * Lưu ý: ở level 1, 2 không có nhớ, nên nếu chỉ có phép cộng thì mỗi cột không thể vượt quá 9.
 * Chuỗi quá dài khi đó không tạo được và generateQuestion sẽ báo IllegalStateException.
 */
public class Chuoi implements Operation {

    public static final int SO_CHU_SO_TOI_DA = 15;
    public static final int SO_SO_HANG_TOI_DA = 100;

    /**
     * Ở mỗi cột, nếu có chữ số dùng được kỹ năng mục tiêu thì với xác suất này sẽ chọn trong
     * nhóm đó; còn lại chọn đều trong mọi chữ số hợp lệ. Tăng lên để luyện kỹ năng mới dày hơn.
     */
    private static final double UU_TIEN_MUC_TIEU = 0.85;

    /**
     * Mức cân bằng giữa các bạn: 0 = không cân bằng (nhiều bước mục tiêu nhất, nhưng bạn "dễ gặp"
     * như ±9 bạn lớn lấn át), 1 = cân bằng tối đa (bạn đều hơn, nhưng ít bước mục tiêu hơn).
     */
    private static final double CAN_BANG_BAN = 0.5;

    /**
     * Khi có bạn ưu tiên (điểm em hay sai): ở cột gảy được bạn đó thì chọn nó với xác suất này.
     * Không để 1, để câu vẫn còn ngẫu nhiên và không bị bạn yếu chiếm hết.
     */
    private static final double UU_TIEN_DIEM_YEU = 0.7;

    /** Số lần thử tạo câu có bạn ưu tiên trước khi chuyển sang tạo câu bình thường. */
    private static final int SO_LAN_THU_UU_TIEN = 200;

    /** Số lần thử dựng một số với cùng một dấu trước khi đổi dấu. */
    private static final int SO_LAN_THU_MOI_DAU = 10;

    /** Số lần tạo lại cả câu trước khi kết luận là không tạo được. */
    private static final int SO_LAN_THU_CA_CAU = 1000;

    private final int soSoHang;
    private final boolean coPhepTru;
    private final Random random;
    private final CheDo cheDo;

    public Chuoi(int soSoHang, boolean coPhepTru) {
        this(soSoHang, coPhepTru, new Random(), CheDo.THUAN);
    }

    /** Truyền Random có seed, ví dụ new Random(42), để test luôn ra cùng một dãy câu hỏi. */
    public Chuoi(int soSoHang, boolean coPhepTru, Random random, CheDo cheDo) {
        if (soSoHang < 2 || soSoHang > SO_SO_HANG_TOI_DA) {
            throw new IllegalArgumentException(
                    "soSoHang phải từ 2 đến " + SO_SO_HANG_TOI_DA + ", nhận được: " + soSoHang);
        }
        this.soSoHang = soSoHang;
        this.coPhepTru = coPhepTru;
        this.random = Objects.requireNonNull(random);
        this.cheDo = Objects.requireNonNull(cheDo);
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
     * uuTien: các bạn (HoSoHocSinh.Ban) em hay sai. Các bạn có level ≤ level đã chọn (và là bạn trừ
     * thì chỉ khi chuỗi có phép trừ) được ưu tiên chọn ở mọi cột gảy được chúng, và câu phải chứa
     * ít nhất một bạn như vậy. Nếu sau SO_LAN_THU_UU_TIEN lần vẫn không tạo được thì trả về câu
     * bình thường. Điểm luyện khác bị bỏ qua.
     */
    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2, Set<? extends DiemLuyen> uuTien) {
        batBuocHopLe(level, digit1, digit2);
        KyNang mucTieu = KyNang.tuLevel(level);

        KyNang[] mucTieuCot = new KyNang[SO_CHU_SO_TOI_DA];
        Arrays.fill(mucTieuCot, mucTieu);
        CauHoi cauHoi = thuNhieuLan(mucTieuCot, false, digit1, digit2, locUuTien(uuTien, mucTieu));
        if (cauHoi != null) return cauHoi;
        String goiY = (!coPhepTru && level <= 2)
                ? " Ở level 1, 2 mà chỉ có phép cộng thì không có nhớ, nên mỗi cột không thể vượt quá 9:"
                  + " hãy bật phép trừ hoặc giảm số số hạng."
                : "";
        throw new IllegalStateException("Không tạo được chuỗi " + soSoHang + " số ở level " + level
                + " (số đầu " + digit1 + " chữ số, các số sau " + digit2 + " chữ số)." + goiY);
    }

    /**
     * Chuỗi mọi số có cot.length chữ số, theo kỹ năng từng cột (lộ trình từng giai đoạn của level, xem
     * question.LevelStages): cột viTri (0 = hàng đơn vị) chỉ dùng kỹ năng có level ≤ cot[viTri], và có
     * ít nhất một bước dùng đúng cot[viTri]. Bước nhớ/mượn vẫn theo CheDo.
     * uuTien: như generateQuestion, với các bạn có level ≤ kỹ năng cao nhất trong cot.
     */
    public CauHoi generateTheoCot(KyNang[] cot, Set<? extends DiemLuyen> uuTien) {
        int n = cot.length;
        batBuocHopLe(KyNang.TRUC_TIEP.level(), n, n);
        CauHoi cauHoi = thuNhieuLan(cot, true, n, n, locUuTien(uuTien, Collections.max(Arrays.asList(cot))));
        if (cauHoi != null) return cauHoi;
        throw new IllegalStateException("Không tạo được chuỗi " + soSoHang + " số theo cột " + Arrays.toString(cot));
    }

    private Set<HoSoHocSinh.Ban> locUuTien(Set<? extends DiemLuyen> uuTien, KyNang caoNhat) {
        Set<HoSoHocSinh.Ban> banUuTien = new HashSet<>();
        for (DiemLuyen diem : uuTien) {
            if (diem instanceof HoSoHocSinh.Ban ban && ban.kyNang().level() <= caoNhat.level()
                    && (coPhepTru || !ban.laTru())) {
                banUuTien.add(ban);
            }
        }
        return banUuTien;
    }

    /** Thử tạo câu có bạn ưu tiên trước, rồi câu bình thường; vẫn không được thì trả về null. */
    private CauHoi thuNhieuLan(KyNang[] mucTieuCot, boolean moiCot, int digit1, int digit2,
                               Set<HoSoHocSinh.Ban> banUuTien) {
        if (!banUuTien.isEmpty()) {
            for (int lan = 0; lan < SO_LAN_THU_UU_TIEN; lan++) {
                CauHoi cauHoi = thuTaoCauHoi(mucTieuCot, moiCot, digit1, digit2, banUuTien);
                if (cauHoi != null) return cauHoi;
            }
        }
        for (int lan = 0; lan < SO_LAN_THU_CA_CAU; lan++) {
            CauHoi cauHoi = thuTaoCauHoi(mucTieuCot, moiCot, digit1, digit2, Set.of());
            if (cauHoi != null) return cauHoi;
        }
        return null;
    }

    /**
     * Thử tạo một câu. mucTieuCot[viTri]: kỹ năng mục tiêu (cũng là kỹ năng cao nhất) của cột viTri.
     * moiCot: mỗi cột phải có bước dùng đúng mục tiêu của cột đó; false thì cả câu chỉ cần một bước
     * (mọi cột cùng mục tiêu). Trả về null nếu đi vào ngõ cụt (hoặc không chứa bạn nào trong
     * banUuTien khi có ưu tiên), để tạo lại từ đầu.
     */
    private CauHoi thuTaoCauHoi(KyNang[] mucTieuCot, boolean moiCot, int digit1, int digit2,
                                Set<HoSoHocSinh.Ban> banUuTien) {
        long soDau = soNgauNhien(digit1);
        BanTinhAo banTinh = new BanTinhAo(soDau);
        List<Long> soHang = new ArrayList<>(List.of(soDau));
        List<BuocGay> loiGiai = new ArrayList<>();
        StringBuilder deBai = new StringBuilder().append(soDau);

        for (int i = 1; i < soSoHang; i++) {
            Long so = taoSoTiepTheo(banTinh, mucTieuCot, digit2, banUuTien);
            if (so == null) return null;
            List<BuocGay> buoc = so >= 0 ? banTinh.cong(so) : banTinh.tru(-so);
            kiemTraBuoc(buoc, mucTieuCot);
            loiGiai.addAll(buoc);
            soHang.add(so);
            deBai.append(so >= 0 ? " + " : " - ").append(Math.abs(so));
        }

        if (moiCot) {
            for (int cot = 0; cot < digit2; cot++) {
                final int c = cot;
                if (loiGiai.stream().noneMatch(b -> !b.laNhoMuon() && b.cot() == c && b.kyNang() == mucTieuCot[c])) {
                    return null;
                }
            }
        } else if (loiGiai.stream().noneMatch(b -> !b.laNhoMuon() && b.kyNang() == mucTieuCot[0])) {
            return null;
        }
        if (!banUuTien.isEmpty() && loiGiai.stream().noneMatch(b -> !b.laNhoMuon()
                && banUuTien.contains(new HoSoHocSinh.Ban(b.laTru(), b.kyNang(), b.chuSo())))) {
            return null;
        }
        return new CauHoi(deBai.toString(), banTinh.giaTri(), soHang, loiGiai);
    }

    /** Chọn dấu ngẫu nhiên rồi dựng số; nếu dấu đó đi vào ngõ cụt thì thử dấu còn lại. Âm = trừ. */
    private Long taoSoTiepTheo(BanTinhAo banTinh, KyNang[] mucTieu, int soChuSo, Set<HoSoHocSinh.Ban> banUuTien) {
        List<Boolean> cacDau = new ArrayList<>(List.of(false));
        if (coPhepTru) {
            cacDau.add(true);
            if (random.nextBoolean()) Collections.reverse(cacDau);
        }
        for (boolean laTru : cacDau) {
            for (int lan = 0; lan < SO_LAN_THU_MOI_DAU; lan++) {
                long so = dungSo(banTinh, mucTieu, soChuSo, laTru, banUuTien);
                if (so >= 0) return laTru ? -so : so;
            }
        }
        return null;
    }

    /**
     * Dựng một số có soChuSo chữ số để cộng (hoặc trừ) vào bàn tính, đi từ hàng đơn vị lên,
     * sao cho mọi bước gảy đúng level của cột (mucTieuCot) và chế độ. Trả về -1 nếu đi vào ngõ cụt.
     */
    private long dungSo(BanTinhAo banTinh, KyNang[] mucTieuCot, int soChuSo, boolean laTru,
                        Set<HoSoHocSinh.Ban> banUuTien) {
        boolean cotTrenNhanDuoc = cotTrenNhanDuoc(banTinh, soChuSo, laTru);
        List<Integer> dsMucTieu = new ArrayList<>();
        List<Integer> dsTatCa = new ArrayList<>();
        List<Integer> dsUuTien = new ArrayList<>();
        long so = 0;
        long luyThua = 1;
        boolean phuVao = false; // cột này sẽ nhận nhớ/mượn từ cột bên phải

        for (int viTri = 0; viTri < soChuSo; viTri++, luyThua *= 10) {
            KyNang mucTieu = mucTieuCot[viTri];
            int s = banTinh.chuSoTai(viTri);
            boolean cotCaoNhat = viTri == soChuSo - 1;
            dsMucTieu.clear();
            dsTatCa.clear();
            dsUuTien.clear();

            for (int d = cotCaoNhat ? 1 : 0; d <= 9; d++) {
                KyNang kyNang = null; // d = 0: cột này không phải gảy
                if (d > 0) {
                    kyNang = laTru ? KyNang.khiTru(s, d) : KyNang.khiCong(s, d);
                    if (kyNang.level() > mucTieu.level()) continue;
                }
                int conLai = laTru ? (s - d + 10) % 10 : (s + d) % 10;
                if (phuVao && cheDo == CheDo.THUAN && !buocPhuTrucTiep(conLai, laTru)) continue;
                if (cotCaoNhat && phuRa(s, d, laTru, phuVao) && !cotTrenNhanDuoc) continue;

                dsTatCa.add(d);
                if (kyNang == mucTieu) dsMucTieu.add(d);
                if (d > 0 && banUuTien.contains(new HoSoHocSinh.Ban(laTru, kyNang, d))) dsUuTien.add(d);
            }

            int d = -1;
            if (!dsUuTien.isEmpty() && random.nextDouble() < UU_TIEN_DIEM_YEU) {
                d = dsUuTien.get(random.nextInt(dsUuTien.size()));
            } else if (!dsMucTieu.isEmpty() && random.nextDouble() < UU_TIEN_MUC_TIEU) {
                if (mucTieu == KyNang.TRUC_TIEP) {
                    // Level 1 không có "bạn" để cân bằng: chọn đều, tránh dồn về số lớn làm cột nhanh chạm 9
                    d = dsMucTieu.get(random.nextInt(dsMucTieu.size()));
                } else {
                    int ungVien = chonBanCanBang(dsMucTieu, mucTieu, laTru);
                    if (random.nextDouble() < tiLeNhanBan(ungVien, mucTieu, laTru)) d = ungVien;
                }
            }
            if (d < 0) {
                if (dsTatCa.isEmpty()) return -1;
                d = dsTatCa.get(random.nextInt(dsTatCa.size()));
            }
            so += d * luyThua;
            phuVao = phuRa(s, d, laTru, phuVao);
        }
        return so;
    }

    /**
     * Chọn một "bạn" d trong nhóm dùng kỹ năng mục tiêu. Có bạn chỉ dùng được với rất ít chữ số S
     * (ví dụ +1 bạn lớn chỉ khi cột đang 9), nên mỗi bạn được bù trọng số 1 / (số chữ số S dùng được),
     * để các bạn được luyện đều hơn thay vì bạn "dễ gặp" lấn át.
     */
    private int chonBanCanBang(List<Integer> ds, KyNang kyNang, boolean laTru) {
        int[] soCach = SO_CACH[laTru ? 1 : 0][kyNang.ordinal()];
        double tong = 0;
        for (int d : ds) tong += 1.0 / soCach[d];
        double r = random.nextDouble() * tong;
        for (int d : ds) {
            r -= 1.0 / soCach[d];
            if (r < 0) return d;
        }
        return ds.get(ds.size() - 1);
    }

    /**
     * Bạn "dễ gặp" (dùng được với nhiều chữ số S) thì đôi khi bỏ qua cơ hội dùng nó,
     * nhường chỗ cho bạn hiếm. Bạn hiếm nhất luôn được nhận.
     */
    private double tiLeNhanBan(int d, KyNang kyNang, boolean laTru) {
        int[] soCach = SO_CACH[laTru ? 1 : 0][kyNang.ordinal()];
        int itNhat = Integer.MAX_VALUE;
        for (int x = 1; x <= 9; x++) {
            if (soCach[x] > 0) itNhat = Math.min(itNhat, soCach[x]);
        }
        return Math.pow((double) itNhat / soCach[d], CAN_BANG_BAN);
    }

    /** SO_CACH[0 = cộng, 1 = trừ][kỹ năng][d] = số chữ số s (0–9) mà gảy d vào s dùng đúng kỹ năng đó. */
    private static final int[][][] SO_CACH = demSoCach();

    private static int[][][] demSoCach() {
        int[][][] dem = new int[2][KyNang.values().length][10];
        for (int s = 0; s <= 9; s++) {
            for (int d = 1; d <= 9; d++) {
                dem[0][KyNang.khiCong(s, d).ordinal()][d]++;
                dem[1][KyNang.khiTru(s, d).ordinal()][d]++;
            }
        }
        return dem;
    }

    /**
     * Gảy chữ số d vào cột đang hiện s (rồi nhận nhớ/mượn từ cột phải nếu có):
     * cột này có đẩy nhớ/mượn sang cột trái không.
     */
    private static boolean phuRa(int s, int d, boolean laTru, boolean phuVao) {
        if (laTru) {
            if (s < d) return true;          // bạn lớn / kết hợp: mượn 1 ở cột trái
            return phuVao && s - d == 0;     // đang 0 mà bị mượn → mượn dây chuyền
        }
        if (s + d >= 10) return true;        // bạn lớn / kết hợp: nhớ 1 sang cột trái
        return phuVao && s + d == 9;         // đang 9 mà nhận nhớ → nhớ dây chuyền
    }

    /** Cột ngay trên số đang dựng có nhận được nhớ/mượn từ cột cao nhất của số đó không. */
    private boolean cotTrenNhanDuoc(BanTinhAo banTinh, int soChuSo, boolean laTru) {
        if (cheDo == CheDo.THUAN) {
            return buocPhuTrucTiep(banTinh.chuSoTai(soChuSo), laTru);
        }
        // TICH_LUY: được nhớ/mượn dây chuyền, miễn là dừng lại được trong bàn tính
        int dayChuyen = laTru ? 0 : 9;
        for (int viTri = soChuSo; viTri < BanTinhAo.SO_COT; viTri++) {
            if (banTinh.chuSoTai(viTri) != dayChuyen) return true;
        }
        return false; // trừ: phía trên toàn số 0 → kết quả sẽ âm
    }

    /** Nhớ 1 vào cột đang 4 hoặc 9, hay bị mượn 1 ở cột đang 0 hoặc 5, đều không gảy trực tiếp được. */
    private static boolean buocPhuTrucTiep(int chuSo, boolean laTru) {
        return laTru ? (chuSo != 0 && chuSo != 5) : (chuSo != 4 && chuSo != 9);
    }

    /** Phòng lỗi lập trình: mọi bước phải đúng cam kết, nếu không thì báo ngay. */
    private void kiemTraBuoc(List<BuocGay> buoc, KyNang[] mucTieuCot) {
        for (BuocGay b : buoc) {
            boolean hopLe = b.laNhoMuon()
                    ? (cheDo == CheDo.TICH_LUY || b.kyNang() == KyNang.TRUC_TIEP)
                    : b.cot() < mucTieuCot.length && b.kyNang().level() <= mucTieuCot[b.cot()].level();
            if (!hopLe) throw new IllegalStateException("Lỗi nội bộ của Chuoi, bước không hợp lệ: " + b);
        }
    }

    private long soNgauNhien(int soChuSo) {
        long so = 1 + random.nextInt(9);
        for (int i = 1; i < soChuSo; i++) so = so * 10 + random.nextInt(10);
        return so;
    }
}

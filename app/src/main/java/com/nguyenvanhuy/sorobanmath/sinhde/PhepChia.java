package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Sinh câu hỏi chia theo level bẫy. digit1 = số chữ số của số bị chia, digit2 = số chữ số của số chia,
 * nên level và độ dài độc lập với nhau, giống cộng trừ và nhân.
 *
 *   Level 1 – thương không có số 0, mọi chữ số thương nhẩm đúng ngay (được có số dư tạm).
 *   Level 2 – thương có chữ số 0, mọi chữ số thương nhẩm đúng ngay.
 *   Level 3 – có bước phải sửa thương, mỗi lần sửa đúng 1 đơn vị (số chia từ 2 chữ số).
 *   Level 4 – có bước phải sửa thương từ 2 đơn vị trở lên (số chia từ 2 chữ số).
 *
 * Có dư (coDu, chọn lúc tạo đối tượng): mọi level đều thêm một số dư từ 1 tới số chia − 1, ví dụ phiếu in
 * "chia có dư". Mặc định chia hết (app chỉ có một ô nhập đáp án là thương).
 *
 * "Nhẩm đúng ngay" hay "phải sửa" được tính bằng cách mô phỏng đúng cách học sinh nhẩm thương
 * (CachUocThuong), nên cùng một câu có thể là level 1 với cách này mà level 3 với cách kia.
 *
 * Lộ trình trong tài liệu phân level được dựng bằng BoDe, ví dụ:
 *   chia 1 chữ số, thương không 0   → level 1, số chia 1 chữ số
 *   chia 1 chữ số, thương có 0      → level 2, số chia 1 chữ số
 *   chia 2 chữ số, thương chuẩn     → level 1, số chia 2 chữ số
 *   chia 2 chữ số, phải sửa thương  → level 3 (và 4), số chia 2 chữ số
 *   chia 3 chữ số, có dư            → coDu = true, số chia 3 chữ số
 *
 * Thương luôn ≥ 2 (câu không quá dễ). soHang = [số bị chia, số chia]; dapAn = thương; soDu = số dư.
 * Cam kết của class đã có test kiểm chứng trong KiemThuPhepChia.
 */
public class PhepChia implements Operation {

    /** Cách học sinh nhẩm thương khi số chia có từ 2 chữ số. */
    public enum CachUocThuong {
        /** Chỉ nhìn chữ số đầu của số chia (29 → 2). Thường ước thừa, phải bớt thương. */
        CHU_SO_DAU,
        /**
         * Làm tròn số chia theo chữ số thứ hai (29 → 30, 132 → 100). Khi làm tròn lên thì
         * thường ước thiếu, phải thêm thương; khi chữ số thứ hai < 5 thì giống CHU_SO_DAU.
         */
        LAM_TRON
    }

    public static final int SO_CHU_SO_TOI_DA = 18;

    /** Số lần thử sinh câu trước khi kết luận cấu hình này không tạo được. */
    private static final int SO_LAN_THU = 5000;

    private final Random random;
    private final CachUocThuong cachUoc;
    private final boolean coDu;

    public PhepChia() {
        this(new Random(), CachUocThuong.CHU_SO_DAU, false);
    }

    /** Truyền Random có seed, ví dụ new Random(42), để test luôn ra cùng một dãy câu hỏi. Chia hết. */
    public PhepChia(Random random, CachUocThuong cachUoc) {
        this(random, cachUoc, false);
    }

    /** coDu: mọi câu đều có số dư (1 … số chia − 1). */
    public PhepChia(Random random, CachUocThuong cachUoc, boolean coDu) {
        this.random = Objects.requireNonNull(random);
        this.cachUoc = Objects.requireNonNull(cachUoc);
        this.coDu = coDu;
    }

    public CachUocThuong cachUoc() {
        return cachUoc;
    }

    public boolean coDu() {
        return coDu;
    }

    private static final String[] TEN_LEVEL = {
        "Nhẩm thương đúng ngay", "Thương có số 0", "Sửa thương 1 đơn vị", "Sửa thương từ 2 đơn vị"
    };

    @Override
    public int soLevel() {
        return TEN_LEVEL.length;
    }

    @Override
    public String tenLevel(int level) {
        if (level < 1 || level > soLevel()) throw new IllegalArgumentException("Level phép chia phải từ 1 đến 4: " + level);
        return TEN_LEVEL[level - 1];
    }

    @Override
    public String loiCauHinh(int level, int digit1, int digit2) {
        String loi = Operation.loiChung(level, soLevel(), digit1, digit2, SO_CHU_SO_TOI_DA);
        if (loi != null) return "Phép chia: " + loi;
        if (digit2 > digit1) {
            return "Số chia (" + digit2 + " chữ số) không được nhiều chữ số hơn số bị chia (" + digit1 + " chữ số)";
        }
        if ((level == 3 || level == 4) && digit2 == 1) {
            return "Chia cho số 1 chữ số thì luôn nhẩm đúng thương ngay, nên level " + level
                    + " cần số chia từ 2 chữ số";
        }
        if (level == 2 && digit1 == digit2) {
            return "Level 2 cần thương từ 2 chữ số, nên số bị chia phải nhiều hơn số chia ít nhất 1 chữ số";
        }
        return null;
    }

    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2) {
        batBuocHopLe(level, digit1, digit2);

        long nhoNhat = luyThua10(digit1 - 1);
        long lonNhat = luyThua10(digit1) - 1;
        for (int lan = 0; lan < SO_LAN_THU; lan++) {
            long soChia = digit2 == 1 ? 2 + random.nextInt(8) : ngauNhien(luyThua10(digit2 - 1), luyThua10(digit2) - 1);
            long thuongNhoNhat = Math.max(2, (nhoNhat + soChia - 1) / soChia);
            long thuongLonNhat = lonNhat / soChia;
            if (thuongNhoNhat > thuongLonNhat) continue;

            long thuong = ngauNhien(thuongNhoNhat, thuongLonNhat);
            long du = 0;
            if (coDu) {
                long duLonNhat = Math.min(soChia - 1, lonNhat - thuong * soChia);
                if (duLonNhat < 1) continue;
                du = ngauNhien(1, duLonNhat);
            }
            long soBiChia = thuong * soChia + du;

            List<BuocTinh> buoc = giai(soBiChia, soChia, cachUoc);
            if (dungLevel(level, buoc)) {
                return new CauHoi(soBiChia + " : " + soChia, thuong, du,
                        List.of(soBiChia, soChia), List.of(), buoc);
            }
        }
        throw new IllegalStateException("Không tạo được phép chia level " + level + " với số bị chia " + digit1
                + " chữ số và số chia " + digit2 + " chữ số (cách nhẩm " + cachUoc + ")");
    }

    // ---------- Xếp loại không phụ thuộc cách nhẩm (app dùng) ----------
    //
    // Mỗi bước nhẩm một chữ số thương được xét bằng cả hai cách (chữ số đầu, làm tròn):
    //   - "chắc chắn đúng": cả hai cách đều nhẩm đúng ngay;
    //   - "chắc chắn sửa":  cả hai cách đều phải sửa thương;
    //   - "tùy cách":       một cách đúng, một cách sai (em phải tự chọn cách nhẩm hợp số chia).
    // Câu dễ chỉ gồm bước chắc chắn đúng, câu sửa thương phải có bước chắc chắn sửa, nên level nào cũng
    // đúng tên với mọi em, dù em học cách nhẩm nào. Số chia 1 chữ số dùng bảng chia, luôn đúng ngay.

    /** Loại câu chia, không phụ thuộc cách nhẩm. */
    public enum LoaiCau {
        /** Mọi bước chắc chắn đúng, thương không có số 0. */
        DUNG_NGAY_KHONG_0,
        /** Mọi bước chắc chắn đúng, thương có đúng một chữ số 0. */
        MOT_SO_0,
        /** Mọi bước chắc chắn đúng, thương có số 0. */
        CO_SO_0,
        /** Mọi bước chắc chắn đúng, thương có hay không có số 0 đều được. */
        DUNG_NGAY,
        /** Đúng một bước chắc chắn sửa (1 đơn vị), các bước còn lại chắc chắn đúng. */
        MOT_BUOC_SUA_1,
        /** Có bước chắc chắn sửa, mọi bước như vậy chỉ sửa 1 đơn vị (bước tùy cách thì được). */
        SUA_1,
        /** Có bước chắc chắn sửa mà ít nhất một cách phải sửa từ 2 đơn vị. */
        SUA_NHIEU
    }

    /** Loại câu ứng với kỹ năng 1–4 của Tùy chỉnh (cùng tên level với generateQuestion). */
    public static LoaiCau loaiTheoLevel(int level) {
        return switch (level) {
            case 1 -> LoaiCau.DUNG_NGAY_KHONG_0;
            case 2 -> LoaiCau.CO_SO_0;
            case 3 -> LoaiCau.SUA_1;
            case 4 -> LoaiCau.SUA_NHIEU;
            default -> throw new IllegalArgumentException("Level phép chia phải từ 1 đến 4: " + level);
        };
    }

    /** Đếm các loại bước của một câu (không kể bước "còn dư" cuối). */
    record PhanLoai(int soBuoc0, int soBuocTuyCach, int soBuocSua, boolean suaNhieu) {}

    /** Xếp loại các bước bằng cả hai cách nhẩm, không dựng lời giải (nhanh, dùng khi chọn câu). */
    static PhanLoai phanLoai(long soBiChia, long soChia) {
        String chuSo = Long.toString(soBiChia);
        int k = Long.toString(soChia).length();
        long r = 0;
        boolean daBatDau = false;
        int so0 = 0, tuyCach = 0, sua = 0;
        boolean suaNhieu = false;
        for (int i = 0; i < chuSo.length(); i++) {
            r = r * 10 + (chuSo.charAt(i) - '0');
            if (!daBatDau && r < soChia) continue;
            daBatDau = true;
            long q = r / soChia;
            if (q == 0) {
                so0++;
            } else {
                long saiA = Math.abs(uocThuong(r, soChia, k, CachUocThuong.CHU_SO_DAU) - q);
                long saiB = Math.abs(uocThuong(r, soChia, k, CachUocThuong.LAM_TRON) - q);
                if (saiA > 0 && saiB > 0) {
                    sua++;
                    if (saiA >= 2 || saiB >= 2) suaNhieu = true;
                } else if (saiA > 0 || saiB > 0) {
                    tuyCach++;
                }
            }
            r -= q * soChia;
        }
        return new PhanLoai(so0, tuyCach, sua, suaNhieu);
    }

    static boolean thuocLoai(LoaiCau loai, PhanLoai p) {
        boolean chacDung = p.soBuocTuyCach() == 0 && p.soBuocSua() == 0;
        return switch (loai) {
            case DUNG_NGAY_KHONG_0 -> chacDung && p.soBuoc0() == 0;
            case MOT_SO_0 -> chacDung && p.soBuoc0() == 1;
            case CO_SO_0 -> chacDung && p.soBuoc0() > 0;
            case DUNG_NGAY -> chacDung;
            case MOT_BUOC_SUA_1 -> p.soBuocSua() == 1 && !p.suaNhieu() && p.soBuocTuyCach() == 0;
            case SUA_1 -> p.soBuocSua() > 0 && !p.suaNhieu();
            case SUA_NHIEU -> p.suaNhieu();
        };
    }

    /** Câu số bị chia : số chia có thuộc loại này không. */
    public static boolean thuocLoai(LoaiCau loai, long soBiChia, long soChia) {
        return thuocLoai(loai, phanLoai(soBiChia, soChia));
    }

    /** Số lần thử thương cho một số chia, trước khi đổi sang số chia khác. */
    private static final int SO_LAN_THU_MOI_SO_CHIA = 200;
    /** Số lần đổi số chia trước khi kết luận loại câu này không tạo được với số chữ số đã cho. */
    private static final int SO_LAN_THU_SO_CHIA = 3000;

    /**
     * Sinh câu chia thuộc loại này, số bị chia digit1 chữ số, số chia digit2 chữ số. Có dư (coDu) thì thêm
     * số dư như generateQuestion. Lời giải ghi cả hai cách nhẩm ở bước mà hai cách khác nhau (giaiCaHaiCach).
     *
     * Số chia được chọn đều nhau (cố định một số chia, thử tối đa SO_LAN_THU_MOI_SO_CHIA thương rồi mới
     * đổi), để số chia nào dễ lọt bộ lọc cũng không ra nhiều hơn số khác; thương chọn đều trong khoảng
     * hợp lệ. Số chia lớn chỉ đi với thương nhỏ nên thương nhỏ hay gặp hơn: chặn đáp án trùng trong ván là
     * việc của màn chơi (PlayFragment), vì chọn thương trước lại dồn về số chia nhỏ.
     */
    public CauHoi generateTheoLoai(LoaiCau loai, int digit1, int digit2) {
        String loi = loiCauHinh(levelTuongUng(loai), digit1, digit2);
        if (loi != null) throw new IllegalArgumentException(loi);
        long nhoNhat = luyThua10(digit1 - 1);
        long lonNhat = luyThua10(digit1) - 1;
        long soChiaNhoNhat = digit2 == 1 ? 2 : luyThua10(digit2 - 1);
        long soChiaLonNhat = digit2 == 1 ? 9 : luyThua10(digit2) - 1;
        for (int lan = 0; lan < SO_LAN_THU_SO_CHIA; lan++) {
            long soChia = ngauNhien(soChiaNhoNhat, soChiaLonNhat);
            long thuongNhoNhat = Math.max(2, (nhoNhat + soChia - 1) / soChia);
            long thuongLonNhat = lonNhat / soChia;
            if (thuongNhoNhat > thuongLonNhat) continue;
            for (int thu = 0; thu < SO_LAN_THU_MOI_SO_CHIA; thu++) {
                long thuong = ngauNhien(thuongNhoNhat, thuongLonNhat);
                long du = 0;
                if (coDu) {
                    long duLonNhat = Math.min(soChia - 1, lonNhat - thuong * soChia);
                    if (duLonNhat < 1) continue;
                    du = ngauNhien(1, duLonNhat);
                }
                long soBiChia = thuong * soChia + du;
                if (thuocLoai(loai, soBiChia, soChia)) {
                    return new CauHoi(soBiChia + " : " + soChia, thuong, du,
                            List.of(soBiChia, soChia), List.of(), giaiCaHaiCach(soBiChia, soChia));
                }
            }
        }
        throw new IllegalStateException("Không tạo được phép chia " + loai + " với số bị chia " + digit1
                + " chữ số và số chia " + digit2 + " chữ số");
    }

    /** Level (generateQuestion) có cùng điều kiện cấu hình: có số 0 cần thương từ 2 chữ số, sửa cần số chia từ 2 chữ số. */
    private static int levelTuongUng(LoaiCau loai) {
        return switch (loai) {
            case DUNG_NGAY_KHONG_0, DUNG_NGAY -> 1;
            case MOT_SO_0, CO_SO_0 -> 2;
            default -> 3;
        };
    }

    /**
     * Lời giải không phụ thuộc cách nhẩm: bước mà hai cách như nhau giữ nguyên; bước khác nhau ghi cả hai
     * cách. Bẫy: bước cả hai cách đều sửa gộp bẫy của cả hai; bước tùy cách lấy bẫy của cách đúng ngay
     * (em biết chọn cách nhẩm thì không phải sửa).
     */
    public static List<BuocTinh> giaiCaHaiCach(long soBiChia, long soChia) {
        List<BuocTinh> a = giai(soBiChia, soChia, CachUocThuong.CHU_SO_DAU);
        List<BuocTinh> b = giai(soBiChia, soChia, CachUocThuong.LAM_TRON);
        List<BuocTinh> ketQua = new ArrayList<>();
        for (int i = 0; i < a.size(); i++) {
            BuocTinh x = a.get(i), y = b.get(i);
            if (x.moTa().equals(y.moTa())) {
                ketQua.add(x);
                continue;
            }
            String moTa = "Nhìn chữ số đầu: " + x.moTa() + " | Làm tròn: " + y.moTa();
            boolean xDung = x.cacBay().contains(Bay.THUONG_DUNG_NGAY);
            boolean yDung = y.cacBay().contains(Bay.THUONG_DUNG_NGAY);
            Set<Bay> bay = EnumSet.noneOf(Bay.class);
            if (xDung) bay.addAll(x.cacBay());
            if (yDung) bay.addAll(y.cacBay());
            if (!xDung && !yDung) {
                bay.addAll(x.cacBay());
                bay.addAll(y.cacBay());
            }
            ketQua.add(new BuocTinh(moTa, bay));
        }
        return ketQua;
    }

    /**
     * Lời giải từng bước: mỗi chữ số của thương là một bước, mô phỏng đúng cách nhẩm thương đã chọn.
     * Nếu còn dư thì thêm một bước cuối "còn dư ...".
     */
    public static List<BuocTinh> giai(long soBiChia, long soChia, CachUocThuong cachUoc) {
        if (soChia < 1 || soBiChia < soChia) {
            throw new IllegalArgumentException("Cần số bị chia ≥ số chia ≥ 1, nhận được " + soBiChia + " : " + soChia);
        }
        String chuSo = Long.toString(soBiChia);
        int k = Long.toString(soChia).length();
        List<BuocTinh> buoc = new ArrayList<>();
        long r = 0;
        boolean daBatDau = false;

        for (int i = 0; i < chuSo.length(); i++) {
            r = r * 10 + (chuSo.charAt(i) - '0');
            if (!daBatDau && r < soChia) continue; // chưa đủ để chia, lấy thêm chữ số
            daBatDau = true;
            boolean conChuSoSau = i < chuSo.length() - 1;
            long q = r / soChia;
            Set<Bay> bay = EnumSet.noneOf(Bay.class);
            StringBuilder moTa = new StringBuilder();

            if (q == 0) {
                bay.add(Bay.THUONG_CO_SO_0);
                moTa.append(r).append(" < ").append(soChia).append(" → viết 0 vào thương");
            } else {
                int uoc = uocThuong(r, soChia, k, cachUoc);
                moTa.append(r).append(" : ").append(soChia).append(" → ").append(cachNham(r, soChia, k, cachUoc))
                        .append(", thử ").append(uoc);
                if (uoc == q) {
                    bay.add(Bay.THUONG_DUNG_NGAY);
                } else if (uoc > q) {
                    bay.add(Bay.SUA_THUONG_BOT);
                    moTa.append("; ").append(uoc).append(" × ").append(soChia).append(" = ").append(uoc * soChia)
                            .append(" > ").append(r).append(" → bớt ").append(uoc - q).append(", còn ").append(q);
                } else {
                    bay.add(Bay.SUA_THUONG_THEM);
                    moTa.append("; ").append(uoc).append(" × ").append(soChia).append(" = ").append(uoc * soChia)
                            .append(", còn ").append(r - uoc * soChia).append(" ≥ ").append(soChia)
                            .append(" → thêm ").append(q - uoc).append(", thành ").append(q);
                }
                if (Math.abs(uoc - q) >= 2) bay.add(Bay.SUA_THUONG_NHIEU);
                moTa.append("; ").append(q).append(" × ").append(soChia).append(" = ").append(q * soChia)
                        .append(", còn ").append(r - q * soChia);
            }

            r -= q * soChia;
            if (r > 0 && conChuSoSau) {
                bay.add(Bay.SO_DU_TAM);
                moTa.append(" → mang ").append(r).append(" ghép với chữ số sau");
            }
            buoc.add(new BuocTinh(moTa.toString(), bay));
        }
        if (r > 0) {
            buoc.add(new BuocTinh("Hết chữ số, còn dư " + r, EnumSet.of(Bay.CHIA_CO_DU)));
        }
        return buoc;
    }

    /**
     * Thương thử theo cách nhẩm đã chọn, cho số đang chia r (r ≥ số chia), số chia có k chữ số.
     * Số chia 1 chữ số thì dùng bảng chia nên luôn đúng. Dùng cả để viết lời giải trong app.
     */
    public static int uocThuong(long r, long soChia, int k, CachUocThuong cachUoc) {
        if (k == 1) return (int) (r / soChia);
        long donVi = luyThua10(k - 1);
        long dau = r / donVi;                 // phần đầu của r, thẳng hàng với chữ số đầu của số chia
        long d1 = soChia / donVi;             // chữ số đầu của số chia
        long d2 = (soChia / (donVi / 10)) % 10; // chữ số thứ hai
        long chia = (cachUoc == CachUocThuong.LAM_TRON && d2 >= 5) ? d1 + 1 : d1;
        return (int) Math.max(1, Math.min(9, dau / chia)); // r ≥ số chia nên thương ít nhất là 1
    }

    private static String cachNham(long r, long soChia, int k, CachUocThuong cachUoc) {
        if (k == 1) return "bảng chia " + soChia;
        long donVi = luyThua10(k - 1);
        long dau = r / donVi;
        long d1 = soChia / donVi;
        long d2 = (soChia / (donVi / 10)) % 10;
        String nham;
        long chia;
        if (cachUoc == CachUocThuong.LAM_TRON) {
            chia = d2 >= 5 ? d1 + 1 : d1;
            nham = "làm tròn " + soChia + " thành " + (chia * donVi) + ", nhẩm ";
        } else {
            chia = d1;
            nham = "nhẩm ";
        }
        long ketQua = dau / chia;
        nham += dau + " : " + chia + " = " + ketQua;
        if (ketQua > 9) nham += " (tối đa 9)";
        if (ketQua < 1) nham += " (ít nhất 1)";
        return nham;
    }

    private static boolean dungLevel(int level, List<BuocTinh> buoc) {
        boolean coSo0 = false, coSua = false, suaNhieu = false;
        for (BuocTinh b : buoc) {
            coSo0 |= b.cacBay().contains(Bay.THUONG_CO_SO_0);
            coSua |= b.cacBay().contains(Bay.SUA_THUONG_BOT) || b.cacBay().contains(Bay.SUA_THUONG_THEM);
            suaNhieu |= b.cacBay().contains(Bay.SUA_THUONG_NHIEU);
        }
        return switch (level) {
            case 1 -> !coSo0 && !coSua;
            case 2 -> coSo0 && !coSua;
            case 3 -> coSua && !suaNhieu;
            default -> suaNhieu;
        };
    }

    private long ngauNhien(long tu, long den) {
        return tu + Math.floorMod(random.nextLong(), den - tu + 1);
    }

    private static long luyThua10(int mu) {
        long v = 1;
        for (int i = 0; i < mu; i++) v *= 10;
        return v;
    }
}

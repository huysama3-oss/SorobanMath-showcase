package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Sinh câu hỏi nhân theo level bẫy. Độ dài các thừa số do digit1, digit2 quyết định,
 * nên level và số chữ số độc lập với nhau, giống cộng trừ.
 *
 *   Level 1 – mọi tích riêng đều đủ 2 chữ số (12, 24...), không có số 0.
 *   Level 2 – có ít nhất một tích riêng 1 chữ số (phải đọc thành 06), chưa có số 0.
 *             Cần ít nhất một thừa số từ 2 chữ số: 1 × 1 chỉ là bảng cửu chương, "06" không có nghĩa.
 *   Level 3 – thừa số có chữ số 0. Có thừa số từ 3 chữ số thì luôn có số 0 Ở GIỮA (305 × 47: phải
 *             nhảy cột, bẫy thật); không thì số 0 ở cuối (40 × 37). Không có câu cả hai thừa số
 *             đều tròn chục (40 × 70: quá dễ).
 *
 * Cách nhân trên bàn tính: thừa số nhìn trên đề, bàn tính chỉ cộng dồn các tích riêng (mỗi chữ số của
 * thừa số 1, trái sang phải, nhân lần lượt mỗi chữ số của thừa số 2, trái sang phải; tích riêng
 * luôn đọc 2 chữ số, ví dụ 06, đặt đúng cột theo hàng của hai chữ số). Lời giải loiGiai là các bước gảy
 * của việc cộng dồn đó (congDon), nên phép nhân cũng có điểm luyện "bạn" như phép cộng: học sinh
 * thường sai ở bước cộng dồn chứ không ở bảng cửu chương. buocTinh là các tích riêng kèm bẫy.
 *
 * Không thừa số nào bằng 1 (câu quá dễ). soHang = [thừa số 1, thừa số 2].
 * Cam kết của class đã có test kiểm chứng trong KiemThuPhepNhan.
 */
public class PhepNhan implements Operation {

    /** Mỗi thừa số tối đa 9 chữ số, để tích vẫn vừa kiểu long. */
    public static final int SO_CHU_SO_TOI_DA = 9;

    private final Random random;

    public PhepNhan() {
        this(new Random());
    }

    /** Truyền Random có seed, ví dụ new Random(42), để test luôn ra cùng một dãy câu hỏi. */
    public PhepNhan(Random random) {
        this.random = Objects.requireNonNull(random);
    }

    private static final String[] TEN_LEVEL = {
        "Tích riêng 2 chữ số", "Có tích riêng 1 chữ số (06)", "Thừa số có số 0"
    };

    @Override
    public int soLevel() {
        return TEN_LEVEL.length;
    }

    @Override
    public String tenLevel(int level) {
        if (level < 1 || level > soLevel()) throw new IllegalArgumentException("Level phép nhân phải từ 1 đến 3: " + level);
        return TEN_LEVEL[level - 1];
    }

    @Override
    public String loiCauHinh(int level, int digit1, int digit2) {
        String loi = Operation.loiChung(level, soLevel(), digit1, digit2, SO_CHU_SO_TOI_DA);
        if (loi != null) return "Phép nhân: " + loi;
        if (level == 2 && digit1 == 1 && digit2 == 1) {
            return "Level 2 cần ít nhất một thừa số từ 2 chữ số (1 × 1 chỉ là bảng cửu chương, không có tích riêng 06)";
        }
        if (level == 3 && digit1 == 1 && digit2 == 1) {
            return "Level 3 cần ít nhất một thừa số từ 2 chữ số (để có chỗ cho số 0)";
        }
        return null;
    }

    @Override
    public CauHoi generateQuestion(int level, int digit1, int digit2) {
        batBuocHopLe(level, digit1, digit2);

        int[] a = new int[digit1]; // chữ số hàng cao nhất đứng đầu
        int[] b = new int[digit2];
        switch (level) {
            case 1 -> taoLevel1(a, b);
            case 2 -> taoLevel2(a, b);
            default -> taoLevel3(a, b);
        }
        long x = thanhSo(a);
        long y = thanhSo(b);
        return new CauHoi(x + " × " + y, x * y, 0, List.of(x, y), congDon(x, y), giai(x, y));
    }

    // ---------- Loại câu cho lộ trình giai đoạn (app dùng) ----------

    /** Loại câu nhân theo tích riêng và chữ số 0 (không có câu cả hai thừa số cùng tròn chục). */
    public enum LoaiCau {
        /** Không có số 0, mọi tích riêng đủ 2 chữ số. */
        DU_2_CHU_SO,
        /** Không có số 0, có đúng một tích riêng 1 chữ số (đọc 06). */
        MOT_06,
        /** Không có số 0, có ít nhất một tích riêng 1 chữ số. */
        CO_06,
        /** Không có số 0 (có 06 hay không đều được). */
        KHONG_0,
        /** Đúng một chữ số 0, ở cuối một thừa số (340 × 27). */
        MOT_0_CUOI,
        /** Đúng một chữ số 0, ở giữa một thừa số (305 × 27). */
        MOT_0_GIUA,
        /** Có số 0 ở giữa một thừa số, có thể thêm số 0 khác. */
        CO_0_GIUA
    }

    /** Câu thuoSo1 × thuaSo2 có thuộc loại này không. */
    public static boolean thuocLoai(LoaiCau loai, long thuaSo1, long thuaSo2) {
        int so0 = 0, so0Giua = 0, so0Cuoi = 0, tich06 = 0;
        String a = Long.toString(thuaSo1), b = Long.toString(thuaSo2);
        for (String s : new String[]{a, b}) {
            for (int i = 0; i < s.length(); i++) {
                if (s.charAt(i) != '0') continue;
                so0++;
                if (i == s.length() - 1) so0Cuoi++; else so0Giua++;
            }
        }
        for (int i = 0; i < a.length(); i++) {
            for (int j = 0; j < b.length(); j++) {
                int x = a.charAt(i) - '0', y = b.charAt(j) - '0';
                if (x > 0 && y > 0 && x * y < 10) tich06++;
            }
        }
        boolean caHaiTronChuc = thuaSo1 % 10 == 0 && thuaSo2 % 10 == 0;
        return switch (loai) {
            case DU_2_CHU_SO -> so0 == 0 && tich06 == 0;
            case MOT_06 -> so0 == 0 && tich06 == 1;
            case CO_06 -> so0 == 0 && tich06 > 0;
            case KHONG_0 -> so0 == 0;
            case MOT_0_CUOI -> so0 == 1 && so0Cuoi == 1;
            case MOT_0_GIUA -> so0 == 1 && so0Giua == 1;
            case CO_0_GIUA -> so0Giua > 0 && !caHaiTronChuc;
        };
    }

    /** Số lần thử thừa số 1 cho một thừa số 2, trước khi đổi thừa số 2. */
    private static final int SO_LAN_THU_MOI_THUA_SO = 200;
    private static final int SO_LAN_DOI_THUA_SO = 3000;

    /**
     * Sinh câu nhân thuộc loại này, thừa số 1 có digit1 chữ số, thừa số 2 có digit2 chữ số. Thừa số 2
     * (số nhân) chọn đều nhau trước, rồi thử thừa số 1, để số nhân nào cũng có cơ hội như nhau (ví dụ
     * "06" với số nhân 9 hiếm hơn hẳn với số nhân 2). Thừa số 1 chữ số không bằng 1.
     */
    public CauHoi generateTheoLoai(LoaiCau loai, int digit1, int digit2) {
        String loi = Operation.loiChung(1, 1, digit1, digit2, SO_CHU_SO_TOI_DA);
        if (loi != null) throw new IllegalArgumentException("Phép nhân: " + loi);
        long tu1 = digit1 == 1 ? 2 : luyThua10(digit1 - 1), den1 = luyThua10(digit1) - 1;
        long tu2 = digit2 == 1 ? 2 : luyThua10(digit2 - 1), den2 = luyThua10(digit2) - 1;
        for (int lan = 0; lan < SO_LAN_DOI_THUA_SO; lan++) {
            long y = tu2 + Math.floorMod(random.nextLong(), den2 - tu2 + 1);
            for (int thu = 0; thu < SO_LAN_THU_MOI_THUA_SO; thu++) {
                long x = tu1 + Math.floorMod(random.nextLong(), den1 - tu1 + 1);
                if (thuocLoai(loai, x, y)) {
                    return new CauHoi(x + " × " + y, x * y, 0, List.of(x, y), congDon(x, y), giai(x, y));
                }
            }
        }
        throw new IllegalStateException("Không tạo được phép nhân " + loai + " " + digit1 + "×" + digit2);
    }

    private static long luyThua10(int mu) {
        long v = 1;
        for (int i = 0; i < mu; i++) v *= 10;
        return v;
    }

    /**
     * Các tích riêng theo thứ tự cộng dồn: mỗi chữ số của thừa số 1 (trái sang phải) nhân lần lượt
     * với mỗi chữ số của thừa số 2 (trái sang phải). Tích riêng thứ k ứng với buocTinh thứ k và với
     * các bước gảy có viTriSoHang = k + 1 trong congDon.
     *
     * @return mỗi phần tử {chữ số thừa số 1, chữ số thừa số 2, cột đặt hàng đơn vị của tích riêng}
     */
    public static List<int[]> cacTichRieng(long thuaSo1, long thuaSo2) {
        String a = Long.toString(thuaSo1);
        String b = Long.toString(thuaSo2);
        List<int[]> ds = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            for (int j = 0; j < b.length(); j++) {
                int cot = (a.length() - 1 - i) + (b.length() - 1 - j);
                ds.add(new int[]{a.charAt(i) - '0', b.charAt(j) - '0', cot});
            }
        }
        return ds;
    }

    /**
     * Lời giải từng tích riêng (theo thứ tự cacTichRieng), kèm bẫy: tích riêng 2 chữ số, 1 chữ số
     * (đọc 06), hay gặp số 0 (ở giữa thừa số: nhảy cột; ở cuối thừa số).
     */
    public static List<BuocTinh> giai(long thuaSo1, long thuaSo2) {
        String a = Long.toString(thuaSo1);
        String b = Long.toString(thuaSo2);
        List<BuocTinh> buoc = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            for (int j = 0; j < b.length(); j++) {
                int x = a.charAt(i) - '0';
                int y = b.charAt(j) - '0';
                int tich = x * y;
                if (x == 0 || y == 0) {
                    boolean giua = (x == 0 && i > 0 && i < a.length() - 1) || (y == 0 && j > 0 && j < b.length() - 1);
                    Set<Bay> bay = EnumSet.of(giua ? Bay.SO_0_GIUA : Bay.SO_0_CUOI);
                    buoc.add(new BuocTinh(x + " × " + y + " = 00 → gặp số 0, nhảy cột", bay));
                } else if (tich < 10) {
                    buoc.add(new BuocTinh(x + " × " + y + " = 0" + tich + " (đọc là 0" + tich + " để giữ đúng cột)",
                            EnumSet.of(Bay.TICH_RIENG_MOT_CHU_SO)));
                } else {
                    buoc.add(new BuocTinh(x + " × " + y + " = " + tich, EnumSet.of(Bay.TICH_RIENG_HAI_CHU_SO)));
                }
            }
        }
        return buoc;
    }

    /**
     * Các bước gảy khi cộng dồn tích riêng lên bàn tính (bắt đầu từ bàn tính trống), theo thứ tự
     * cacTichRieng. Mỗi tích riêng là một lần cộng trên BanTinhAo (tích riêng 00 không có bước gảy),
     * nên bước gảy của tích riêng thứ k có viTriSoHang = k + 1.
     */
    public static List<BuocGay> congDon(long thuaSo1, long thuaSo2) {
        BanTinhAo banTinh = new BanTinhAo(0);
        List<BuocGay> buoc = new ArrayList<>();
        for (int[] t : cacTichRieng(thuaSo1, thuaSo2)) {
            long tich = (long) t[0] * t[1];
            for (int k = 0; k < t[2]; k++) tich *= 10;
            buoc.addAll(banTinh.cong(tich));
        }
        return buoc;
    }

    /** Mọi tích riêng ≥ 10: một thừa số lấy chữ số 2–9, thừa số kia lấy chữ số đủ lớn để nhân với chữ số nhỏ nhất vẫn ≥ 10. */
    private void taoLevel1(int[] a, int[] b) {
        boolean aTruoc = random.nextBoolean();
        int[] truoc = aTruoc ? a : b;
        int[] sau = aTruoc ? b : a;
        int nhoNhat = 9;
        for (int i = 0; i < truoc.length; i++) {
            truoc[i] = 2 + random.nextInt(8);
            nhoNhat = Math.min(nhoNhat, truoc[i]);
        }
        int tu = (10 + nhoNhat - 1) / nhoNhat; // làm tròn lên 10 / nhoNhat
        for (int i = 0; i < sau.length; i++) {
            sau[i] = tu + random.nextInt(10 - tu);
        }
    }

    /** Có ít nhất một tích riêng < 10, không có số 0. */
    private void taoLevel2(int[] a, int[] b) {
        dienKhongCoSo0(a);
        dienKhongCoSo0(b);
        // Ép một cặp chữ số có tích < 10; thừa số 1 chữ số thì không được là 1
        List<int[]> cacCap = new ArrayList<>();
        for (int x = (a.length == 1 ? 2 : 1); x <= 9; x++) {
            for (int y = (b.length == 1 ? 2 : 1); y <= 9; y++) {
                if (x * y < 10) cacCap.add(new int[]{x, y});
            }
        }
        int[] cap = cacCap.get(random.nextInt(cacCap.size()));
        a[random.nextInt(a.length)] = cap[0];
        b[random.nextInt(b.length)] = cap[1];
    }

    /**
     * Có chữ số 0: ở giữa một thừa số từ 3 chữ số nếu có, không thì ở cuối một thừa số từ 2 chữ số.
     * Không để cả hai thừa số cùng tròn chục.
     */
    private void taoLevel3(int[] a, int[] b) {
        dienCoTheCoSo0(a);
        dienCoTheCoSo0(b);
        List<int[]> giua = new ArrayList<>();  // {thừa số (0 = a, 1 = b), vị trí}
        for (int i = 1; i < a.length - 1; i++) giua.add(new int[]{0, i});
        for (int j = 1; j < b.length - 1; j++) giua.add(new int[]{1, j});
        List<int[]> cuoi = new ArrayList<>();
        if (a.length >= 2) cuoi.add(new int[]{0, a.length - 1});
        if (b.length >= 2) cuoi.add(new int[]{1, b.length - 1});
        List<int[]> ds = giua.isEmpty() ? cuoi : giua;
        int[] chon = ds.get(random.nextInt(ds.size()));
        (chon[0] == 0 ? a : b)[chon[1]] = 0;

        // Cả hai cùng tròn chục: đổi chữ số cuối của thừa số không chứa số 0 bắt buộc (nếu số 0 bắt buộc
        // là chữ số cuối của a thì đổi b, và ngược lại)
        if (a.length >= 2 && b.length >= 2 && a[a.length - 1] == 0 && b[b.length - 1] == 0) {
            boolean batBuocCuoiA = chon[0] == 0 && chon[1] == a.length - 1;
            int[] doi = batBuocCuoiA ? b : (chon[0] == 1 && chon[1] == b.length - 1) ? a : (random.nextBoolean() ? a : b);
            doi[doi.length - 1] = 1 + random.nextInt(9);
        }
    }

    private void dienKhongCoSo0(int[] chuSo) {
        for (int i = 0; i < chuSo.length; i++) chuSo[i] = 1 + random.nextInt(9);
        if (chuSo.length == 1) chuSo[0] = 2 + random.nextInt(8); // thừa số khác 1
    }

    private void dienCoTheCoSo0(int[] chuSo) {
        chuSo[0] = chuSo.length == 1 ? 2 + random.nextInt(8) : 1 + random.nextInt(9);
        for (int i = 1; i < chuSo.length; i++) chuSo[i] = random.nextInt(10);
    }

    private static long thanhSo(int[] chuSo) {
        long so = 0;
        for (int c : chuSo) so = so * 10 + c;
        return so;
    }
}

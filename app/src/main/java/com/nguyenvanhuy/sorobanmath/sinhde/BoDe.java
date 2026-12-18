package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Tầng ra bộ đề: trộn nhiều phần (phép tính × level × số chữ số) theo tỉ trọng,
 * không lặp câu, và nếu có hồ sơ học sinh thì ưu tiên câu chứa điểm em hay sai
 * (bạn ở cộng trừ, bẫy ở nhân chia).
 *
 * Ví dụ:
 * <pre>
 *   BoDe boDe = new BoDe.Builder()
 *           .onTap("Cộng 2 chữ số", new PhepCong(), 3, 2, 2)       // 60% level 3, 40% ôn level 1–2
 *           .them("Cộng trộn", new PhepCong(new Random(), CheDo.THUAN, MatDo.HOA_TRON), 3, 3, 3, 1)
 *           .them("Chuỗi 5 số", new Chuoi(5, true), 2, 2, 2, 0.5)  // thêm nửa phần chuỗi
 *           .build();
 *   List&lt;BoDe.CauTrongDe&gt; de = boDe.tao(20, hoSo);              // hoSo có thể là null
 * </pre>
 *
 * Cam kết của class (đã có test kiểm chứng trong KiemThuBoDe):
 *  1. Số câu mỗi phần đúng theo tỉ trọng (làm tròn theo phần dư lớn nhất), tổng đúng soCau.
 *  2. Không có hai câu giống hệt nhau đứng liền nhau. Trong cả bộ thì một phần chỉ lặp câu
 *     khi nó hết câu mới (ví dụ cộng 1 chữ số level 2 chỉ có 10 câu khác nhau).
 *  3. Có hồ sơ học sinh: mỗi câu được chọn trong vài ứng viên, câu chứa điểm em hay sai có
 *     cơ hội được chọn cao hơn hẳn. Một nửa số ứng viên được bộ sinh dựng có chủ đích quanh
 *     các điểm yếu nhất (generateQuestion với uuTien), nên cả bạn hiếm cũng được luyện.
 *     Không có hồ sơ thì chọn ngẫu nhiên như bình thường.
 *  4. Mặc định các phần được xen kẽ ngẫu nhiên; tắt xenKe thì câu đi theo thứ tự các phần.
 */
public final class BoDe {

    /** Một phần của bộ đề. */
    public record PhanDe(String ten, Operation phepTinh, int level, int digit1, int digit2, double trongSo) {}

    /** Một câu trong bộ đề, kèm phần mà nó thuộc về (để chấm điểm và thống kê theo phần). */
    public record CauTrongDe(int thuTu, PhanDe phan, Operation.CauHoi cauHoi) {}

    /** Số ứng viên sinh ra cho mỗi câu khi có hồ sơ học sinh. */
    private static final int SO_UNG_VIEN = 6;

    /** Số điểm yếu nhất của hồ sơ được truyền cho bộ sinh để dựng câu có chủ đích. */
    private static final int SO_DIEM_YEU = 3;

    /** Chỉ coi là điểm yếu khi đã gặp ít nhất ngần này lần (tránh một lần sai lẻ tẻ). */
    private static final double SO_LAN_GAP_TOI_THIEU = 3;

    /** Số lần thử tìm câu chưa có trong bộ đề trước khi chấp nhận câu lặp. */
    private static final int SO_LAN_THU_CAU_MOI = 300;

    /** Khi dùng onTap: tỉ trọng dành cho level mới; phần còn lại chia đều cho các level trước. */
    private static final double TI_TRONG_LEVEL_MOI = 0.6;

    private final List<PhanDe> cacPhan;
    private final boolean xenKe;
    private final Random random;

    private BoDe(Builder builder) {
        this.cacPhan = List.copyOf(builder.cacPhan);
        this.xenKe = builder.xenKe;
        this.random = builder.random;
    }

    public List<PhanDe> cacPhan() {
        return cacPhan;
    }

    /** Tạo bộ đề ngẫu nhiên, không dựa vào hồ sơ học sinh. */
    public List<CauTrongDe> tao(int soCau) {
        return tao(soCau, null);
    }

    /** Tạo bộ đề; nếu hoSo khác null thì ưu tiên câu chứa điểm em hay sai. */
    public List<CauTrongDe> tao(int soCau, HoSoHocSinh hoSo) {
        if (soCau < 1) throw new IllegalArgumentException("soCau phải ≥ 1, nhận được: " + soCau);

        List<PhanDe> phanTheoCau = phanBo(soCau);
        if (xenKe) Collections.shuffle(phanTheoCau, random);

        Set<DiemLuyen> diemYeu = hoSo == null ? Set.of()
                : Set.copyOf(hoSo.diemYeuNhat(SO_DIEM_YEU, SO_LAN_GAP_TOI_THIEU));

        List<CauTrongDe> de = new ArrayList<>();
        Set<String> daCo = new HashSet<>();
        String cauTruoc = null;
        for (int i = 0; i < soCau; i++) {
            PhanDe phan = phanTheoCau.get(i);
            Operation.CauHoi cau = chonCau(phan, daCo, cauTruoc, hoSo, diemYeu);
            de.add(new CauTrongDe(i + 1, phan, cau));
            daCo.add(cau.deBai());
            cauTruoc = cau.deBai();
        }
        return de;
    }

    /** Chia soCau cho các phần theo tỉ trọng; phần lẻ chia cho phần có phần dư lớn nhất. */
    private List<PhanDe> phanBo(int soCau) {
        int n = cacPhan.size();
        double tong = 0;
        for (PhanDe p : cacPhan) tong += p.trongSo();

        int[] soLuong = new int[n];
        double[] du = new double[n];
        int daChia = 0;
        for (int i = 0; i < n; i++) {
            double chinhXac = soCau * cacPhan.get(i).trongSo() / tong;
            soLuong[i] = (int) Math.floor(chinhXac + 1e-9);
            du[i] = chinhXac - soLuong[i];
            daChia += soLuong[i];
        }
        List<Integer> theoDu = new ArrayList<>();
        for (int i = 0; i < n; i++) theoDu.add(i);
        theoDu.sort((a, b) -> Double.compare(du[b], du[a])); // sort ổn định: hòa thì phần trước được ưu tiên
        for (int k = 0; k < soCau - daChia; k++) soLuong[theoDu.get(k % n)]++;

        List<PhanDe> ketQua = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < soLuong[i]; k++) ketQua.add(cacPhan.get(i));
        }
        return ketQua;
    }

    private Operation.CauHoi chonCau(PhanDe phan, Set<String> daCo, String cauTruoc, HoSoHocSinh hoSo,
                                     Set<DiemLuyen> diemYeu) {
        int canTim = hoSo == null ? 1 : SO_UNG_VIEN;
        List<Operation.CauHoi> cauMoi = new ArrayList<>();  // chưa có trong bộ đề
        Set<String> deBaiCauMoi = new HashSet<>();
        Operation.CauHoi khongLienKe = null;                // dự phòng: lặp nhưng không liền kề
        Operation.CauHoi batKy = null;                      // dự phòng cuối: phần chỉ có đúng một câu

        for (int lan = 0; lan < SO_LAN_THU_CAU_MOI && cauMoi.size() < canTim; lan++) {
            // Một nửa số ứng viên được dựng nhắm vào điểm yếu: bạn hiếm (như bạn lớn +1, chỉ gảy được
            // khi cột đang 9) gần như không bao giờ có trong vài câu ngẫu nhiên, nên phải dựng có chủ đích
            boolean nhamDiemYeu = !diemYeu.isEmpty() && lan % 2 == 0;
            Operation.CauHoi q = nhamDiemYeu
                    ? phan.phepTinh().generateQuestion(phan.level(), phan.digit1(), phan.digit2(), diemYeu)
                    : phan.phepTinh().generateQuestion(phan.level(), phan.digit1(), phan.digit2());
            if (batKy == null) batKy = q;
            if (q.deBai().equals(cauTruoc)) continue;
            if (khongLienKe == null) khongLienKe = q;
            if (!daCo.contains(q.deBai()) && deBaiCauMoi.add(q.deBai())) cauMoi.add(q);
        }

        if (!cauMoi.isEmpty()) return hoSo == null ? cauMoi.get(0) : chonTheoHoSo(cauMoi, hoSo);
        return khongLienKe != null ? khongLienKe : batKy;
    }

    /** Chọn một ứng viên, trọng số = (độ khó với em)²: câu chứa điểm em hay sai được ưu tiên rõ rệt. */
    private Operation.CauHoi chonTheoHoSo(List<Operation.CauHoi> ungVien, HoSoHocSinh hoSo) {
        double[] trongSo = new double[ungVien.size()];
        double tong = 0;
        for (int i = 0; i < ungVien.size(); i++) {
            double kho = hoSo.doKho(ungVien.get(i));
            trongSo[i] = kho * kho;
            tong += trongSo[i];
        }
        double r = random.nextDouble() * tong;
        for (int i = 0; i < ungVien.size(); i++) {
            r -= trongSo[i];
            if (r < 0) return ungVien.get(i);
        }
        return ungVien.get(ungVien.size() - 1);
    }

    public static final class Builder {
        private final List<PhanDe> cacPhan = new ArrayList<>();
        private boolean xenKe = true;
        private Random random = new Random();

        /**
         * Thêm một phần. Cấu hình được kiểm tra ngay (sinh thử một câu), nên phần sai
         * như "trừ 1 chữ số level 3" báo lỗi ở đây chứ không phải lúc học sinh đang làm bài.
         */
        public Builder them(String ten, Operation phepTinh, int level, int digit1, int digit2, double trongSo) {
            Objects.requireNonNull(ten);
            Objects.requireNonNull(phepTinh);
            if (!(trongSo > 0)) throw new IllegalArgumentException("Tỉ trọng phải > 0, nhận được: " + trongSo);
            String moTaPhan = "Phần \"" + ten + "\" (level " + level + ", " + digit1 + "/" + digit2 + " chữ số)";
            String loi = phepTinh.loiCauHinh(level, digit1, digit2);
            if (loi != null) throw new IllegalArgumentException(moTaPhan + " không hợp lệ: " + loi);
            try {
                // Cấu hình hợp lệ vẫn có thể không tạo được câu (chuỗi chỉ cộng quá dài): sinh thử một câu
                phepTinh.generateQuestion(level, digit1, digit2);
            } catch (IllegalStateException e) {
                throw new IllegalArgumentException(moTaPhan + " không tạo được câu: " + e.getMessage(), e);
            }
            cacPhan.add(new PhanDe(ten, phepTinh, level, digit1, digit2, trongSo));
            return this;
        }

        /** Như onTap(..., trongSo) với tỉ trọng 1. */
        public Builder onTap(String ten, Operation phepTinh, int levelMoi, int digit1, int digit2) {
            return onTap(ten, phepTinh, levelMoi, digit1, digit2, 1.0);
        }

        /**
         * Thêm level mới kèm ôn tập: level mới chiếm 60% tỉ trọng, 40% còn lại chia đều
         * cho các level từ 1 đến levelMoi − 1.
         */
        public Builder onTap(String ten, Operation phepTinh, int levelMoi, int digit1, int digit2, double trongSo) {
            them(ten + " – level " + levelMoi, phepTinh, levelMoi, digit1, digit2,
                    levelMoi == 1 ? trongSo : trongSo * TI_TRONG_LEVEL_MOI);
            for (int level = 1; level < levelMoi; level++) {
                them(ten + " – ôn level " + level, phepTinh, level, digit1, digit2,
                        trongSo * (1 - TI_TRONG_LEVEL_MOI) / (levelMoi - 1));
            }
            return this;
        }

        /** true (mặc định): xen kẽ ngẫu nhiên các phần; false: đi lần lượt từng phần. */
        public Builder xenKe(boolean xenKe) {
            this.xenKe = xenKe;
            return this;
        }

        /** Truyền Random có seed để test. Lưu ý: mỗi phép tính có Random riêng của nó. */
        public Builder random(Random random) {
            this.random = Objects.requireNonNull(random);
            return this;
        }

        public BoDe build() {
            if (cacPhan.isEmpty()) throw new IllegalStateException("Bộ đề cần ít nhất một phần");
            return new BoDe(this);
        }
    }
}

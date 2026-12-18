package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Các bước chọn dùng chung cho PhepCong và PhepTru: cột nào bắt buộc dùng kỹ năng mục tiêu (MatDo),
 * kỹ năng cho cột không bắt buộc, và bạn ưu tiên (điểm em hay sai) đặt vào cột nào.
 *
 * Mọi hàm đều không dùng random khi không cần (GIOI_THIEU, không có ưu tiên), nên với cấu hình
 * mặc định thì cùng seed vẫn ra đúng dãy câu hỏi như trước khi có MatDo.
 */
final class ChonCot {

    private ChonCot() {
    }

    /** Đánh dấu ngẫu nhiên k trong n cột (chỉ số 0..n−1) phải dùng kỹ năng mục tiêu. */
    static boolean[] cotMucTieu(Random random, int n, int k) {
        boolean[] batBuoc = new boolean[n];
        if (k >= n) {
            Arrays.fill(batBuoc, true);
            return batBuoc;
        }
        List<Integer> viTri = new ArrayList<>();
        for (int i = 0; i < n; i++) viTri.add(i);
        Collections.shuffle(viTri, random);
        for (int i = 0; i < k; i++) batBuoc[viTri.get(i)] = true;
        return batBuoc;
    }

    /** Kỹ năng cho cột không bắt buộc: mỗi kỹ năng đã học (kể cả kỹ năng mục tiêu) có cơ hội như nhau. */
    static KyNang kyNangOnTap(Random random, KyNang mucTieu) {
        return KyNang.values()[random.nextInt(mucTieu.level())];
    }

    /**
     * Chọn ngẫu nhiên một bạn trong uuTien mà câu này đặt vào được: đúng phép (cộng/trừ), và là kỹ năng
     * mục tiêu, hoặc là kỹ năng thấp hơn khi MatDo cho phép cột ôn tập. Không có thì trả về null.
     */
    static HoSoHocSinh.Ban banUuTien(Random random, Set<? extends DiemLuyen> uuTien, boolean laTru,
                                     KyNang mucTieu, MatDo matDo) {
        if (uuTien.isEmpty()) return null;
        List<HoSoHocSinh.Ban> ds = new ArrayList<>();
        for (DiemLuyen diem : uuTien) {
            if (!(diem instanceof HoSoHocSinh.Ban ban) || ban.laTru() != laTru) continue;
            boolean datDuoc = ban.kyNang() == mucTieu
                    || (matDo != MatDo.GIOI_THIEU && ban.kyNang().level() < mucTieu.level());
            if (datDuoc) ds.add(ban);
        }
        if (ds.isEmpty()) return null;
        ds.sort(Comparator.comparing(HoSoHocSinh.Ban::ma)); // thứ tự cố định để cùng seed ra cùng câu
        return ds.get(random.nextInt(ds.size()));
    }

    /** Bạn ưu tiên và cột đặt nó, cho câu dựng theo kỹ năng từng cột. */
    record UuTienCot(HoSoHocSinh.Ban ban, int cot) {}

    /**
     * Câu dựng theo kỹ năng từng cột (cot[viTri]): chọn ngẫu nhiên một bạn trong uuTien đúng phép và
     * cùng kỹ năng với ít nhất một cột, rồi một cột có kỹ năng đó. Không có thì trả về null.
     */
    static UuTienCot uuTienTheoCot(Random random, Set<? extends DiemLuyen> uuTien, boolean laTru, KyNang[] cot) {
        if (uuTien.isEmpty()) return null;
        List<HoSoHocSinh.Ban> ds = new ArrayList<>();
        for (DiemLuyen diem : uuTien) {
            if (!(diem instanceof HoSoHocSinh.Ban ban) || ban.laTru() != laTru) continue;
            if (Arrays.asList(cot).contains(ban.kyNang())) ds.add(ban);
        }
        if (ds.isEmpty()) return null;
        ds.sort(Comparator.comparing(HoSoHocSinh.Ban::ma)); // thứ tự cố định để cùng seed ra cùng câu
        HoSoHocSinh.Ban ban = ds.get(random.nextInt(ds.size()));
        List<Integer> cacCot = new ArrayList<>();
        for (int i = 0; i < cot.length; i++) if (cot[i] == ban.kyNang()) cacCot.add(i);
        return new UuTienCot(ban, cacCot.get(random.nextInt(cacCot.size())));
    }

    /**
     * Cột (trong số các cột có thể chọn kỹ năng) để đặt bạn ưu tiên: bạn dùng kỹ năng mục tiêu thì
     * đặt ở cột nào cũng được, bạn ôn tập thì chỉ đặt ở cột không bắt buộc. Trả về −1 nếu không có cột.
     */
    static int cotChoBan(Random random, HoSoHocSinh.Ban ban, KyNang mucTieu, boolean[] batBuoc) {
        if (ban == null) return -1;
        List<Integer> ds = new ArrayList<>();
        for (int i = 0; i < batBuoc.length; i++) {
            if (ban.kyNang() == mucTieu || !batBuoc[i]) ds.add(i);
        }
        return ds.isEmpty() ? -1 : ds.get(random.nextInt(ds.size()));
    }
}

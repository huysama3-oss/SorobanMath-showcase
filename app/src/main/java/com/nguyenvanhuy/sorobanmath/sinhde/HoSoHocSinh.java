package com.nguyenvanhuy.sorobanmath.sinhde;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Hồ sơ của một học sinh: em hay sai ở "điểm luyện" nào.
 * Với cộng, trừ, chuỗi, điểm luyện là các bạn (Bạn lớn +9...).
 * Với nhân, chia, điểm luyện là các bẫy (Tích riêng 1 chữ số, Sửa thương...).
 *
 * Mỗi câu trả lời được ghi cho tất cả các điểm luyện có trong câu (với cộng trừ chỉ tính
 * bước gảy chính, không tính bước nhớ/mượn). Vì không biết em sai ở bước nào, câu sai được
 * tính là sai cho mọi điểm trong câu. Qua nhiều câu, điểm em thật sự yếu sẽ nổi lên, vì các
 * điểm khác còn xuất hiện trong nhiều câu em làm đúng.
 *
 * Kết quả cũ nhạt dần (GIAM_DAN), nên khi em tiến bộ thì hồ sơ cũng theo kịp.
 * Hồ sơ chỉ nằm trong bộ nhớ: dùng xuat() để lấy dữ liệu (lưu khóa bằng DiemLuyen.ma()),
 * và new HoSoHocSinh(duLieu) để nạp lại lần sau (đọc khóa bằng DiemLuyen.tuMa(ma)).
 */
public final class HoSoHocSinh {

    /** Một "bạn" của cộng trừ: cộng hay trừ, kỹ năng, và chữ số gảy. Ví dụ: Bạn lớn +9. */
    public record Ban(boolean laTru, KyNang kyNang, int chuSo) implements DiemLuyen {
        public Ban {
            Objects.requireNonNull(kyNang);
            if (chuSo < 1 || chuSo > 9) throw new IllegalArgumentException("chuSo phải từ 1 đến 9: " + chuSo);
        }

        @Override
        public String ten() {
            return kyNang.ten() + " " + (laTru ? "−" : "+") + chuSo;
        }

        @Override
        public String ma() {
            return "BAN:" + (laTru ? "-" : "+") + ":" + kyNang.name() + ":" + chuSo;
        }
    }

    /** Số lần gặp và số lần sai của một điểm luyện (đã nhạt dần theo thời gian, nên có thể lẻ). */
    public record ThongKe(double soLan, double soLanSai) {}

    /** Mỗi lần gặp lại một điểm luyện, các kết quả cũ của nó chỉ còn 90% trọng lượng. */
    private static final double GIAM_DAN = 0.9;

    /** Giả định ban đầu khi chưa có dữ liệu: như thể đã gặp 4 lần và sai 1 lần (tỉ lệ sai 25%). */
    private static final double LAN_GIA_DINH = 4;
    private static final double SAI_GIA_DINH = 1;

    private final Map<DiemLuyen, ThongKe> thongKe = new HashMap<>();

    public HoSoHocSinh() {
    }

    /** Nạp lại hồ sơ đã lưu (lấy từ xuat()). */
    public HoSoHocSinh(Map<DiemLuyen, ThongKe> daLuu) {
        thongKe.putAll(daLuu);
    }

    /** Ghi nhận em làm đúng hay sai một câu. */
    public void ghiNhan(Operation.CauHoi cauHoi, boolean dung) {
        for (DiemLuyen diem : cacDiem(cauHoi)) {
            ThongKe cu = thongKe.getOrDefault(diem, new ThongKe(0, 0));
            thongKe.put(diem, new ThongKe(
                    cu.soLan() * GIAM_DAN + 1,
                    cu.soLanSai() * GIAM_DAN + (dung ? 0 : 1)));
        }
    }

    /**
     * Ghi nhận khi đã biết rõ hơn em sai ở đâu: mỗi điểm luyện kèm "phần lỗi" của nó trong câu
     * (0 = làm đúng, 1 = chắc chắn sai ở đây, giữa 0 và 1 = có thể sai ở đây).
     * Điểm không có trong map thì không ghi (ví dụ các bước sau bước sai: em chưa làm tới).
     */
    public void ghiNhanTrongSo(Map<? extends DiemLuyen, Double> phanLoi) {
        for (Map.Entry<? extends DiemLuyen, Double> e : phanLoi.entrySet()) {
            double loi = Math.max(0, Math.min(1, e.getValue()));
            ThongKe cu = thongKe.getOrDefault(e.getKey(), new ThongKe(0, 0));
            thongKe.put(e.getKey(), new ThongKe(cu.soLan() * GIAM_DAN + 1, cu.soLanSai() * GIAM_DAN + loi));
        }
    }

    /**
     * Câu sai mà không biết sai ở bước nào (em không gảy trên bàn tính trong app, hoặc nhân chia):
     * một câu sai thường chỉ do một chỗ sai, nên chia đúng 1 lỗi cho các điểm trong câu, điểm em
     * vốn hay sai nhận phần lớn hơn (tỉ lệ với tỉ lệ sai ước lượng). Khác ghiNhan(câu, false), cách
     * này không làm điểm em đã vững bị kéo xuống chỉ vì nằm chung câu với điểm yếu.
     */
    public Map<DiemLuyen, Double> chiaLoiTheoDoYeu(Operation.CauHoi cauHoi) {
        Set<DiemLuyen> cacDiem = cacDiem(cauHoi);
        double tong = 0;
        for (DiemLuyen d : cacDiem) tong += tiLeSai(d);
        Map<DiemLuyen, Double> phanLoi = new java.util.LinkedHashMap<>();
        for (DiemLuyen d : cacDiem) phanLoi.put(d, tiLeSai(d) / tong);
        return phanLoi;
    }

    /** Tỉ lệ sai ước lượng của một điểm luyện. Điểm chưa gặp bao giờ có tỉ lệ 25% (giả định ban đầu). */
    public double tiLeSai(DiemLuyen diem) {
        ThongKe t = thongKe.getOrDefault(diem, new ThongKe(0, 0));
        return (t.soLanSai() + SAI_GIA_DINH) / (t.soLan() + LAN_GIA_DINH);
    }

    /** Độ khó của một câu với em: tỉ lệ sai ước lượng của điểm yếu nhất có trong câu. */
    public double doKho(Operation.CauHoi cauHoi) {
        Set<DiemLuyen> cacDiem = cacDiem(cauHoi);
        if (cacDiem.isEmpty()) return SAI_GIA_DINH / LAN_GIA_DINH;
        double khoNhat = 0;
        for (DiemLuyen diem : cacDiem) khoNhat = Math.max(khoNhat, tiLeSai(diem));
        return khoNhat;
    }

    /**
     * Các điểm em hay sai nhất, sắp từ yếu đến mạnh.
     * Chỉ tính điểm đã gặp ít nhất soLanToiThieu lần, để một lần sai lẻ tẻ không bị coi là điểm yếu.
     */
    public List<DiemLuyen> diemYeuNhat(int soLuong, double soLanToiThieu) {
        List<DiemLuyen> ds = new ArrayList<>();
        for (Map.Entry<DiemLuyen, ThongKe> e : thongKe.entrySet()) {
            if (e.getValue().soLan() >= soLanToiThieu) ds.add(e.getKey());
        }
        ds.sort(Comparator.comparingDouble(this::tiLeSai).reversed().thenComparing(DiemLuyen::ma));
        return ds.subList(0, Math.min(soLuong, ds.size()));
    }

    /** Thống kê để lưu lại; nạp lại bằng new HoSoHocSinh(duLieu). */
    public Map<DiemLuyen, ThongKe> xuat() {
        return Map.copyOf(thongKe);
    }

    /** Các điểm luyện có trong câu: bạn của các bước gảy chính, và bẫy của các bước tính. */
    public static Set<DiemLuyen> cacDiem(Operation.CauHoi cauHoi) {
        Set<DiemLuyen> ds = new LinkedHashSet<>();
        for (BuocGay b : cauHoi.loiGiai()) {
            if (!b.laNhoMuon()) ds.add(new Ban(b.laTru(), b.kyNang(), b.chuSo()));
        }
        for (BuocTinh b : cauHoi.buocTinh()) ds.addAll(b.cacBay());
        return ds;
    }
}

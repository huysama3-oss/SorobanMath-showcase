package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Một lần gảy trên bàn tính.
 *
 * @param viTriSoHang bước này thuộc số hạng nào (chỉ số trong CauHoi.soHang; số đầu tiên là 0,
 *                    nên phép cộng/trừ hai số luôn là 1, còn chuỗi là 1, 2, 3...)
 * @param cot         vị trí cột, 0 = hàng đơn vị
 * @param giaTriTruoc chữ số đang hiện trên cột trước khi gảy
 * @param laTru       true nếu là gảy trừ, false nếu là gảy cộng
 * @param chuSo       chữ số cộng vào hoặc trừ đi (bước nhớ/mượn thì luôn là 1)
 * @param kyNang      kỹ năng cần dùng cho lần gảy này
 * @param laNhoMuon   true nếu đây là bước phụ do cột bên phải gây ra:
 *                    nhớ 1 (phép cộng) hoặc bị mượn 1 (phép trừ)
 */
public record BuocGay(int viTriSoHang, int cot, int giaTriTruoc, boolean laTru, int chuSo,
                      KyNang kyNang, boolean laNhoMuon) {

    private static final String[] TEN_HANG = {
        "đơn vị", "chục", "trăm", "nghìn", "chục nghìn", "trăm nghìn",
        "triệu", "chục triệu", "trăm triệu", "tỷ"
    };

    public String tenHang() {
        return cot < TEN_HANG.length
                ? "Hàng " + TEN_HANG[cot]
                : "Cột thứ " + (cot + 1) + " (từ phải sang)";
    }

    /** Cách gảy, ví dụ "+7 = +10 − 3, với −3 = −5 + 2" hoặc "−7 = −10 + 3, với +3 = +5 − 2". */
    public String cachGay() {
        int d = chuSo;
        if (!laTru) {
            return switch (kyNang) {
                case TRUC_TIEP -> "+" + d;
                case BAN_NHO -> "+" + d + " = +5 − " + (5 - d);
                case BAN_LON -> "+" + d + " = +10 − " + (10 - d);
                case KET_HOP -> "+" + d + " = +10 − " + (10 - d)
                        + ", với −" + (10 - d) + " = −5 + " + (d - 5);
            };
        }
        return switch (kyNang) {
            case TRUC_TIEP -> "−" + d;
            case BAN_NHO -> "−" + d + " = −5 + " + (5 - d);
            case BAN_LON -> "−" + d + " = −10 + " + (10 - d);
            case KET_HOP -> "−" + d + " = −10 + " + (10 - d)
                    + ", với +" + (10 - d) + " = +5 − " + (d - 5);
        };
    }

    /** Câu gợi ý đầy đủ, ví dụ "Hàng chục: đang 5, bị mượn 1 → Bạn nhỏ: −1 = −5 + 4". */
    public String moTa() {
        String hanhDong;
        if (laNhoMuon) {
            hanhDong = laTru ? "bị mượn 1" : "nhớ 1";
        } else {
            hanhDong = (laTru ? "trừ " : "cộng ") + chuSo;
        }
        return tenHang() + ": đang " + giaTriTruoc + ", " + hanhDong
                + " → " + kyNang.ten() + ": " + cachGay();
    }
}

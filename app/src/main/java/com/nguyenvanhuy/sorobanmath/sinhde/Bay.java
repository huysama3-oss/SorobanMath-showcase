package com.nguyenvanhuy.sorobanmath.sinhde;

/**
 * Bẫy (điểm khó) trong phép nhân và phép chia.
 * Mỗi bước tính được gắn bẫy của nó, để hồ sơ học sinh biết em hay sai ở đâu.
 * Các bẫy "cơ bản" (tích riêng 2 chữ số, thương thử đúng ngay) có mặt ở hầu hết các câu,
 * làm mốc so sánh để bẫy thật sự khó nổi lên.
 *
 * Thứ tự khai báo được app dùng làm chỉ số tên bẫy (R.array.trap_names): bẫy mới thêm vào CUỐI.
 */
public enum Bay implements DiemLuyen {
    // Phép nhân
    TICH_RIENG_HAI_CHU_SO("Tích riêng 2 chữ số"),
    TICH_RIENG_MOT_CHU_SO("Tích riêng 1 chữ số (đọc thành 06)"),
    /** Chữ số 0 ở giữa thừa số (305 × 47): tích riêng 00, phải nhảy cột. Bẫy thật của số 0. */
    SO_0_GIUA("Số 0 ở giữa thừa số (nhảy cột)"),

    // Phép chia
    THUONG_DUNG_NGAY("Thương thử đúng ngay"),
    SO_DU_TAM("Mang số dư tạm sang chữ số sau"),
    THUONG_CO_SO_0("Thương có chữ số 0"),
    SUA_THUONG_BOT("Sửa thương: bớt"),
    SUA_THUONG_THEM("Sửa thương: thêm"),
    SUA_THUONG_NHIEU("Sửa thương từ 2 đơn vị trở lên"),
    CHIA_CO_DU("Chia có dư"),

    // Phép nhân (thêm sau)
    /** Chữ số 0 ở cuối thừa số (350 × 47): dễ hơn số 0 ở giữa, theo dõi riêng. */
    SO_0_CUOI("Số 0 ở cuối thừa số");

    private final String ten;

    Bay(String ten) {
        this.ten = ten;
    }

    @Override
    public String ten() {
        return ten;
    }

    @Override
    public String ma() {
        return "BAY:" + name();
    }
}

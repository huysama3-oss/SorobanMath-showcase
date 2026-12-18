package com.nguyenvanhuy.sorobanmath.sinhde;

import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;

import java.util.ArrayList;
import java.util.List;

/**
 * Lớp cơ sở cho các bộ test của bộ sinh đề.
 * Mỗi test gọi kiemTra(...) rất nhiều lần (hàng triệu câu). Lỗi không dừng test ngay mà được gom lại,
 * và test bị đánh hỏng ở cuối kèm tối đa SO_LOI_GHI_LAI lỗi đầu tiên, để thấy được cả bức tranh.
 *
 * Chạy:  ./gradlew :app:testDebugUnitTest --tests "com.nguyenvanhuy.sorobanmath.sinhde.*"
 */
public abstract class KiemThuCoSo {

    private static final int SO_LOI_GHI_LAI = 20;

    private static int soKiemTra;
    private static int soLoi;
    private static final List<String> cacLoi = new ArrayList<>();

    @Before
    public void batDau() {
        soKiemTra = 0;
        soLoi = 0;
        cacLoi.clear();
    }

    @After
    public void ketThuc() {
        if (soLoi > 0) {
            fail(soLoi + " lỗi trong " + soKiemTra + " lần kiểm tra:\n  " + String.join("\n  ", cacLoi));
        }
    }

    protected static void kiemTra(boolean dieuKien, String moTa) {
        soKiemTra++;
        if (!dieuKien) {
            soLoi++;
            if (cacLoi.size() < SO_LOI_GHI_LAI) cacLoi.add(moTa);
        }
    }
}

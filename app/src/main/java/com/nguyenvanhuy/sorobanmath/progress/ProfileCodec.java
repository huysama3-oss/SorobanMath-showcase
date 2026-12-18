package com.nguyenvanhuy.sorobanmath.progress;

import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Đổi hồ sơ học sinh (HoSoHocSinh) thành chuỗi để lưu trên máy và đọc lại.
 * Dạng: "BAN:+:BAN_LON:9=4.1;1.7|BAY:SUA_THUONG_BOT=2;0.5" (mã điểm luyện = số lần;số lần sai).
 * Mã điểm luyện là DiemLuyen.ma(), không chứa '=', ';', '|'. Phần hỏng (mã lạ do bản cũ…) bị bỏ qua.
 */
public final class ProfileCodec {

    private ProfileCodec() {
    }

    public static String encode(HoSoHocSinh hoSo) {
        // TreeMap theo mã: cùng hồ sơ luôn ra cùng chuỗi
        Map<String, HoSoHocSinh.ThongKe> sorted = new TreeMap<>();
        for (Map.Entry<DiemLuyen, HoSoHocSinh.ThongKe> e : hoSo.xuat().entrySet()) sorted.put(e.getKey().ma(), e.getValue());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, HoSoHocSinh.ThongKe> e : sorted.entrySet()) {
            if (sb.length() > 0) sb.append('|');
            sb.append(e.getKey()).append('=')
                    .append(String.format(Locale.US, "%.4f;%.4f", e.getValue().soLan(), e.getValue().soLanSai()));
        }
        return sb.toString();
    }

    public static HoSoHocSinh decode(String text) {
        Map<DiemLuyen, HoSoHocSinh.ThongKe> data = new HashMap<>();
        if (text != null && !text.isEmpty()) {
            for (String part : text.split("\\|")) {
                int eq = part.lastIndexOf('=');
                if (eq < 0) continue;
                String[] nums = part.substring(eq + 1).split(";");
                if (nums.length != 2) continue;
                try {
                    DiemLuyen diem = DiemLuyen.tuMa(part.substring(0, eq));
                    data.put(diem, new HoSoHocSinh.ThongKe(Double.parseDouble(nums[0]), Double.parseDouble(nums[1])));
                } catch (IllegalArgumentException ignored) {
                    // mã không còn dùng hoặc số hỏng: bỏ qua điểm này
                }
            }
        }
        return new HoSoHocSinh(data);
    }
}

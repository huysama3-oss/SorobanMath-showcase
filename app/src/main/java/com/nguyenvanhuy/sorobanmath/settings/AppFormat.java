package com.nguyenvanhuy.sorobanmath.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;


import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// Kiểu hiển thị chọn trong Cài đặt > Format. Mỗi mục là một nút, bấm vào thì chuyển sang kiểu kế tiếp.
// Muốn thêm kiểu mới: thêm vào cuối mảng của mục đó (kiểu đầu tiên là mặc định).
// Đọc một lần khi mở app (MainActivity gọi load), giữ trong biến static giống các lựa chọn ở ModeFragment.
public final class AppFormat {

    public static final int DECIMAL = 0;   // Dấu thập phân: 999,9 / 999.9
    public static final int DATE = 1;      // Ngày: 31/12/2026 / 2026/12/31 / ...
    public static final int TIME = 2;      // Giờ phút: 23:59 / 23.59 / 23h59
    public static final int MULTIPLY = 3;  // Dấu nhân trong câu hỏi
    public static final int DIVIDE = 4;    // Dấu chia trong câu hỏi
    public static final int MARK = 5;      // Dấu đúng / sai ở bảng kết quả
    // Mục thứ 7 "Nhẩm thương" đã bỏ: phép chia xếp level theo cả hai cách nhẩm (PhepChia.LoaiCau);
    // khóa "format_trial_quotient" cũ trong máy bị bỏ qua.
    public static final int COUNT = 6;     // Tên các mục: R.array.format_labels

    private static final String[] DECIMAL_SEPARATORS = {",", "."};
    private static final String[] DATE_PATTERNS = {"dd/MM/yyyy", "yyyy/MM/dd", "dd.MM.yyyy", "dd-MM-yyyy", "MM/dd/yyyy", "yyyy-MM-dd"};
    private static final String[] TIME_SEPARATORS = {":", ".", "h"};
    private static final String[] MULTIPLY_SIGNS = {"×", "x", "*"};
    private static final String[] DIVIDE_SIGNS = {":", "÷", "/"};
    private static final String[][] MARKS = {{"✓", "✗"}, {"○", "×"}, {"✔️", "❌"}};

    private static final int[] OPTION_COUNTS = {DECIMAL_SEPARATORS.length, DATE_PATTERNS.length,
            TIME_SEPARATORS.length, MULTIPLY_SIGNS.length, DIVIDE_SIGNS.length, MARKS.length};
    private static final String PREFS = "app_settings";
    private static final String[] KEYS = {"format_decimal", "format_date", "format_time",
            "format_multiply", "format_divide", "format_mark"};

    public static final int COLOR_CORRECT = Color.parseColor("#4E7D32");
    public static final int COLOR_WRONG = Color.parseColor("#C0392B");

    // Kiểu đang chọn của từng mục (vị trí trong mảng tương ứng)
    private static final int[] selected = new int[COUNT];

    private AppFormat() {
    }

    public static void load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        for (int i = 0; i < COUNT; i++) {
            int value = prefs.getInt(KEYS[i], 0);
            selected[i] = value >= 0 && value < OPTION_COUNTS[i] ? value : 0;
        }
    }

    public static int get(int item) {
        return selected[item];
    }

    public static void save(Context context, int[] values) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        for (int i = 0; i < COUNT; i++) {
            selected[i] = values[i];
            editor.putInt(KEYS[i], values[i]);
        }
        editor.apply();
    }

    // Kiểu kế tiếp khi bấm nút (hết thì quay về kiểu đầu)
    public static int next(int item, int option) {
        return (option + 1) % OPTION_COUNTS[item];
    }

    // Mẫu hiện trên nút trong Cài đặt cho kiểu option của mục item
    public static CharSequence sample(int item, int option) {
        switch (item) {
            case DECIMAL:
                return "999" + DECIMAL_SEPARATORS[option] + "9";
            case DATE:
                Calendar cal = Calendar.getInstance();
                cal.set(2026, Calendar.DECEMBER, 31);
                return new SimpleDateFormat(DATE_PATTERNS[option], Locale.US).format(cal.getTime());
            case TIME:
                return "23" + TIME_SEPARATORS[option] + "59";
            case MULTIPLY:
                return "3 " + MULTIPLY_SIGNS[option] + " 4";
            case DIVIDE:
                return "8 " + DIVIDE_SIGNS[option] + " 2";
            default:
                return markSample(MARKS[option]);
        }
    }

    private static CharSequence markSample(String[] marks) {
        SpannableString s = new SpannableString(marks[0] + " " + marks[1]);
        s.setSpan(new ForegroundColorSpan(COLOR_CORRECT), 0, marks[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(COLOR_WRONG), marks[0].length() + 1, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    // ---- Định dạng dùng trong app ----

    // Một chữ số thập phân: 20.7 → "20,7" hoặc "20.7"
    public static String decimal(double v) {
        return String.format(Locale.US, "%.1f", v).replace(".", DECIMAL_SEPARATORS[selected[DECIMAL]]);
    }

    // Ngày và giờ chơi: "31/12/2026  23:59"
    public static String dateTime(Date date) {
        return new SimpleDateFormat(DATE_PATTERNS[selected[DATE]], Locale.US).format(date) + "  " + clock(date);
    }

    // Giờ phút trong ngày: "23:59", "23.59", "23h59"
    public static String clock(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        return String.format(Locale.US, "%02d%s%02d",
                cal.get(Calendar.HOUR_OF_DAY), TIME_SEPARATORS[selected[TIME]], cal.get(Calendar.MINUTE));
    }

    // Đồng hồ đếm giờ khi chơi (phút, giây): "1:05" hoặc "1.05". Kiểu "h" chỉ hợp với giờ trong ngày nên dùng ":"
    public static String timer(int totalSec) {
        String sep = TIME_SEPARATORS[selected[TIME]];
        if (sep.equals("h")) sep = ":";
        return String.format(Locale.US, "%d%s%02d", totalSec / 60, sep, totalSec % 60);
    }

    // Câu hỏi sinh ra luôn dùng "x" và ":" (phiếu in PDF đọc theo hai dấu này), chỉ đổi dấu lúc hiển thị
    public static String question(String q) {
        return q.replace(" x ", " " + MULTIPLY_SIGNS[selected[MULTIPLY]] + " ")
                .replace(" : ", " " + DIVIDE_SIGNS[selected[DIVIDE]] + " ");
    }

    public static String correctMark() {
        return MARKS[selected[MARK]][0];
    }

    public static String wrongMark() {
        return MARKS[selected[MARK]][1];
    }
}

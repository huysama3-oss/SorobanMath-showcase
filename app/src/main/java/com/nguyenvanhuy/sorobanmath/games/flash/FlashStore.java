package com.nguyenvanhuy.sorobanmath.games.flash;

import android.content.Context;
import android.content.SharedPreferences;

// Flash Anzan lưu trên máy: điểm tốt nhất từng bậc (đỗ khi ≥ FlashMaker.PASS), lựa chọn lần trước
// (Thang Nhật / Tự chọn, bậc đang chọn, cài đặt Tự chọn)
final class FlashStore {

    private static final String PREFS = "flash_anzan";
    private static final String MODE = "mode", LEVEL = "level", DIGITS = "digits", TERMS = "terms",
            TOTAL_MS = "total_ms", SUBTRACT = "subtract";

    static final int MODE_LADDER = 0, MODE_CUSTOM = 1;

    private FlashStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // Số câu đúng tốt nhất ở bậc này; -1 nếu chưa chơi
    static int best(Context context, int level) {
        return prefs(context).getInt("best_" + level, -1);
    }

    static boolean passed(Context context, int level) {
        return best(context, level) >= FlashMaker.PASS;
    }

    // Ghi kết quả ván; true nếu hơn kỷ lục cũ của bậc
    static boolean record(Context context, int level, int correct) {
        if (correct <= best(context, level)) return false;
        prefs(context).edit().putInt("best_" + level, correct).apply();
        return true;
    }

    // Bậc nên chọn khi mới mở: bậc đã lưu lần trước; chưa có thì 20 kyu
    static int lastLevel(Context context) {
        return prefs(context).getInt(LEVEL, 0);
    }

    // Màn kết quả bấm "Lên bậc sau": quay về màn chọn thì đang chọn bậc mới
    static void saveLevel(Context context, int level) {
        prefs(context).edit().putInt(LEVEL, level).apply();
    }

    static int mode(Context context) {
        return prefs(context).getInt(MODE, MODE_LADDER);
    }

    static int digits(Context context) {
        return prefs(context).getInt(DIGITS, 2);
    }

    static int terms(Context context) {
        return prefs(context).getInt(TERMS, 5);
    }

    static int totalMs(Context context) {
        return prefs(context).getInt(TOTAL_MS, 5000);
    }

    static boolean subtract(Context context) {
        return prefs(context).getBoolean(SUBTRACT, false);
    }

    static void saveChoice(Context context, int mode, int level, int digits, int terms, int totalMs,
                           boolean subtract) {
        prefs(context).edit().putInt(MODE, mode).putInt(LEVEL, level).putInt(DIGITS, digits).putInt(TERMS, terms)
                .putInt(TOTAL_MS, totalMs).putBoolean(SUBTRACT, subtract).apply();
    }
}

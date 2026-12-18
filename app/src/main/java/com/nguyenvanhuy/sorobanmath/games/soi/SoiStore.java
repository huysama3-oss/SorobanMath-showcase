package com.nguyenvanhuy.sorobanmath.games.soi;

import android.content.Context;
import android.content.SharedPreferences;

// Lưu trên máy cho mini game Soi Bàn Tính: cách chơi và số cột chọn lần trước, kỷ lục riêng cho từng
// cách chơi × số cột (nhiều câu đúng hơn thì hơn, bằng câu đúng thì nhanh hơn mới hơn)
final class SoiStore {

    static final int MODE_READ = 0;
    static final int MODE_FIND = 1;
    static final int MODE_MIXED = 2;

    private static final String PREFS = "soi_ban_tinh";
    private static final String KEY_MODE = "mode";
    private static final String KEY_COLUMNS = "columns";

    private SoiStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int lastMode(Context context) {
        return prefs(context).getInt(KEY_MODE, MODE_READ);
    }

    static int lastColumns(Context context) {
        return prefs(context).getInt(KEY_COLUMNS, 1);
    }

    static void saveChoice(Context context, int mode, int columns) {
        prefs(context).edit().putInt(KEY_MODE, mode).putInt(KEY_COLUMNS, columns).apply();
    }

    // Kỷ lục {câu đúng, thời gian ms}; null nếu chưa chơi
    static long[] best(Context context, int mode, int columns) {
        String saved = prefs(context).getString(bestKey(mode, columns), null);
        if (saved == null) return null;
        String[] parts = saved.split(",");
        try {
            return new long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1])};
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Ghi kết quả ván; true nếu là kỷ lục mới (ván đầu tiên có ít nhất 1 câu đúng cũng tính)
    static boolean record(Context context, int mode, int columns, int correct, long millis) {
        long[] old = best(context, mode, columns);
        boolean better = old == null ? correct > 0
                : correct > old[0] || (correct == old[0] && millis < old[1]);
        if (better) prefs(context).edit().putString(bestKey(mode, columns), correct + "," + millis).apply();
        return better;
    }

    private static String bestKey(int mode, int columns) {
        return "best_" + mode + "_" + columns;
    }
}

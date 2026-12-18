package com.nguyenvanhuy.sorobanmath.games.pairs;

import android.content.Context;
import android.content.SharedPreferences;

// Mini game Cặp Bạn Thân chỉ lưu kỷ lục tốt nhất trên máy, riêng cho Anh Bạn Nhỏ / Anh Bạn Lớn / cả hai
// (nhiều câu đúng hơn thì hơn, bằng câu đúng thì nhanh hơn mới hơn)
final class PairsStore {

    private static final String PREFS = "cap_ban_than";

    private PairsStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // Kỷ lục {câu đúng, thời gian ms}; null nếu chưa có
    static long[] best(Context context, boolean small, boolean big) {
        String saved = prefs(context).getString(key(small, big), null);
        if (saved == null) return null;
        String[] parts = saved.split(",");
        try {
            return new long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1])};
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Ghi kết quả ván nếu hơn kỷ lục; true nếu là kỷ lục mới (ván đầu có ít nhất 1 câu đúng cũng tính)
    static boolean record(Context context, boolean small, boolean big, int correct, long millis) {
        long[] old = best(context, small, big);
        boolean better = old == null ? correct > 0
                : correct > old[0] || (correct == old[0] && millis < old[1]);
        if (better) prefs(context).edit().putString(key(small, big), correct + "," + millis).apply();
        return better;
    }

    private static String key(boolean small, boolean big) {
        return small && big ? "best_both" : small ? "best_small" : "best_big";
    }
}

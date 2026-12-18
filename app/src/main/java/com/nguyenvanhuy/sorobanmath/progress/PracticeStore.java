package com.nguyenvanhuy.sorobanmath.progress;

import android.content.Context;
import android.content.SharedPreferences;

import com.nguyenvanhuy.sorobanmath.question.Question;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Quá trình luyện tập lưu trên máy (một học sinh mỗi máy): hồ sơ điểm yếu (HoSoHocSinh) và tiến độ
 * từng level (LevelProgress). Mọi chế độ chơi đều ghi vào đây; xóa app là mất.
 */
public final class PracticeStore {

    private static final String PREFS = "practice_progress";
    private static final String KEY_PROFILE = "profile";

    /** Điểm yếu dùng để ra đề và hiện "Cần luyện thêm": tối đa ngần này điểm... */
    private static final int WEAK_POINT_COUNT = 3;
    /** ...đã gặp ít nhất ngần này lần (tránh một lần sai lẻ tẻ)... */
    private static final double WEAK_MIN_SEEN = 3;
    /** ...và tỉ lệ sai ước lượng từ mức này (giả định ban đầu của điểm chưa gặp là 25%). */
    private static final double WEAK_MIN_ERROR_RATE = 0.3;

    private PracticeStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static HoSoHocSinh loadProfile(Context context) {
        return ProfileCodec.decode(prefs(context).getString(KEY_PROFILE, ""));
    }

    public static void saveProfile(Context context, HoSoHocSinh hoSo) {
        prefs(context).edit().putString(KEY_PROFILE, ProfileCodec.encode(hoSo)).apply();
    }

    /** Tiến độ level 1–4 của một phép (không có cho Tổng hợp và Tùy chỉnh). */
    public static LevelProgress loadLevel(Context context, int operator, int level) {
        return LevelProgress.parse(prefs(context).getString(levelKey(operator, level), ""));
    }

    /**
     * Ghi một câu vừa làm: hồ sơ điểm yếu (theo phần lỗi đã chẩn đoán, xem StepTracker.blame) và
     * tiến độ level của chính câu đó (Tùy chỉnh không tính).
     */
    public static void record(Context context, HoSoHocSinh hoSo, Question question, boolean correct,
                              long timeMs, Map<DiemLuyen, Double> blame) {
        hoSo.ghiNhanTrongSo(blame);
        SharedPreferences.Editor editor = prefs(context).edit().putString(KEY_PROFILE, ProfileCodec.encode(hoSo));
        if (question.level() >= 1 && question.level() <= 4) {
            LevelProgress progress = loadLevel(context, question.operator(), question.level());
            progress.add(correct, timeMs, question.targetTimeMs());
            editor.putString(levelKey(question.operator(), question.level()), progress.serialize());
        }
        editor.apply();
    }

    /** Các điểm em hay sai nhất (để ra đề nhắm vào và hiện cho em xem), yếu nhất trước. */
    public static Set<DiemLuyen> weakPoints(HoSoHocSinh hoSo) {
        Set<DiemLuyen> weak = new LinkedHashSet<>();
        for (DiemLuyen d : hoSo.diemYeuNhat(WEAK_POINT_COUNT, WEAK_MIN_SEEN)) {
            if (hoSo.tiLeSai(d) >= WEAK_MIN_ERROR_RATE) weak.add(d);
        }
        return weak;
    }

    /** Phép op (hoặc với Tổng hợp: mọi phép đã bật) đã đạt level này chưa. */
    public static boolean mastered(Context context, int operator, int level, int mixedOps) {
        if (level < 1 || level > 4) return false;
        if (operator != QuestionMaker.OP_ALL) return loadLevel(context, operator, level).mastered();
        boolean any = false;
        for (int op : QuestionMaker.MIXABLE_OPS) {
            if ((mixedOps & QuestionMaker.bit(op)) == 0) continue;
            if (!loadLevel(context, op, level).mastered()) return false;
            any = true;
        }
        return any;
    }

    private static String levelKey(int operator, int level) {
        return "level_" + operator + "_" + level;
    }
}

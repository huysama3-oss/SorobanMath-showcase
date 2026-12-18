package com.nguyenvanhuy.sorobanmath.settings;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

// Cài đặt của người chơi (nút Cài đặt ở trang chủ, xem SettingsDialog), lưu trên máy
public final class AppSettings {

    private static final String PREFS = "app_settings";
    private static final String KEY_KEYPAD_VIBRATE = "keypad_vibrate";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String KEY_GAME_SOUND = "game_sound";
    private static final String KEY_TAP_SOUND = "tap_sound";
    private static final String KEY_ABACUS_COLUMNS = "abacus_columns";
    private static final String KEY_ABACUS_DIGITS = "abacus_digits";
    private static final String KEY_PRACTICE_DIGITS = "practice_digits";
    private static final String KEY_PRACTICE_ABACUS_ANSWER = "practice_abacus_answer";

    private AppSettings() {
    }

    // Tiếng đúng/sai, hoàn thành bài và tiếng trong mini game
    public static boolean isGameSound(Context context) {
        return prefs(context).getBoolean(KEY_GAME_SOUND, true);
    }

    public static void setGameSound(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_GAME_SOUND, on).apply();
    }

    // Tiếng bấm nút và gảy hạt: kêu liên tục nên tắt riêng được, vẫn giữ tiếng trò chơi
    public static boolean isTapSound(Context context) {
        return prefs(context).getBoolean(KEY_TAP_SOUND, true);
    }

    public static void setTapSound(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TAP_SOUND, on).apply();
    }

    // Rung nhẹ mỗi lần bấm phím trên bàn phím số
    public static boolean isKeypadVibrate(Context context) {
        return prefs(context).getBoolean(KEY_KEYPAD_VIBRATE, true);
    }

    public static void setKeypadVibrate(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_KEYPAD_VIBRATE, on).apply();
    }

    // Giữ màn hình sáng trong lúc chơi
    public static boolean isKeepScreenOn(Context context) {
        return prefs(context).getBoolean(KEY_KEEP_SCREEN_ON, true);
    }

    public static void setKeepScreenOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_KEEP_SCREEN_ON, on).apply();
    }

    // Ngôn ngữ của app. Thêm ngôn ngữ mới: thêm mã + tên (viết bằng chính ngôn ngữ đó) vào hai mảng dưới,
    // rồi tạo res/values-<mã>/strings.xml chứa bản dịch (ví dụ values-vi, values-ja).
    // Mã có hệ chữ như zh-Hant dùng thư mục dạng values-b+zh+Hant (gồm cả Đài Loan, Hồng Kông, Ma Cao).
    // Chỉ thêm ngôn ngữ dùng chữ số 0-9: ngôn ngữ có chữ số riêng làm đề bài và bàn phím bị lệch nhau.
    // Tiếng Lào có chữ số riêng (໐–໙) nên đặt kèm -u-nu-latn: vẫn lấy bản dịch values-lo, mọi số đều ra 0–9
    public static final String[] LANGUAGE_CODES = {
            "vi", "en", "ja", "zh", "zh-Hant", "ko", "fr", "es", "ru", "lo-u-nu-latn"};
    public static final String[] LANGUAGE_NAMES = {
            "Tiếng Việt", "English", "日本語", "简体中文", "繁體中文", "한국어", "Français", "Español", "Русский", "ພາສາລາວ"};
    // Tiếng Anh nằm ở res/values nên là ngôn ngữ dự phòng khi máy dùng ngôn ngữ chưa hỗ trợ
    private static final int DEFAULT_LANGUAGE_INDEX = 1;

    // Vị trí ngôn ngữ đang dùng trong LANGUAGE_CODES. Chưa chọn bao giờ thì app chạy theo ngôn ngữ của máy.
    // Chỉ xét ngôn ngữ đầu danh sách và so cả hệ chữ, giống cách Android chọn res/values-<mã>, để ô chọn luôn khớp
    // chữ đang hiện: máy [Đức, Việt] vẫn hiện tiếng Anh vì thư viện có values-de nên Android dừng ở tiếng Đức
    public static int getLanguageIndex() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales.isEmpty()) locales = LocaleListCompat.getAdjustedDefault();
        if (locales.isEmpty()) return DEFAULT_LANGUAGE_INDEX;
        for (int i = 0; i < LANGUAGE_CODES.length; i++) {
            Locale supported = Locale.forLanguageTag(LANGUAGE_CODES[i]);
            if (LocaleListCompat.matchesLanguageAndScript(supported, locales.get(0))) return i;
        }
        return DEFAULT_LANGUAGE_INDEX;
    }

    // Đổi ngôn ngữ: AppCompat tự lưu lại và tạo lại màn hình để hiện chữ theo ngôn ngữ mới
    public static void setLanguageIndex(int index) {
        if (index == getLanguageIndex()) return;
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(LANGUAGE_CODES[index]));
    }

    // Bàn tính tự do: số cột đã chọn (0 = chưa chọn, dùng mặc định) và có hiện số dưới cột không
    public static int getAbacusColumns(Context context) {
        return prefs(context).getInt(KEY_ABACUS_COLUMNS, 0);
    }

    public static void setAbacusColumns(Context context, int columns) {
        prefs(context).edit().putInt(KEY_ABACUS_COLUMNS, columns).apply();
    }

    public static boolean isAbacusDigits(Context context) {
        return prefs(context).getBoolean(KEY_ABACUS_DIGITS, true);
    }

    public static void setAbacusDigits(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_ABACUS_DIGITS, show).apply();
    }

    // Màn Luyện tập (nút bánh răng trên bàn tính): hiện số dưới cột; lấy đáp án từ bàn tính
    // (gảy tới đâu ô đáp án hiện tới đó, bấm nút tích để nộp, không dùng bàn phím)
    public static boolean isPracticeDigits(Context context) {
        return prefs(context).getBoolean(KEY_PRACTICE_DIGITS, true);
    }

    public static void setPracticeDigits(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_PRACTICE_DIGITS, show).apply();
    }

    public static boolean isPracticeAbacusAnswer(Context context) {
        return prefs(context).getBoolean(KEY_PRACTICE_ABACUS_ANSWER, false);
    }

    public static void setPracticeAbacusAnswer(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_PRACTICE_ABACUS_ANSWER, on).apply();
    }


    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}

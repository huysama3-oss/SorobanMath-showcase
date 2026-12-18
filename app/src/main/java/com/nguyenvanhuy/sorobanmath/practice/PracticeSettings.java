package com.nguyenvanhuy.sorobanmath.practice;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.CustomDigitPicker;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.common.QuestionTexts;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.question.QuestionSetup;

// Cài đặt Luyện tập đang chọn (level, Tùy chỉnh, các phép của Tổng hợp, kiểu trả lời) và các hàm dùng chung
// của trang cấp độ (LevelFragment2), màn chơi, trang kết quả, biểu đồ.
public final class PracticeSettings {

    private PracticeSettings() {
    }

    // Biến toàn cục lưu trữ cấp độ (1: Mới bắt đầu, 2: Sơ cấp, 3: Trung cấp, 4: Cao cấp, 5: Tùy chỉnh).
    // Level 1–4 là kỹ năng soroban; số chữ số và kỹ năng từng cột theo giai đoạn trong ván (LevelStages)
    public static int PLAY_LEVEL = 1;
    public static int CUSTOM_DIGIT_1 = 1;
    public static int CUSTOM_DIGIT_2 = 1;
    // Tùy chỉnh Tính chuỗi: số lượng số của một câu (3–10)
    public static int CUSTOM_CHAIN_LENGTH = QuestionMaker.CHAIN_LENGTH;
    // Tùy chỉnh: kỹ năng (level của bộ sinh đề, từ 1) hoặc QuestionMaker.SKILL_ALL
    public static int CUSTOM_SKILL = QuestionMaker.SKILL_ALL;
    // Tổng hợp: các phép được trộn, mỗi phép một bit (QuestionMaker.bit)
    public static int MIXED_OPS = QuestionMaker.ALL_MIXED_OPS;

    // Cài đặt sinh câu hỏi đang chọn (phép toán, cấp độ, Tùy chỉnh, các phép của Tổng hợp).
    // CUSTOM_SKILL dùng chung mọi phép (kỹ năng 3 của phép cộng là Bạn lớn, của phép nhân là Có số 0),
    // nên chỉ giữ khi dùng được với phép và số chữ số đang chọn; không thì là "Tất cả kỹ năng"
    public static QuestionSetup currentSetup() {
        int op = ModeFragment.SELECTED_OPERATOR;
        int skill = op != QuestionMaker.OP_ALL
                && QuestionMaker.skillValid(op, CUSTOM_SKILL, CUSTOM_DIGIT_1, CUSTOM_DIGIT_2)
                ? CUSTOM_SKILL : QuestionMaker.SKILL_ALL;
        return new QuestionSetup(op, PLAY_LEVEL, CUSTOM_DIGIT_1, CUSTOM_DIGIT_2, skill, MIXED_OPS, CUSTOM_CHAIN_LENGTH);
    }

    // Số chữ số Tùy chỉnh thực sự dùng cho phép toán đang chọn. Hai biến CUSTOM_DIGIT dùng chung mọi phép toán
    // nên phải đưa về cặp hợp lệ (trừ: số bị trừ trước; chia: số bị chia nhiều chữ số hơn số chia;
    // Tính chuỗi: mọi số cùng số chữ số), xem QuestionMaker.digitsFor
    public static int customDigit1() {
        return QuestionMaker.customDigits(currentSetup())[0];
    }

    public static int customDigit2() {
        return QuestionMaker.customDigits(currentSetup())[1];
    }

    // Tên cấp độ Tùy chỉnh (biểu đồ, trang kết quả): "Tùy chỉnh 4×2";
    // phép chia ghi "4:2", Tính chuỗi ghi "Tùy chỉnh 3 chữ số · 5 số". Đã chọn một kỹ năng thì thêm " · Bạn nhỏ"
    public static String customLevelText(Context context) {
        String text;
        if (ModeFragment.SELECTED_OPERATOR == QuestionMaker.OP_CHAIN) {
            int length = QuestionMaker.chainLength(CUSTOM_CHAIN_LENGTH);
            text = context.getString(R.string.level_custom_chain, customDigit1()) + " · "
                    + context.getResources().getQuantityString(R.plurals.chain_numbers, length, length);
        } else {
            boolean division = ModeFragment.SELECTED_OPERATOR == QuestionMaker.OP_DIV;
            int res = division ? R.string.level_custom_div_short : R.string.level_custom_short;
            text = context.getString(res, customDigit1(), customDigit2());
        }
        int skill = currentSetup().skill();
        if (skill != QuestionMaker.SKILL_ALL) {
            text += " · " + skillName(context, ModeFragment.SELECTED_OPERATOR, skill);
        }
        return text;
    }

    // Tên kỹ năng (level của bộ sinh đề, từ 1) của phép op: "Bạn nhỏ", "Có tích riêng 06"…
    public static String skillName(Context context, int op, int skill) {
        return QuestionTexts.skillName(context.getResources(), op, skill);
    }

    // Tên phép toán đang chọn; Tổng hợp không đủ 4 phép thì kèm các phép đã bật: "Tổng hợp (+ −)"
    public static String operatorText(Context context) {
        return QuestionTexts.operatorText(context.getResources(), ModeFragment.SELECTED_OPERATOR, MIXED_OPS);
    }

    // Kiểu trả lời (1: Bàn tính Soroban, 2: Bàn phím số)
    public static int ANSWER_TYPE = 1;

    // Đóng trang kết quả và quay về trang cấp độ (để chơi lại hoặc xem kỷ lục mới).
    // Back stack lúc này: Home → Mode → Level → Play, còn trang kết quả thay chỗ Play mà không vào back stack;
    // nên pop mục Play để hiện lại Level, rồi gỡ trang kết quả khỏi khung.
    public static void backFromSummary(FragmentActivity activity) {
        FragmentManager fm = activity.getSupportFragmentManager();
        Fragment summary = fm.findFragmentById(R.id.fragment_container);
        fm.popBackStackImmediate();
        if (summary != null && summary.isAdded()) {
            fm.beginTransaction().remove(summary).commit();
        }
    }

    // Cửa sổ cấu hình Tùy chỉnh (số chữ số, kỹ năng, số số hạng của Tính chuỗi) cho phép đang chọn.
    // onSaved chạy sau khi bấm OK (để trang cập nhật nhãn, kỷ lục)
    static void showCustomConfigDialog(Context context, Runnable onSaved) {
        // Khung gỗ cao theo tỉ lệ ảnh, kéo cao thêm nếu hàng Kỹ năng không vừa (màn hình hẹp)
        Dialog dialog = Dialogs.createFramed(context, R.layout.dialog_custom_config);

        TextView tvTitle = dialog.findViewById(R.id.tv_dialog_title);
        tvTitle.setText(context.getResources().getStringArray(R.array.operator_names)[ModeFragment.SELECTED_OPERATOR]);

        // Hiển thị lựa chọn đã lưu trước đó, nhãn và giới hạn theo phép toán đang chọn.
        // Kỹ năng: chỉ các kỹ năng dùng được với số chữ số đang chọn; Tổng hợp ẩn hàng này (luôn trộn mọi kỹ năng)
        CustomDigitPicker picker = new CustomDigitPicker(context,
                dialog.findViewById(R.id.spinner_digit1), dialog.findViewById(R.id.spinner_digit2),
                dialog.findViewById(R.id.tv_digit1_label), dialog.findViewById(R.id.tv_digit2_label),
                CUSTOM_DIGIT_1, CUSTOM_DIGIT_2);
        picker.attachSkill(dialog.findViewById(R.id.spinner_skill), dialog.findViewById(R.id.layout_skill), CUSTOM_SKILL);
        picker.setChainLength(CUSTOM_CHAIN_LENGTH);
        // Số quá lớn so với bàn tính 9 cột (ví dụ nhân 6 chữ số × 6 chữ số): báo nhỏ, vẫn cho lưu
        TextView tvAbacusWarning = dialog.findViewById(R.id.tv_abacus_warning);
        picker.setOnChangeListener(() -> {
            boolean fits = PracticeAbacus.fits(ModeFragment.SELECTED_OPERATOR, MIXED_OPS, picker.digit1(), picker.digit2());
            tvAbacusWarning.setVisibility(fits ? View.GONE : View.VISIBLE);
            // Dòng báo hiện thêm thì kéo khung cao lên nếu không vừa
            if (!fits) Dialogs.fitFramedHeight(dialog);
        });
        picker.setOperator(ModeFragment.SELECTED_OPERATOR);
        Dialogs.fitFramedHeight(dialog);

        dialog.findViewById(R.id.btn_custom_ok).setOnClickListener(v -> {
            CUSTOM_DIGIT_1 = picker.digit1();
            CUSTOM_DIGIT_2 = picker.savedDigit2();
            CUSTOM_CHAIN_LENGTH = picker.chainLength();
            if (ModeFragment.SELECTED_OPERATOR != QuestionMaker.OP_ALL) CUSTOM_SKILL = picker.skill();
            onSaved.run(); // đổi số chữ số, kỹ năng là sang bảng kỷ lục khác
            dialog.dismiss();
        });

        dialog.show();
    }

    // Ảnh chế độ chơi (1: Tốc độ, 2: Thời gian, 3: Chuỗi, 4: Tùy chọn), dùng ở thẻ trang Luyện tập
    static int getPlayModeImage(int playMode) {
        switch (playMode) {
            case 2: return R.drawable.set_2;
            case 3: return R.drawable.set_3;
            case 4: return R.drawable.set_4;
            default: return R.drawable.set_1;
        }
    }
}

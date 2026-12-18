package com.nguyenvanhuy.sorobanmath.practice;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;

// Trang Luyện tập (mở từ nút Luyện tập ở trang chủ, layout fragment_mode2): 4 thẻ chế độ chơi.
// Bấm một thẻ → sang trang cấp độ (LevelFragment2) để chọn phép tính, độ khó rồi chơi.
// Thẻ Tùy chọn: mở cửa sổ chọn số câu / số phút trước, bấm OK mới sang trang cấp độ
public class ModeFragment extends Fragment {

    public static int PLAY_MODE = 1; // 1 Tốc độ · 2 Thời gian · 3 Chuỗi · 4 Tùy chọn
    // Phép đang chọn (chọn ở trang cấp độ): 0 Tổng hợp · 1 Cộng · 2 Trừ · 3 Nhân · 4 Chia · 5 Tính chuỗi
    public static int SELECTED_OPERATOR = 0;

    // Chế độ tùy chọn (PLAY_MODE = 4)
    // CUSTOM_TYPE 1: làm đủ số câu, đếm thời gian; 2: đếm ngược thời gian, đếm số câu làm được
    public static int CUSTOM_TYPE = 1;
    public static int CUSTOM_QUESTION_COUNT = 10;
    public static int CUSTOM_TIME_MINUTES = 1;

    private static final int[] QUESTION_COUNT_OPTIONS = {5, 10, 15, 20, 25, 30, 40, 50};
    private static final int[] TIME_MINUTE_OPTIONS = {1, 2, 3, 4, 5, 10, 15};

    // Chế độ Tốc độ: 10 câu; Thời gian: 1 phút (xem PlayFragment.getTargetQuestions / getTotalDurationSec)
    private static final int SPEED_QUESTIONS = 10;
    private static final int TIME_MINUTES = 1;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mode2, container, false);
        SubPageTopBar.setup(this, view, R.string.practice);

        setupCard(view.findViewById(R.id.btn_mode_speed), 1, R.string.mode_speed,
                getResources().getQuantityString(R.plurals.mode_desc_questions, SPEED_QUESTIONS, SPEED_QUESTIONS));
        setupCard(view.findViewById(R.id.btn_mode_time), 2, R.string.mode_time,
                getString(R.string.mode_desc_minutes, TIME_MINUTES));
        setupCard(view.findViewById(R.id.btn_mode_streak), 3, R.string.mode_streak,
                getString(R.string.mode_desc_streak));
        View cardCustom = view.findViewById(R.id.btn_mode_custom);
        setupCard(cardCustom, 4, R.string.mode_custom, getString(R.string.mode_desc_custom));

        // Thẻ Tốc độ, Thời gian, Chuỗi: sang trang cấp độ ngay
        view.findViewById(R.id.btn_mode_speed).setOnClickListener(v -> openLevel(1));
        view.findViewById(R.id.btn_mode_time).setOnClickListener(v -> openLevel(2));
        view.findViewById(R.id.btn_mode_streak).setOnClickListener(v -> openLevel(3));
        // Thẻ Tùy chọn: chọn số câu / số phút trước
        cardCustom.setOnClickListener(v -> showModeCustomDialog());

        return view;
    }

    // Gán ảnh, tên, mô tả cho một thẻ (item_mode_card)
    private void setupCard(View card, int mode, int nameRes, String description) {
        ((ImageView) card.findViewById(R.id.img_mode)).setImageResource(PracticeSettings.getPlayModeImage(mode));
        ((TextView) card.findViewById(R.id.tv_mode_name)).setText(nameRes);
        ((TextView) card.findViewById(R.id.tv_mode_desc)).setText(capitalize(description));
    }

    // Các chuỗi mô tả chế độ viết thường ở đầu; trên thẻ thì viết hoa chữ đầu.
    // Chữ không có hoa/thường (Nhật, Trung, Hàn, Lào) thì giữ nguyên
    private static String capitalize(String text) {
        if (text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    // Chọn chế độ rồi sang trang cấp độ (back stack: Luyện tập → Cấp độ, bấm Đóng ở trang cấp độ là về đây)
    private void openLevel(int mode) {
        PLAY_MODE = mode;
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new LevelFragment2())
                .addToBackStack(null)
                .commit();
    }

    private void showModeCustomDialog() {
        Dialog dialog = Dialogs.createFramed(requireContext(), R.layout.dialog_mode_custom);

        TextView btnByQuestions = dialog.findViewById(R.id.btn_custom_by_questions);
        TextView btnByTime = dialog.findViewById(R.id.btn_custom_by_time);
        TextView tvValueLabel = dialog.findViewById(R.id.tv_custom_value_label);
        Spinner spinner = dialog.findViewById(R.id.spinner_custom_value);

        String[] questionLabels = new String[QUESTION_COUNT_OPTIONS.length];
        for (int i = 0; i < questionLabels.length; i++) {
            questionLabels[i] = getResources().getQuantityString(R.plurals.questions, QUESTION_COUNT_OPTIONS[i], QUESTION_COUNT_OPTIONS[i]);
        }
        String[] timeLabels = new String[TIME_MINUTE_OPTIONS.length];
        for (int i = 0; i < timeLabels.length; i++) {
            timeLabels[i] = getResources().getQuantityString(R.plurals.minutes, TIME_MINUTE_OPTIONS[i], TIME_MINUTE_OPTIONS[i]);
        }
        ArrayAdapter<String> questionAdapter = new ArrayAdapter<>(requireContext(), R.layout.item_dialog_spinner, questionLabels);
        questionAdapter.setDropDownViewResource(R.layout.item_dialog_spinner);
        ArrayAdapter<String> timeAdapter = new ArrayAdapter<>(requireContext(), R.layout.item_dialog_spinner, timeLabels);
        timeAdapter.setDropDownViewResource(R.layout.item_dialog_spinner);

        // Kiểu đang chọn trong dialog, chỉ lưu vào CUSTOM_TYPE khi bấm OK
        final int[] selectedType = {CUSTOM_TYPE};
        Runnable applyType = () -> {
            boolean byQuestions = selectedType[0] == 1;
            btnByQuestions.setSelected(byQuestions);
            btnByTime.setSelected(!byQuestions);
            tvValueLabel.setText(byQuestions ? R.string.question_count : R.string.time);
            spinner.setAdapter(byQuestions ? questionAdapter : timeAdapter);
            spinner.setSelection(byQuestions
                    ? Dialogs.indexOf(QUESTION_COUNT_OPTIONS, CUSTOM_QUESTION_COUNT)
                    : Dialogs.indexOf(TIME_MINUTE_OPTIONS, CUSTOM_TIME_MINUTES));
        };
        btnByQuestions.setOnClickListener(v -> { selectedType[0] = 1; applyType.run(); });
        btnByTime.setOnClickListener(v -> { selectedType[0] = 2; applyType.run(); });
        applyType.run();

        // OK: lưu lựa chọn rồi sang trang cấp độ
        dialog.findViewById(R.id.btn_mode_custom_ok).setOnClickListener(v -> {
            int pos = spinner.getSelectedItemPosition();
            CUSTOM_TYPE = selectedType[0];
            if (CUSTOM_TYPE == 1) {
                CUSTOM_QUESTION_COUNT = QUESTION_COUNT_OPTIONS[pos];
            } else {
                CUSTOM_TIME_MINUTES = TIME_MINUTE_OPTIONS[pos];
            }
            dialog.dismiss();
            openLevel(4);
        });

        dialog.show();
    }
}

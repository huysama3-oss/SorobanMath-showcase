package com.nguyenvanhuy.sorobanmath.practice;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.chart.ChartFragment;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;
import com.nguyenvanhuy.sorobanmath.scores.LocalScores;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

import java.util.List;

// Trang cấp độ (fragment_level2), mở từ ModeFragment khi bấm một thẻ chế độ chơi: hàng chọn level,
// danh sách phép tính co/mở (OperatorPicker) kèm 5 kỷ lục, nút Cài đặt (bật/tắt bàn tính và tùy chọn bàn tính).
// Biến cài đặt và các hàm dùng chung (currentSetup, cửa sổ Tùy chỉnh, backFromSummary…) nằm ở PracticeSettings
// vì nhiều trang khác cũng dùng.
public class LevelFragment2 extends Fragment {

    private static final int BEST_SCORES_COUNT = 5;

    private View[] levelButtons;
    // Bảng kỷ lục: khung (ẩn/hiện bởi OperatorPicker), tiêu đề, chỗ chứa các dòng
    private View layoutBestScores;
    private TextView tvBestTitle;
    private LinearLayout layoutBestRows;
    private OperatorPicker operatorPicker;
    // Mở trang lần đầu: hiện cả danh sách phép (phép chọn lần trước được tô sáng). Quay lại từ trang chơi
    // (view được tạo lại): giữ như lúc rời đi (đang mở một phép / Tổng hợp, hay đang xem cả danh sách)
    private boolean openSelectedOnStart = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_level2, container, false);

        // Thanh trên (layout_sub_top_bar): tên chế độ chơi đã chọn ở trang trước, Đóng; hiện thêm nút Chia sẻ
        SubPageTopBar.setup(this, view, modeName(ModeFragment.PLAY_MODE));
        View btnShare = view.findViewById(R.id.btn_top_share);
        btnShare.setVisibility(View.VISIBLE);
        btnShare.setOnClickListener(v -> shareApp());

        // Hàng chọn level: vị trí trong mảng + 1 = PLAY_LEVEL (5 = Tùy chỉnh)
        levelButtons = new View[] {
                view.findViewById(R.id.btn_level1),
                view.findViewById(R.id.btn_level2),
                view.findViewById(R.id.btn_level3),
                view.findViewById(R.id.btn_level4),
                view.findViewById(R.id.btn_custom)
        };
        for (int i = 0; i < levelButtons.length; i++) {
            final int level = i + 1;
            levelButtons[i].setOnClickListener(v -> selectLevel(level));
        }
        // Tùy chỉnh: chọn level 5 và mở cửa sổ cấu hình (PracticeSettings.showCustomConfigDialog);
        // bấm OK thì tải lại kỷ lục nếu đang mở một phép (mỗi cấu hình là một bảng kỷ lục riêng)
        levelButtons[4].setOnClickListener(v -> {
            selectLevel(5);
            PracticeSettings.showCustomConfigDialog(requireContext(), () -> {
                if (operatorPicker.isOpened()) loadBestScores();
            });
        });

        // Danh sách phép tính + bảng kỷ lục
        layoutBestScores = view.findViewById(R.id.layout_best_scores);
        tvBestTitle = view.findViewById(R.id.tv_best_title);
        layoutBestRows = view.findViewById(R.id.layout_best_rows);
        ScrollView scroll = view.findViewById(R.id.box_2_scroll);
        LinearLayout list = view.findViewById(R.id.box_2_content);
        operatorPicker = new OperatorPicker(scroll, list, layoutBestScores, this::loadBestScores);
        operatorPicker.build(inflater);
        if (openSelectedOnStart) operatorPicker.openSelected();

        selectLevel(PracticeSettings.PLAY_LEVEL);

        // Hàng nút dưới: Cài đặt, Chơi, Biểu đồ
        view.findViewById(R.id.btn_settings).setOnClickListener(v -> showSettings());
        view.findViewById(R.id.btn_chart).setOnClickListener(v -> openScreen(new ChartFragment()));
        // Chơi: một màn cho cả hai kiểu, PlayFragment tự ẩn/hiện bàn tính theo ANSWER_TYPE
        view.findViewById(R.id.btn_play).setOnClickListener(v -> openScreen(
                new PlayFragment()));

        return view;
    }

    // Chọn level: tô sáng ô đó (nền bg_level_star), nếu đang mở một phép thì tải lại kỷ lục theo level mới
    private void selectLevel(int level) {
        PracticeSettings.PLAY_LEVEL = level;
        for (int i = 0; i < levelButtons.length; i++) {
            levelButtons[i].setSelected(i + 1 == level);
        }
        if (operatorPicker != null && operatorPicker.isOpened()) loadBestScores();
    }

    @Override
    public void onDestroyView() {
        // Rời trang (vào trang chơi, biểu đồ…): nhớ đang mở phép hay đang xem danh sách để khi quay lại giữ nguyên
        openSelectedOnStart = operatorPicker.isOpened() || operatorPicker.isMixMode();
        super.onDestroyView();
    }

    // Cửa sổ Cài đặt: dùng lại cửa sổ bánh răng lúc chơi (dialog_practice_abacus) và hiện thêm hàng Bàn tính.
    //   Bàn tính Bật  → ANSWER_TYPE = 1, chơi có bàn tính
    //   Bàn tính Tắt  → ANSWER_TYPE = 2, trả lời bằng bàn phím số (đổi lại được ngay lúc chơi, xem PlayFragment);
    //                   bàn tính hay bàn phím đều chung một bảng kỷ lục;
    //                   lúc này 2 hàng Hiện số, Đáp án theo bàn tính không dùng tới nên ẩn đi
    // Hiện số và Đáp án theo bàn tính lưu vào AppSettings như khi chỉnh lúc đang chơi
    private void showSettings() {
        Context context = requireContext();
        Dialog dialog = Dialogs.create(context, R.layout.dialog_practice_abacus, 0.85f);

        dialog.findViewById(R.id.row_practice_abacus_on).setVisibility(View.VISIBLE);
        View rowDigits = dialog.findViewById(R.id.row_practice_show_digits);
        View rowAnswer = dialog.findViewById(R.id.row_practice_abacus_answer);
        TextView btnAbacus = dialog.findViewById(R.id.btn_practice_abacus_on);
        TextView btnDigits = dialog.findViewById(R.id.btn_practice_show_digits);
        TextView btnAnswer = dialog.findViewById(R.id.btn_practice_abacus_answer);

        // Vẽ lại cả 3 nút theo giá trị đang lưu
        Runnable update = () -> {
            boolean abacusOn = PracticeSettings.ANSWER_TYPE == 1;
            setToggle(btnAbacus, abacusOn);
            setToggle(btnDigits, AppSettings.isPracticeDigits(context));
            setToggle(btnAnswer, AppSettings.isPracticeAbacusAnswer(context));
            rowDigits.setVisibility(abacusOn ? View.VISIBLE : View.GONE);
            rowAnswer.setVisibility(abacusOn ? View.VISIBLE : View.GONE);
        };
        btnAbacus.setOnClickListener(v -> {
            PracticeSettings.ANSWER_TYPE = PracticeSettings.ANSWER_TYPE == 1 ? 2 : 1;
            update.run();
        });
        btnDigits.setOnClickListener(v -> {
            AppSettings.setPracticeDigits(context, !AppSettings.isPracticeDigits(context));
            update.run();
        });
        btnAnswer.setOnClickListener(v -> {
            AppSettings.setPracticeAbacusAnswer(context, !AppSettings.isPracticeAbacusAnswer(context));
            update.run();
        });
        update.run();

        dialog.findViewById(R.id.btn_practice_menu_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // Nút Bật/Tắt: nền sáng khi bật (bg_dialog_toggle có trạng thái selected), chữ "Bật" / "Tắt"
    private static void setToggle(TextView button, boolean on) {
        button.setSelected(on);
        button.setText(on ? R.string.on : R.string.off);
    }

    // Tên chế độ chơi cho thanh trên: 1 Tốc độ · 2 Thời gian · 3 Chuỗi · 4 Tùy chọn
    private static int modeName(int playMode) {
        switch (playMode) {
            case 2: return R.string.mode_time;
            case 3: return R.string.mode_streak;
            case 4: return R.string.mode_custom;
            default: return R.string.mode_speed;
        }
    }

    private void shareApp() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, getString(R.string.app_name)));
        startActivity(Intent.createChooser(intent, getString(R.string.share)));
    }

    // 5 ván tốt nhất với cài đặt đang chọn (chế độ, phép, level; bàn tính hay bàn phím chung một bảng)
    private void loadBestScores() {
        boolean speed = PlayFragment.isSpeedMode();
        List<LocalScores.Game> games = LocalScores.best(requireContext(), PlayFragment.currentBoardKey(),
                speed, PlayFragment.minCountedScore(), BEST_SCORES_COUNT);
        showBestScores(games, speed);
    }

    // Vẽ bảng kỷ lục: mỗi ván một dòng item_best_score_row (hạng · kết quả · ngày giờ), giữa 2 dòng có gạch kẻ.
    // Kết quả: số giây (Tốc độ, ví dụ "20,7") hoặc số câu đúng (Thời gian, Chuỗi, Tùy chọn). Chưa có ván nào: chỉ hiện "Chưa có kết quả"
    private void showBestScores(List<LocalScores.Game> games, boolean speed) {
        layoutBestRows.removeAllViews();
        if (games.isEmpty()) {
            tvBestTitle.setText(R.string.no_results);
            return;
        }
        tvBestTitle.setText(R.string.best_scores_title);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int divider = Math.round(getResources().getDisplayMetrics().density); // 1dp
        for (int i = 0; i < games.size(); i++) {
            LocalScores.Game game = games.get(i);
            // Gạch kẻ phía trên mỗi dòng (cả dòng đầu, để ngăn với tiêu đề)
            View line = new View(requireContext());
            line.setBackgroundColor(0xFFE6D5B8);
            layoutBestRows.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, divider));

            View row = inflater.inflate(R.layout.item_best_score_row, layoutBestRows, false);
            ((TextView) row.findViewById(R.id.tv_best_rank)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.tv_best_result)).setText(speed
                    ? AppFormat.decimal(game.timeMs / 1000.0)
                    : String.valueOf(game.score));
            ((TextView) row.findViewById(R.id.tv_best_date)).setText(AppFormat.dateTime(game.playedAt));
            layoutBestRows.addView(row);
        }
    }

    private void openScreen(Fragment screen) {
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, screen)
                .addToBackStack(null)
                .commit();
    }
}

package com.nguyenvanhuy.sorobanmath.games.soi;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;

// Mini game Soi Bàn Tính, màn chọn (mở từ thẻ ở trang Game): chọn cách chơi (Đọc bàn tính, Tìm bàn tính,
// Trộn cả hai) và số cột 1–4, xem kỷ lục của lựa chọn đó, bấm Bắt đầu thì mở SoiPlayFragment.
// Lựa chọn được nhớ cho lần sau (SoiStore)
public class SoiStartFragment extends Fragment {

    private static final int[] MODE_CARDS = {R.id.card_soi_read, R.id.card_soi_find, R.id.card_soi_mixed};
    private static final int[] MODE_CHECKS = {R.id.check_soi_read, R.id.check_soi_find, R.id.check_soi_mixed};
    private static final int[] MODE_NAMES = {R.string.soi_mode_read, R.string.soi_mode_find, R.string.soi_mode_mixed};
    private static final int[] COLUMN_BUTTONS = {R.id.btn_soi_cols_1, R.id.btn_soi_cols_2, R.id.btn_soi_cols_3,
            R.id.btn_soi_cols_4};

    private int mode;
    private int columns;
    private View root;

    public static void open(Fragment host) {
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new SoiStartFragment())
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_soi_start, container, false);
        SubPageTopBar.setup(this, root, R.string.soi_title);
        mode = SoiStore.lastMode(requireContext());
        columns = SoiStore.lastColumns(requireContext());

        // Hình minh hoạ thẻ Đọc bàn tính: bàn tính 1 cột ghi 7
        AbacusView icon = root.findViewById(R.id.abacus_soi_icon);
        icon.setDisplayOnly(true);
        icon.setFitFrame(true);
        icon.setColumnsExact(1);
        icon.setNumberNow(7);

        for (int i = 0; i < MODE_CARDS.length; i++) {
            int chosen = i;
            root.findViewById(MODE_CARDS[i]).setOnClickListener(v -> {
                mode = chosen;
                render();
            });
        }
        for (int i = 0; i < COLUMN_BUTTONS.length; i++) {
            int chosen = i + 1;
            root.findViewById(COLUMN_BUTTONS[i]).setOnClickListener(v -> {
                columns = chosen;
                render();
            });
        }
        root.findViewById(R.id.btn_soi_start).setOnClickListener(v -> {
            SoiStore.saveChoice(requireContext(), mode, columns);
            SoiPlayFragment.open(this, mode, columns);
        });
        render();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        render(); // quay lại từ ván vừa chơi: kỷ lục có thể đã đổi
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        root = null;
    }

    private void render() {
        if (root == null) return;
        for (int i = 0; i < MODE_CARDS.length; i++) {
            boolean on = i == mode;
            View card = root.findViewById(MODE_CARDS[i]);
            card.setBackgroundResource(on ? R.drawable.bg_soi_option_selected : R.drawable.bg_soi_option);
            card.setSelected(on);
            ((ImageView) root.findViewById(MODE_CHECKS[i])).setImageResource(
                    on ? R.drawable.ic_soi_check : R.drawable.ic_soi_uncheck);
        }
        for (int i = 0; i < COLUMN_BUTTONS.length; i++) {
            boolean on = i + 1 == columns;
            TextView button = root.findViewById(COLUMN_BUTTONS[i]);
            button.setBackgroundResource(on ? R.drawable.bg_soi_column_selected : R.drawable.bg_soi_column);
            button.setTextColor(on ? 0xFFFFFFFF : 0xFF5C3A1E);
            button.setSelected(on);
        }
        ((TextView) root.findViewById(R.id.txt_soi_range)).setText(getString(R.string.soi_range,
                String.valueOf(SoiMaker.min(columns)), String.valueOf(SoiMaker.max(columns)), SoiMaker.QUESTIONS));
        ((TextView) root.findViewById(R.id.txt_soi_record_label)).setText(
                getString(R.string.soi_record_label, getString(MODE_NAMES[mode]), columns));
        long[] best = SoiStore.best(requireContext(), mode, columns);
        ((TextView) root.findViewById(R.id.txt_soi_record)).setText(best == null
                ? getString(R.string.soi_record_none)
                : getString(R.string.soi_record_value, (int) best[0], SoiMaker.QUESTIONS, formatTime(best[1])));
    }

    // 52 giây → "0:52"
    public static String formatTime(long millis) {
        long seconds = millis / 1000;
        return seconds / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
    }
}

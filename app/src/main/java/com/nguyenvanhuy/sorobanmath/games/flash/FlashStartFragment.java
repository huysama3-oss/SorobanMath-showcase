package com.nguyenvanhuy.sorobanmath.games.flash;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;

import java.text.NumberFormat;

// Mini game Flash Anzan, màn chọn (mở từ thẻ thứ ba ở trang Game):
//   Thang bậc Nhật Bản: 28 bậc 20 kyu → 8 dan (FlashLevels), chọn bằng ‹ ›, xem đã đỗ chưa / điểm tốt nhất.
//     Bậc nào cũng chơi được (như kiểm định Nhật, ai cũng được thi bất kỳ bậc nào); mặc định là bậc chơi lần trước.
//   Tự chọn: 1–4 chữ số, 2–30 số, tổng thời gian (mỗi số 0,4–3 giây), chỉ cộng hoặc cộng–trừ.
// Lựa chọn được lưu cho lần mở sau (FlashStore). Bắt đầu thì mở FlashPlayFragment
public class FlashStartFragment extends Fragment {

    private static final int TIME_STEP_MS = 500;
    private static final int[] DIGIT_BUTTONS = {R.id.btn_flash_digits_1, R.id.btn_flash_digits_2,
            R.id.btn_flash_digits_3, R.id.btn_flash_digits_4};

    private int mode, level, digits, terms, totalMs;
    private boolean subtract;
    private View root;

    public static void open(Fragment host) {
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new FlashStartFragment())
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_flash_start, container, false);
        SubPageTopBar.setup(this, root, R.string.flash_title);
        Context context = requireContext();
        mode = FlashStore.mode(context);
        level = FlashLevels.get(FlashStore.lastLevel(context)).index();
        digits = FlashMaker.clamp(FlashStore.digits(context), FlashMaker.MIN_DIGITS, FlashMaker.MAX_DIGITS);
        terms = FlashMaker.clamp(FlashStore.terms(context), FlashMaker.MIN_TERMS, FlashMaker.MAX_TERMS);
        totalMs = FlashMaker.clampTotalMs(FlashStore.totalMs(context), terms);
        subtract = FlashStore.subtract(context);

        root.findViewById(R.id.card_flash_ladder).setOnClickListener(v -> setMode(FlashStore.MODE_LADDER));
        root.findViewById(R.id.card_flash_custom).setOnClickListener(v -> setMode(FlashStore.MODE_CUSTOM));
        root.findViewById(R.id.btn_flash_prev).setOnClickListener(v -> setLevel(level - 1));
        root.findViewById(R.id.btn_flash_next).setOnClickListener(v -> setLevel(level + 1));
        for (int i = 0; i < DIGIT_BUTTONS.length; i++) {
            int chosen = i + 1;
            root.findViewById(DIGIT_BUTTONS[i]).setOnClickListener(v -> {
                digits = chosen;
                render();
            });
        }
        root.findViewById(R.id.btn_flash_terms_minus).setOnClickListener(v -> setTerms(terms - 1));
        root.findViewById(R.id.btn_flash_terms_plus).setOnClickListener(v -> setTerms(terms + 1));
        root.findViewById(R.id.btn_flash_time_minus).setOnClickListener(v -> setTotalMs(totalMs - TIME_STEP_MS));
        root.findViewById(R.id.btn_flash_time_plus).setOnClickListener(v -> setTotalMs(totalMs + TIME_STEP_MS));
        root.findViewById(R.id.btn_flash_add).setOnClickListener(v -> {
            subtract = false;
            render();
        });
        root.findViewById(R.id.btn_flash_add_sub).setOnClickListener(v -> {
            subtract = true;
            render();
        });
        root.findViewById(R.id.btn_flash_start).setOnClickListener(v -> start());
        ((TextView) root.findViewById(R.id.txt_flash_note)).setText(
                getString(R.string.flash_note, FlashMaker.QUESTIONS));
        render();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Quay lại từ ván vừa chơi: kết quả bậc có thể đã đổi, hoặc đã bấm "Lên bậc sau" (bậc mới đã được lưu)
        level = FlashLevels.get(FlashStore.lastLevel(requireContext())).index();
        render();
    }

    @Override
    public void onPause() {
        super.onPause();
        save();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        root = null;
    }

    private void setMode(int newMode) {
        mode = newMode;
        render();
    }

    private void setLevel(int index) {
        level = FlashLevels.get(index).index();
        render();
    }

    private void setTerms(int value) {
        terms = FlashMaker.clamp(value, FlashMaker.MIN_TERMS, FlashMaker.MAX_TERMS);
        totalMs = FlashMaker.clampTotalMs(totalMs, terms);
        render();
    }

    private void setTotalMs(int value) {
        totalMs = FlashMaker.clampTotalMs(value, terms);
        render();
    }

    private void start() {
        save();
        if (mode == FlashStore.MODE_LADDER) {
            FlashPlayFragment.openLevel(this, level);
        } else {
            FlashPlayFragment.openCustom(this, digits, terms, totalMs, subtract);
        }
    }

    private void save() {
        FlashStore.saveChoice(requireContext(), mode, level, digits, terms, totalMs, subtract);
    }

    private void render() {
        if (root == null) return;
        boolean ladder = mode == FlashStore.MODE_LADDER;
        renderCard(R.id.card_flash_ladder, R.id.check_flash_ladder, ladder);
        renderCard(R.id.card_flash_custom, R.id.check_flash_custom, !ladder);
        root.findViewById(R.id.layout_flash_ladder).setVisibility(ladder ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.layout_flash_custom).setVisibility(ladder ? View.GONE : View.VISIBLE);
        if (ladder) {
            renderLadder();
        } else {
            renderCustom();
        }
    }

    private void renderLadder() {
        FlashLevels.Level l = FlashLevels.get(level);
        ((TextView) root.findViewById(R.id.txt_flash_level_name)).setText(levelName(requireContext(), l));
        ((TextView) root.findViewById(R.id.txt_flash_level_info)).setText(getString(R.string.flash_level_info,
                l.digits(), l.terms(), seconds(l.totalMs())));
        int best = FlashStore.best(requireContext(), level);
        TextView status = root.findViewById(R.id.txt_flash_level_status);
        if (best < 0) {
            status.setText(R.string.flash_status_none);
            status.setTextColor(0xFF8A7560);
        } else if (best >= FlashMaker.PASS) {
            status.setText(getString(R.string.flash_status_passed, best, FlashMaker.QUESTIONS));
            status.setTextColor(0xFF2E7D32);
        } else {
            status.setText(getString(R.string.flash_status_tried, best, FlashMaker.QUESTIONS, FlashMaker.PASS));
            status.setTextColor(0xFFC0631F);
        }
        enable(R.id.btn_flash_prev, level > 0);
        enable(R.id.btn_flash_next, level < FlashLevels.ALL.size() - 1);
    }

    private void renderCustom() {
        for (int i = 0; i < DIGIT_BUTTONS.length; i++) {
            select(DIGIT_BUTTONS[i], i + 1 == digits);
        }
        ((TextView) root.findViewById(R.id.txt_flash_terms)).setText(String.valueOf(terms));
        ((TextView) root.findViewById(R.id.txt_flash_time)).setText(
                getString(R.string.flash_seconds, seconds(totalMs)));
        ((TextView) root.findViewById(R.id.txt_flash_per_number)).setText(
                getString(R.string.flash_per_number, seconds(totalMs / (double) terms)));
        enable(R.id.btn_flash_terms_minus, terms > FlashMaker.MIN_TERMS);
        enable(R.id.btn_flash_terms_plus, terms < FlashMaker.MAX_TERMS);
        enable(R.id.btn_flash_time_minus, totalMs > terms * FlashLevels.MIN_CYCLE_MS);
        enable(R.id.btn_flash_time_plus, totalMs < terms * FlashMaker.MAX_CYCLE_MS);
        select(R.id.btn_flash_add, !subtract);
        select(R.id.btn_flash_add_sub, subtract);
    }

    private void renderCard(int cardId, int checkId, boolean on) {
        View card = root.findViewById(cardId);
        card.setBackgroundResource(on ? R.drawable.bg_soi_option_selected : R.drawable.bg_soi_option);
        card.setSelected(on);
        ((ImageView) root.findViewById(checkId)).setImageResource(
                on ? R.drawable.ic_soi_check : R.drawable.ic_soi_uncheck);
    }

    private void select(int id, boolean on) {
        TextView button = root.findViewById(id);
        button.setBackgroundResource(on ? R.drawable.bg_soi_column_selected : R.drawable.bg_soi_column);
        button.setTextColor(on ? 0xFFFFFFFF : 0xFF5C3A1E);
        button.setSelected(on);
    }

    private void enable(int id, boolean on) {
        View button = root.findViewById(id);
        button.setEnabled(on);
        button.setAlpha(on ? 1f : 0.35f);
    }

    // "15 kyu", "Shodan", "3 dan"
    static String levelName(Context context, FlashLevels.Level level) {
        if (level.kyu() > 0) return context.getString(R.string.flash_kyu, level.kyu());
        return level.dan() == 1 ? context.getString(R.string.flash_shodan)
                : context.getString(R.string.flash_dan, level.dan());
    }

    // 5000 → "5", 4500 → "4,5", 666.7 → "0,67" (theo ngôn ngữ máy)
    static String seconds(double millis) {
        NumberFormat format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(2);
        return format.format(Math.round(millis / 10.0) / 100.0);
    }
}

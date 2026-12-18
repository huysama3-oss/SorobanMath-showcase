package com.nguyenvanhuy.sorobanmath.games.pairs;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;
import com.nguyenvanhuy.sorobanmath.games.soi.SoiStartFragment;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Mini game Cặp Bạn Thân, màn chơi: một ván PairsMaker.QUESTIONS câu, loại cặp chọn ở PairsStartFragment.
// Mỗi câu là một phép đổi thiếu một chữ số (−4 = −10 + ?), chạm phím 1–9 là nhận luôn (luôn đủ 9 phím).
// Đúng: ô trống xanh, tự sang câu sau. Sai: phím vừa bấm đỏ, phím đúng xanh, ô trống hiện số đúng và một dòng
// nhắc cặp, bấm Tiếp mới sang câu sau; câu sai được hỏi lại sau vài câu (PairsMaker.missed).
// Đồng hồ chỉ chạy khi đang chờ trả lời. Hết ván: lớp kết quả (sao, câu đúng, thời gian, chuỗi dài nhất, các cặp
// hay sai của ván này), chỉ lưu kỷ lục tốt nhất (PairsStore)
public class PairsPlayFragment extends Fragment {

    private static final String ARG_SMALL = "small";
    private static final String ARG_BIG = "big";
    private static final long NEXT_DELAY_MS = 450; // trả lời đúng: chờ chừng ấy rồi sang câu sau
    private static final long TICK_MS = 500;
    private static final int FOCUS_PAIRS = 3;      // màn kết quả nêu nhiều nhất chừng ấy cặp hay sai

    private static final int RESULT_TODO = 0, RESULT_RIGHT = 1, RESULT_WRONG = 2;
    private static final int COLOR_NORMAL = 0xFF8B5A2B, COLOR_RIGHT = 0xFF2E7D32, COLOR_WRONG = 0xFFC62828,
            COLOR_OFF = 0xFFA8957A;
    private static final int COLOR_STAR_ON = 0xFFF2B632, COLOR_STAR_OFF = 0xFFE8DEC8;

    private static final int[] KEYS = {R.id.btn_pairs_key_1, R.id.btn_pairs_key_2, R.id.btn_pairs_key_3,
            R.id.btn_pairs_key_4, R.id.btn_pairs_key_5, R.id.btn_pairs_key_6, R.id.btn_pairs_key_7,
            R.id.btn_pairs_key_8, R.id.btn_pairs_key_9};
    private static final int[] STARS = {R.id.img_pairs_star_0, R.id.img_pairs_star_1, R.id.img_pairs_star_2};

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::onTick;
    private final Runnable advance = this::nextQuestion;

    private boolean small, big;
    private PairsMaker maker;
    private PairsMaker.Question question;
    private int index;
    private boolean accepting; // đang chờ trả lời

    // Kết quả ván
    private final int[] results = new int[PairsMaker.QUESTIONS];
    private final Map<String, Integer> missedPairs = new LinkedHashMap<>(); // "3 – 7" → số lần sai
    private int correct, streak, bestStreak;

    // Đồng hồ: thời gian đã chạy trước lần bấm giờ gần nhất, và lúc bắt đầu bấm giờ (-1 = đang dừng)
    private long elapsedBefore, runningSince = -1;

    private final TextView[] keys = new TextView[KEYS.length];
    private final View[] bars = new View[PairsMaker.QUESTIONS];
    private TextView txtProgress, txtStreak, txtTime, txtEquation, txtBlank, txtExplain, btnNext;
    private View layoutResult, root;

    public static void open(Fragment host, boolean small, boolean big) {
        PairsPlayFragment fragment = new PairsPlayFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_SMALL, small);
        args.putBoolean(ARG_BIG, big);
        fragment.setArguments(args);
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_pairs_play, container, false);
        root.setKeepScreenOn(AppSettings.isKeepScreenOn(requireContext()));
        small = requireArguments().getBoolean(ARG_SMALL);
        big = requireArguments().getBoolean(ARG_BIG);

        layoutResult = root.findViewById(R.id.layout_pairs_result);
        txtProgress = root.findViewById(R.id.txt_pairs_progress);
        txtStreak = root.findViewById(R.id.txt_pairs_streak);
        txtTime = root.findViewById(R.id.txt_pairs_time);
        txtEquation = root.findViewById(R.id.txt_pairs_equation);
        txtBlank = root.findViewById(R.id.txt_pairs_blank);
        txtExplain = root.findViewById(R.id.txt_pairs_explain);
        btnNext = root.findViewById(R.id.btn_pairs_next);
        btnNext.setText(getString(R.string.guide_lesson_next, getString(R.string.soi_next)));
        for (int i = 0; i < KEYS.length; i++) {
            int digit = i + 1;
            keys[i] = root.findViewById(KEYS[i]);
            keys[i].setText(String.valueOf(digit));
            keys[i].setOnClickListener(v -> onPick(digit));
        }
        buildProgressBars(root.findViewById(R.id.layout_pairs_progress));

        root.findViewById(R.id.btn_pairs_close).setOnClickListener(v -> leave());
        btnNext.setOnClickListener(v -> nextQuestion());
        root.findViewById(R.id.btn_pairs_again).setOnClickListener(v -> startGame());
        root.findViewById(R.id.btn_pairs_change).setOnClickListener(v -> leave());

        startGame();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (accepting) startClock();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopClock();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        root = null;
    }

    private void leave() {
        handler.removeCallbacksAndMessages(null);
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private void buildProgressBars(LinearLayout parent) {
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.setMarginStart(Math.round(2 * density));
            parent.addView(bars[i], lp);
        }
    }

    // ===================== Ván chơi =====================

    private void startGame() {
        handler.removeCallbacksAndMessages(null);
        maker = new PairsMaker(random, small, big);
        Arrays.fill(results, RESULT_TODO);
        missedPairs.clear();
        correct = streak = bestStreak = 0;
        elapsedBefore = 0;
        runningSince = -1;
        index = -1;
        layoutResult.setVisibility(View.GONE);
        nextQuestion();
    }

    private void nextQuestion() {
        handler.removeCallbacks(advance);
        if (root == null) return;
        index++;
        if (index >= PairsMaker.QUESTIONS) {
            finishGame();
            return;
        }
        question = maker.next();
        txtEquation.setText(question.prompt());
        showBlank("?", R.drawable.bg_soi_answer_off, COLOR_OFF);
        for (TextView key : keys) {
            styleKey(key, R.drawable.bg_soi_answer, COLOR_NORMAL);
            key.setEnabled(true);
        }
        txtExplain.setVisibility(View.INVISIBLE); // giữ chỗ để phép tính không nhảy khi hiện lời nhắc
        btnNext.setVisibility(View.INVISIBLE);
        renderStatus();
        accepting = true;
        if (isResumed()) startClock();
    }

    private void onPick(int digit) {
        if (!accepting || question == null) return;
        accepting = false;
        stopClock();
        int answer = question.answer();
        boolean right = digit == answer;
        results[index] = right ? RESULT_RIGHT : RESULT_WRONG;
        for (int i = 0; i < keys.length; i++) {
            int d = i + 1;
            styleKey(keys[i], d == answer ? R.drawable.bg_soi_answer_right
                            : d == digit ? R.drawable.bg_soi_answer_wrong : R.drawable.bg_soi_answer_off,
                    d == answer ? COLOR_RIGHT : d == digit ? COLOR_WRONG : COLOR_OFF);
            keys[i].setEnabled(false);
        }
        showBlank(String.valueOf(answer), R.drawable.bg_soi_answer_right, COLOR_RIGHT);
        AppSounds.playAnswer(right);

        if (right) {
            correct++;
            streak++;
            bestStreak = Math.max(bestStreak, streak);
            renderStatus();
            handler.postDelayed(advance, NEXT_DELAY_MS);
            return;
        }

        streak = 0;
        maker.missed(question);
        String pair = question.pairLow() + " – " + (question.base - question.pairLow());
        Integer times = missedPairs.get(pair);
        missedPairs.put(pair, times == null ? 1 : times + 1);
        renderStatus();
        txtExplain.setText(getString(R.string.pairs_hint, String.valueOf(question.number), String.valueOf(answer),
                String.valueOf(question.base)));
        txtExplain.setVisibility(View.VISIBLE);
        btnNext.setVisibility(View.VISIBLE);
    }

    private void showBlank(String text, int background, int color) {
        txtBlank.setText(text);
        txtBlank.setBackgroundResource(background);
        txtBlank.setTextColor(color);
    }

    private void styleKey(TextView key, int background, int color) {
        key.setBackgroundResource(background);
        key.setTextColor(color);
    }

    private void renderStatus() {
        txtProgress.setText(getString(R.string.soi_progress, Math.min(index + 1, PairsMaker.QUESTIONS),
                PairsMaker.QUESTIONS));
        for (int i = 0; i < bars.length; i++) {
            int r = results[i];
            bars[i].setBackgroundResource(r == RESULT_RIGHT ? R.drawable.bg_soi_progress_done
                    : r == RESULT_WRONG ? R.drawable.bg_soi_progress_wrong
                    : i == index ? R.drawable.bg_soi_progress_now : R.drawable.bg_soi_progress_todo);
        }
        txtStreak.setText(String.valueOf(streak));
        txtStreak.setTextColor(streak > 0 ? 0xFFC0631F : 0xFF8A7560);
        txtStreak.setAlpha(streak > 0 ? 1f : 0.6f);
        renderTime();
    }

    // ===================== Hết ván =====================

    private void finishGame() {
        stopClock();
        accepting = false;
        long millis = elapsed();
        boolean newRecord = PairsStore.record(requireContext(), small, big, correct, millis);
        int stars = PairsMaker.stars(correct, PairsMaker.QUESTIONS);
        AppSounds.playVictory();

        for (int i = 0; i < STARS.length; i++) {
            ((ImageView) root.findViewById(STARS[i])).setImageTintList(
                    ColorStateList.valueOf(i < stars ? COLOR_STAR_ON : COLOR_STAR_OFF));
        }
        root.findViewById(R.id.layout_pairs_stars).setContentDescription(stars + " / 3");
        root.findViewById(R.id.txt_pairs_new_record).setVisibility(newRecord ? View.VISIBLE : View.GONE);
        ((TextView) root.findViewById(R.id.txt_pairs_score)).setText(
                getString(R.string.soi_score, correct, PairsMaker.QUESTIONS));
        ((TextView) root.findViewById(R.id.txt_pairs_result_time)).setText(SoiStartFragment.formatTime(millis));
        ((TextView) root.findViewById(R.id.txt_pairs_result_streak)).setText(String.valueOf(bestStreak));

        // Các cặp sai nhiều nhất trong ván (không lưu lại)
        root.findViewById(R.id.layout_pairs_focus).setVisibility(missedPairs.isEmpty() ? View.GONE : View.VISIBLE);
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(missedPairs.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < Math.min(FOCUS_PAIRS, entries.size()); i++) {
            if (i > 0) list.append("     ");
            list.append(entries.get(i).getKey());
            if (entries.get(i).getValue() > 1) list.append(" (×").append(entries.get(i).getValue()).append(")");
        }
        ((TextView) root.findViewById(R.id.txt_pairs_focus_list)).setText(list);

        layoutResult.scrollTo(0, 0);
        layoutResult.setVisibility(View.VISIBLE);
        layoutResult.setAlpha(0f);
        layoutResult.animate().alpha(1f).setDuration(250).start();
    }

    // ===================== Đồng hồ =====================

    private void startClock() {
        if (runningSince >= 0) return;
        runningSince = SystemClock.uptimeMillis();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, TICK_MS);
    }

    private void stopClock() {
        if (runningSince >= 0) elapsedBefore += SystemClock.uptimeMillis() - runningSince;
        runningSince = -1;
        handler.removeCallbacks(tick);
        if (root != null) renderTime();
    }

    private long elapsed() {
        return elapsedBefore + (runningSince >= 0 ? SystemClock.uptimeMillis() - runningSince : 0);
    }

    private void onTick() {
        if (root == null || runningSince < 0) return;
        renderTime();
        handler.postDelayed(tick, TICK_MS);
    }

    private void renderTime() {
        txtTime.setText(SoiStartFragment.formatTime(elapsed()));
    }
}

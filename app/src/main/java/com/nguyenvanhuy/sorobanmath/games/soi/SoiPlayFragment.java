package com.nguyenvanhuy.sorobanmath.games.soi;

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
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

import java.util.Arrays;
import java.util.Random;

// Mini game Soi Bàn Tính, màn chơi: một ván SoiMaker.QUESTIONS câu, cách chơi và số cột chọn ở SoiStartFragment.
// Câu Đọc bàn tính: bàn tính lớn chỉ để xem, chọn 1 trong 4 số. Câu Tìm bàn tính: số lớn, chạm 1 trong 4 bàn tính.
// Ván Trộn: 5 câu mỗi loại xen kẽ (SoiMaker.mixedKinds), có nhãn loại câu, đổi loại thì nội dung hiện mờ dần lên.
// Chọn đúng: ô xanh, tiếng đúng, tự sang câu sau. Chọn sai: ô đỏ, ô đúng xanh, bàn tính hiện chữ số dưới từng cột,
// một dòng giải thích theo kiểu lỗi của đáp án vừa chọn, bấm Tiếp mới sang câu sau.
// Đồng hồ chỉ chạy khi đang chờ chọn (đọc giải thích, rời app không tính). Hết ván: lớp kết quả (sao, câu đúng,
// thời gian, chuỗi dài nhất, lỗi hay mắc nhất), ghi kỷ lục vào SoiStore
public class SoiPlayFragment extends Fragment {

    private static final String ARG_MODE = "mode";
    private static final String ARG_COLUMNS = "columns";
    private static final long NEXT_DELAY_MS = 700;  // chọn đúng: chờ chừng ấy rồi sang câu sau
    private static final long TICK_MS = 500;
    private static final long FADE_MS = 220;        // ván Trộn: đổi loại câu thì nội dung hiện mờ dần lên

    private static final int RESULT_TODO = 0, RESULT_RIGHT = 1, RESULT_WRONG = 2;
    private static final int COLOR_NORMAL = 0xFF8B5A2B, COLOR_RIGHT = 0xFF2E7D32, COLOR_WRONG = 0xFFC62828,
            COLOR_OFF = 0xFFA8957A;
    private static final int COLOR_STAR_ON = 0xFFF2B632, COLOR_STAR_OFF = 0xFFE8DEC8;

    private static final int[] ANSWERS = {R.id.btn_soi_answer_0, R.id.btn_soi_answer_1, R.id.btn_soi_answer_2,
            R.id.btn_soi_answer_3};
    private static final int[] CARDS = {R.id.card_soi_choice_0, R.id.card_soi_choice_1, R.id.card_soi_choice_2,
            R.id.card_soi_choice_3};
    private static final int[] CHOICE_ABACUS = {R.id.abacus_soi_choice_0, R.id.abacus_soi_choice_1,
            R.id.abacus_soi_choice_2, R.id.abacus_soi_choice_3};
    private static final int[] STARS = {R.id.img_soi_star_0, R.id.img_soi_star_1, R.id.img_soi_star_2};
    // Theo kiểu lỗi SoiMaker.MISTAKE_…: lời giải thích khi chọn sai, tên lỗi ở ô Cần soi kỹ
    private static final int[] HINTS = {R.string.soi_hint_count, R.string.soi_hint_upper, R.string.soi_hint_idle,
            R.string.soi_hint_one, R.string.soi_hint_other};
    private static final int[] FOCUS_NAMES = {R.string.soi_focus_count, R.string.soi_focus_upper,
            R.string.soi_focus_idle, R.string.soi_focus_one, R.string.soi_focus_other};

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::onTick;
    private final Runnable advance = this::nextQuestion;

    private int mode, columns;
    private SoiMaker maker;
    private int[] kinds;
    private int index;
    private SoiMaker.Question question;
    private boolean accepting; // đang chờ người chơi chọn

    // Kết quả ván
    private final int[] results = new int[SoiMaker.QUESTIONS];
    private final int[] rightByKind = new int[2], totalByKind = new int[2];
    private final int[] mistakeCounts = new int[SoiMaker.MISTAKES];
    private int correct, streak, bestStreak;

    // Đồng hồ: thời gian đã chạy trước lần bấm giờ gần nhất, và lúc bắt đầu bấm giờ (-1 = đang dừng)
    private long elapsedBefore, runningSince = -1;

    private View groupRead, groupFind, layoutAnswers, layoutResult;
    private AbacusView abacusRead;
    private final AbacusView[] choiceAbacus = new AbacusView[SoiMaker.CHOICES];
    private final TextView[] answerButtons = new TextView[SoiMaker.CHOICES];
    private final View[] cards = new View[SoiMaker.CHOICES];
    private final View[] bars = new View[SoiMaker.QUESTIONS];
    private TextView txtProgress, txtStreak, txtTime, txtKind, txtNumber, txtExplain, btnNext;
    private View root;

    public static void open(Fragment host, int mode, int columns) {
        SoiPlayFragment fragment = new SoiPlayFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_MODE, mode);
        args.putInt(ARG_COLUMNS, columns);
        fragment.setArguments(args);
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_soi_play, container, false);
        root.setKeepScreenOn(AppSettings.isKeepScreenOn(requireContext()));
        mode = requireArguments().getInt(ARG_MODE);
        columns = requireArguments().getInt(ARG_COLUMNS);

        groupRead = root.findViewById(R.id.group_soi_read);
        groupFind = root.findViewById(R.id.group_soi_find);
        layoutAnswers = root.findViewById(R.id.layout_soi_answers);
        layoutResult = root.findViewById(R.id.layout_soi_result);
        txtProgress = root.findViewById(R.id.txt_soi_progress);
        txtStreak = root.findViewById(R.id.txt_soi_streak);
        txtTime = root.findViewById(R.id.txt_soi_time);
        txtKind = root.findViewById(R.id.txt_soi_kind);
        txtNumber = root.findViewById(R.id.txt_soi_number);
        txtExplain = root.findViewById(R.id.txt_soi_explain);
        btnNext = root.findViewById(R.id.btn_soi_next);
        btnNext.setText(getString(R.string.guide_lesson_next, getString(R.string.soi_next)));

        abacusRead = root.findViewById(R.id.abacus_soi_read);
        setUpAbacus(abacusRead);
        for (int i = 0; i < SoiMaker.CHOICES; i++) {
            int chosen = i;
            choiceAbacus[i] = root.findViewById(CHOICE_ABACUS[i]);
            setUpAbacus(choiceAbacus[i]);
            cards[i] = root.findViewById(CARDS[i]);
            cards[i].setContentDescription(getString(R.string.soi_choice_abacus, i + 1));
            cards[i].setOnClickListener(v -> onPick(chosen));
            answerButtons[i] = root.findViewById(ANSWERS[i]);
            answerButtons[i].setOnClickListener(v -> onPick(chosen));
        }
        buildProgressBars(root.findViewById(R.id.layout_soi_progress));

        root.findViewById(R.id.btn_soi_close).setOnClickListener(v -> leave());
        btnNext.setOnClickListener(v -> nextQuestion());
        root.findViewById(R.id.btn_soi_again).setOnClickListener(v -> startGame());
        root.findViewById(R.id.btn_soi_change).setOnClickListener(v -> leave());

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

    private void setUpAbacus(AbacusView abacus) {
        abacus.setDisplayOnly(true);
        abacus.setFitFrame(true);
        abacus.setColumnsExact(columns);
    }

    private void buildProgressBars(LinearLayout parent) {
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.setMarginStart(Math.round(4 * density));
            parent.addView(bars[i], lp);
        }
    }

    // ===================== Ván chơi =====================

    private void startGame() {
        handler.removeCallbacksAndMessages(null);
        maker = new SoiMaker(random, columns);
        if (mode == SoiStore.MODE_MIXED) {
            kinds = SoiMaker.mixedKinds(random, SoiMaker.QUESTIONS);
        } else {
            kinds = new int[SoiMaker.QUESTIONS];
            Arrays.fill(kinds, mode == SoiStore.MODE_FIND ? SoiMaker.KIND_FIND : SoiMaker.KIND_READ);
        }
        Arrays.fill(results, RESULT_TODO);
        Arrays.fill(rightByKind, 0);
        Arrays.fill(totalByKind, 0);
        Arrays.fill(mistakeCounts, 0);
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
        if (index >= SoiMaker.QUESTIONS) {
            finishGame();
            return;
        }
        boolean kindChanged = question != null && index > 0 && question.kind != kinds[index];
        question = maker.next(kinds[index]);
        boolean read = question.kind == SoiMaker.KIND_READ;

        groupRead.setVisibility(read ? View.VISIBLE : View.GONE);
        groupFind.setVisibility(read ? View.GONE : View.VISIBLE);
        layoutAnswers.setVisibility(read ? View.VISIBLE : View.GONE);
        txtExplain.setVisibility(View.GONE);
        btnNext.setVisibility(View.GONE);

        if (read) {
            abacusRead.setShowDigits(false);
            abacusRead.setNumberNow(question.value);
            for (int i = 0; i < SoiMaker.CHOICES; i++) {
                answerButtons[i].setText(String.valueOf(question.choices[i]));
                styleAnswer(i, R.drawable.bg_soi_answer, COLOR_NORMAL);
                answerButtons[i].setEnabled(true);
            }
        } else {
            txtNumber.setText(String.valueOf(question.value));
            for (int i = 0; i < SoiMaker.CHOICES; i++) {
                choiceAbacus[i].setShowDigits(false);
                choiceAbacus[i].setNumberNow(question.choices[i]);
                cards[i].setBackgroundResource(R.drawable.bg_soi_answer);
                cards[i].setEnabled(true);
            }
        }

        // Ván Trộn: nhãn loại câu; đổi loại thì nội dung hiện mờ dần lên cho dễ nhận ra
        if (mode == SoiStore.MODE_MIXED) {
            txtKind.setVisibility(View.VISIBLE);
            txtKind.setText(read ? R.string.soi_mode_read : R.string.soi_mode_find);
            txtKind.setCompoundDrawablesRelativeWithIntrinsicBounds(read ? 0 : R.drawable.ic_soi_lens, 0, 0, 0);
        } else {
            txtKind.setVisibility(View.GONE);
        }
        if (kindChanged) {
            View content = root.findViewById(R.id.layout_soi_content);
            for (View v : new View[]{content, layoutAnswers, txtKind}) {
                v.setAlpha(0f);
                v.animate().alpha(1f).setDuration(FADE_MS).start();
            }
        }

        renderStatus();
        accepting = true;
        if (isResumed()) startClock();
    }

    private void onPick(int chosen) {
        if (!accepting || question == null) return;
        accepting = false;
        stopClock();
        boolean read = question.kind == SoiMaker.KIND_READ;
        boolean right = chosen == question.answer;
        totalByKind[question.kind]++;
        results[index] = right ? RESULT_RIGHT : RESULT_WRONG;

        // Ô vừa chọn và ô đúng nổi lên, các ô khác mờ đi
        for (int i = 0; i < SoiMaker.CHOICES; i++) {
            int background = i == question.answer ? R.drawable.bg_soi_answer_right
                    : i == chosen ? R.drawable.bg_soi_answer_wrong : R.drawable.bg_soi_answer_off;
            if (read) {
                styleAnswer(i, background, i == question.answer ? COLOR_RIGHT : i == chosen ? COLOR_WRONG : COLOR_OFF);
                answerButtons[i].setEnabled(false);
            } else {
                cards[i].setBackgroundResource(background);
                cards[i].setEnabled(false);
            }
        }

        if (right) {
            correct++;
            rightByKind[question.kind]++;
            streak++;
            bestStreak = Math.max(bestStreak, streak);
            AppSounds.playAnswer(true);
            renderStatus();
            handler.postDelayed(advance, NEXT_DELAY_MS);
            return;
        }

        streak = 0;
        int mistake = question.mistakes[chosen];
        if (mistake >= 0) mistakeCounts[mistake]++;
        AppSounds.playAnswer(false);
        renderStatus();
        // Chữ số dưới từng cột để thấy vì sao; câu Tìm thì hiện ở cả 4 bàn tính và nói bàn tính vừa chọn là số mấy
        String hint = getString(HINTS[Math.max(0, mistake)]);
        if (read) {
            abacusRead.setShowDigits(true);
            txtExplain.setText(hint);
        } else {
            for (AbacusView abacus : choiceAbacus) abacus.setShowDigits(true);
            txtExplain.setText(getString(R.string.soi_you_picked, String.valueOf(question.choices[chosen])) + "\n" + hint);
        }
        txtExplain.setVisibility(View.VISIBLE);
        btnNext.setVisibility(View.VISIBLE);
    }

    private void styleAnswer(int i, int background, int color) {
        answerButtons[i].setBackgroundResource(background);
        answerButtons[i].setTextColor(color);
    }

    private void renderStatus() {
        txtProgress.setText(getString(R.string.soi_progress, Math.min(index + 1, SoiMaker.QUESTIONS),
                SoiMaker.QUESTIONS));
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
        boolean newRecord = SoiStore.record(requireContext(), mode, columns, correct, millis);
        int stars = SoiMaker.stars(correct, SoiMaker.QUESTIONS);
        AppSounds.playVictory();

        for (int i = 0; i < STARS.length; i++) {
            ((ImageView) root.findViewById(STARS[i])).setImageTintList(
                    ColorStateList.valueOf(i < stars ? COLOR_STAR_ON : COLOR_STAR_OFF));
        }
        root.findViewById(R.id.layout_soi_stars).setContentDescription(stars + " / 3");
        root.findViewById(R.id.txt_soi_new_record).setVisibility(newRecord ? View.VISIBLE : View.GONE);
        ((TextView) root.findViewById(R.id.txt_soi_score)).setText(
                getString(R.string.soi_score, correct, SoiMaker.QUESTIONS));
        ((TextView) root.findViewById(R.id.txt_soi_result_time)).setText(SoiStartFragment.formatTime(millis));
        ((TextView) root.findViewById(R.id.txt_soi_result_streak)).setText(String.valueOf(bestStreak));

        // Ván Trộn: đúng bao nhiêu câu mỗi loại (đúng hết: nhãn xanh, còn sai: nhãn cam)
        boolean mixed = mode == SoiStore.MODE_MIXED;
        root.findViewById(R.id.layout_soi_by_kind).setVisibility(mixed ? View.VISIBLE : View.GONE);
        if (mixed) {
            chip(root.findViewById(R.id.txt_soi_by_read), R.string.soi_by_read, SoiMaker.KIND_READ);
            chip(root.findViewById(R.id.txt_soi_by_find), R.string.soi_by_find, SoiMaker.KIND_FIND);
        }

        // Lỗi hay mắc nhất (bằng nhau thì lấy lỗi đứng trước: lỗi về hạt trên đáng nhắc hơn)
        int focus = -1;
        for (int m = 0; m < SoiMaker.MISTAKES; m++) {
            if (mistakeCounts[m] > 0 && (focus < 0 || mistakeCounts[m] > mistakeCounts[focus])) focus = m;
        }
        root.findViewById(R.id.layout_soi_focus).setVisibility(focus >= 0 ? View.VISIBLE : View.GONE);
        if (focus >= 0) {
            ((TextView) root.findViewById(R.id.txt_soi_focus)).setText(
                    getString(R.string.soi_focus, getString(FOCUS_NAMES[focus]), mistakeCounts[focus]));
            ((TextView) root.findViewById(R.id.txt_soi_focus_tip)).setText(HINTS[focus]);
        }

        layoutResult.scrollTo(0, 0);
        layoutResult.setVisibility(View.VISIBLE);
        layoutResult.setAlpha(0f);
        layoutResult.animate().alpha(1f).setDuration(250).start();
    }

    private void chip(TextView view, int text, int kind) {
        boolean all = rightByKind[kind] == totalByKind[kind];
        view.setText(getString(text, rightByKind[kind], totalByKind[kind]));
        view.setBackgroundResource(all ? R.drawable.bg_soi_chip_good : R.drawable.bg_soi_chip_warn);
        view.setTextColor(all ? 0xFF2E7D32 : 0xFFA85A12);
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

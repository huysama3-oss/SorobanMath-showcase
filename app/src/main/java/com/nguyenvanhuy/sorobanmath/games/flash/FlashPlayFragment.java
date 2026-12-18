package com.nguyenvanhuy.sorobanmath.games.flash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;
import com.nguyenvanhuy.sorobanmath.common.KeypadManager;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

// Mini game Flash Anzan, màn chơi: một ván FlashMaker.QUESTIONS câu, theo một bậc của thang Nhật hoặc theo Tự chọn.
// Mỗi câu: cả trang mờ dần sang đen (kể cả dưới thanh trạng thái), đếm 3-2-1, rồi các số chớp lần lượt giữa màn
// đen (mỗi số kêu một tiếng gảy hạt); chớp xong trang mờ dần về nền kem, rồi mới
// hiện bàn phím để nhập tổng, không giới hạn thời gian. Đúng: tự sang câu sau. Sai: hiện đáp án và cả dãy số, bấm Tiếp.
// Tự chọn có thêm nút Xem lại để chớp lại câu vừa làm.
//
// Nhịp chớp theo khung hình (Choreographer) và tính từ mốc bắt đầu: ở mỗi khung hình suy ra đang ở số thứ mấy và đang
// hiện hay đang tắt, nên không bị lệch dồn như khi nối nhiều postDelayed. Mỗi chu kỳ = tổng thời gian / số lượng số,
// gồm phần hiện số và một khoảng tắt ngắn (FlashMaker.blankMs) để mắt tách được hai số liền nhau.
// Rời màn hình (onPause) giữa lúc chớp thì câu đó chớp lại từ đầu khi quay lại.
// Hết ván: thang Nhật đúng ≥ 7/10 là đỗ (lưu điểm tốt nhất từng bậc, FlashStore), có nút lên bậc sau
public class FlashPlayFragment extends Fragment implements KeypadManager.KeypadListener {

    private static final String ARG_LEVEL = "level", ARG_DIGITS = "digits", ARG_TERMS = "terms",
            ARG_TOTAL_MS = "total_ms", ARG_SUBTRACT = "subtract";

    private static final int COUNT_FROM = 3;            // đếm 3-2-1 trước mỗi câu
    private static final int SHOW_START = 100;          // trạng thái hiện chữ "Bắt đầu!" (100 + n là số đếm n)
    private static final int COUNT_STEP_MS = 450;
    private static final int COUNT_BLANK_MS = 120;      // tắt giữa hai số đếm
    private static final int LEAD_BLANK_MS = 350;       // tắt sau số 1, trước số đầu tiên của câu
    private static final long NEXT_DELAY_MS = 800;      // trả lời đúng: chờ chừng ấy rồi sang câu sau
    private static final int MAX_ANSWER_DIGITS = 9;
    private static final long FADE_MS = 250;            // trang mờ dần sang đen / về nền kem
    private static final float MAX_NUMBER_DP = 130f;    // cỡ chữ số lớn nhất trên màn đen
    private static final float DIGIT_EM = 0.62f;        // bề ngang một chữ số (tnum) hay dấu −, tính theo cỡ chữ
    private static final float NUMBER_FILL = 0.88f;     // số dài nhất chiếm tối đa chừng ấy bề ngang màn hình

    private static final int SHOW_BLANK = -1, SHOW_NONE = -2;
    private static final int RESULT_TODO = 0, RESULT_RIGHT = 1, RESULT_WRONG = 2;
    private static final int COLOR_NUMBER = 0xFFF4E9D2, COLOR_MINUS = 0xFFFFB74D, COLOR_COUNT = 0xFF4FC3F7;
    private static final int COLOR_RIGHT = 0xFF2E7D32, COLOR_WRONG = 0xFFC62828, COLOR_TYPING = 0xFF5C3A1E,
            COLOR_OFF = 0xFFA8957A;
    private static final int COLOR_PAGE = 0xFFF7F1E3;

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable advance = this::nextQuestion;
    private final Choreographer.FrameCallback frame = this::onFrame;

    // Ván: level >= 0 là thang Nhật, -1 là Tự chọn
    private int level = -1, digits, terms, totalMs;
    private float numberPx;   // cỡ chữ số của câu đang chớp (numberTextPx)
    private boolean subtract;

    private FlashMaker.Question question;
    private int index;
    private final int[] results = new int[FlashMaker.QUESTIONS];
    private int correct;
    private final StringBuilder typed = new StringBuilder();
    private boolean answering;

    // Đang chớp: mốc khung hình đầu (-1 = chưa có), thứ đang hiện (số thứ mấy, SHOW_BLANK, hoặc 100 + số đếm)
    private boolean flashing, replaying, restartOnResume;
    private long startNanos;
    private int shown, lastTicked;

    private final View[] bars = new View[FlashMaker.QUESTIONS];
    private TextView txtProgress, txtNumber, txtAnswer, txtExplain, btnNextQuestion;
    private View root, keypad, buttons, btnReplay, layoutResult, stage;
    private ValueAnimator fade;

    public static void openLevel(Fragment host, int level) {
        Bundle args = new Bundle();
        args.putInt(ARG_LEVEL, level);
        open(host, args);
    }

    public static void openCustom(Fragment host, int digits, int terms, int totalMs, boolean subtract) {
        Bundle args = new Bundle();
        args.putInt(ARG_LEVEL, -1);
        args.putInt(ARG_DIGITS, digits);
        args.putInt(ARG_TERMS, terms);
        args.putInt(ARG_TOTAL_MS, totalMs);
        args.putBoolean(ARG_SUBTRACT, subtract);
        open(host, args);
    }

    private static void open(Fragment host, Bundle args) {
        FlashPlayFragment fragment = new FlashPlayFragment();
        fragment.setArguments(args);
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_flash_play, container, false);
        root.setKeepScreenOn(AppSettings.isKeepScreenOn(requireContext()));
        Bundle args = requireArguments();
        level = args.getInt(ARG_LEVEL, -1);
        digits = args.getInt(ARG_DIGITS);
        terms = args.getInt(ARG_TERMS);
        totalMs = args.getInt(ARG_TOTAL_MS);
        subtract = args.getBoolean(ARG_SUBTRACT);

        txtProgress = root.findViewById(R.id.txt_flash_progress);
        txtNumber = root.findViewById(R.id.txt_flash_number);
        txtAnswer = root.findViewById(R.id.txt_flash_answer);
        txtExplain = root.findViewById(R.id.txt_flash_explain);
        buttons = root.findViewById(R.id.layout_flash_buttons);
        btnReplay = root.findViewById(R.id.btn_flash_replay);
        btnNextQuestion = root.findViewById(R.id.btn_flash_next_question);
        btnNextQuestion.setText(getString(R.string.guide_lesson_next, getString(R.string.soi_next)));
        layoutResult = root.findViewById(R.id.layout_flash_result);
        keypad = root.findViewById(R.id.keyboard_container);
        stage = root.findViewById(R.id.layout_flash_stage);
        new KeypadManager(keypad, this);
        buildProgressBars(root.findViewById(R.id.layout_flash_progress));

        root.findViewById(R.id.btn_flash_close).setOnClickListener(v -> leave());
        root.findViewById(R.id.btn_flash_stage_close).setOnClickListener(v -> leave());
        btnNextQuestion.setOnClickListener(v -> nextQuestion());
        btnReplay.setOnClickListener(v -> replay());
        root.findViewById(R.id.btn_flash_again).setOnClickListener(v -> startGame());
        root.findViewById(R.id.btn_flash_change).setOnClickListener(v -> leave());
        root.findViewById(R.id.btn_flash_go_next).setOnClickListener(v -> goNextLevel());

        renderLevelName();
        startGame();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (restartOnResume) {
            restartOnResume = false;
            startFlash(replaying);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (flashing) {
            stopFlash();
            restartOnResume = true;
        }
        // Đang mờ dở thì cho xong ngay: màn đen (sẽ chớp lại câu khi quay lại) hoặc nền kem kèm bàn phím / lời giải
        if (fade != null) fade.end();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelFade();
        stopFlash();
        handler.removeCallbacksAndMessages(null);
        root = null;
    }

    private void leave() {
        cancelFade();
        stopFlash();
        handler.removeCallbacksAndMessages(null);
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private boolean isLadder() {
        return level >= 0;
    }

    private void renderLevelName() {
        ((TextView) root.findViewById(R.id.txt_flash_level)).setText(isLadder()
                ? FlashStartFragment.levelName(requireContext(), FlashLevels.get(level))
                : getString(R.string.flash_custom));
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
        stopFlash();
        Arrays.fill(results, RESULT_TODO);
        correct = 0;
        index = -1;
        layoutResult.setVisibility(View.GONE);
        nextQuestion();
    }

    private void nextQuestion() {
        handler.removeCallbacks(advance);
        if (root == null) return;
        index++;
        if (index >= FlashMaker.QUESTIONS) {
            finishGame();
            return;
        }
        question = isLadder() ? FlashMaker.forLevel(FlashLevels.get(level), random)
                : FlashMaker.custom(digits, terms, subtract, random);
        renderProgress();
        startFlash(false);
    }

    private int questionTotalMs() {
        return isLadder() ? FlashLevels.get(level).totalMs() : totalMs;
    }

    // replay: Xem lại câu đã trả lời; chớp xong thì quay về phần lời giải thay vì hỏi đáp án
    private void startFlash(boolean replay) {
        replaying = replay;
        answering = false;
        keypad.setVisibility(View.GONE);
        txtAnswer.setVisibility(View.INVISIBLE);
        txtExplain.setVisibility(View.GONE);
        buttons.setVisibility(View.GONE);
        txtNumber.setText("");
        numberPx = numberTextPx();
        txtNumber.setTextSize(TypedValue.COMPLEX_UNIT_PX, numberPx);
        fadeStage(true, null);
        flashing = true;
        startNanos = -1;
        shown = SHOW_NONE;
        lastTicked = -1;
        Choreographer.getInstance().removeFrameCallback(frame);
        Choreographer.getInstance().postFrameCallback(frame);
    }

    private void stopFlash() {
        flashing = false;
        Choreographer.getInstance().removeFrameCallback(frame);
    }

    private void onFrame(long frameTimeNanos) {
        if (!flashing || root == null) return;
        if (startNanos < 0) startNanos = frameTimeNanos;
        double ms = (frameTimeNanos - startNanos) / 1_000_000.0;
        int state;
        int countEnd = (COUNT_FROM + 1) * COUNT_STEP_MS;   // 3, 2, 1 rồi "Bắt đầu!"
        if (ms < countEnd) {
            int step = (int) (ms / COUNT_STEP_MS);
            state = ms % COUNT_STEP_MS < COUNT_STEP_MS - COUNT_BLANK_MS ? 100 + COUNT_FROM - step : SHOW_BLANK;
        } else if (ms < countEnd + LEAD_BLANK_MS) {
            state = SHOW_BLANK;
        } else {
            List<Long> numbers = question.numbers();
            double cycle = questionTotalMs() / (double) numbers.size();
            double t = ms - countEnd - LEAD_BLANK_MS;
            int idx = (int) (t / cycle);
            if (idx >= numbers.size()) {
                stopFlash();
                txtNumber.setAlpha(0f);
                fadeStage(false, replaying ? this::showReview : this::showAnswerInput);
                return;
            }
            state = t % cycle < cycle - FlashMaker.blankMs((int) cycle) ? idx : SHOW_BLANK;
        }
        if (state != shown) {
            show(state);
            shown = state;
        }
        Choreographer.getInstance().postFrameCallback(frame);
    }

    // Chỉ đổi chữ và độ trong suốt (ô có kích thước cố định nên không phải đo lại bố cục giữa lúc chớp)
    private void show(int state) {
        if (state == SHOW_BLANK) {
            txtNumber.setAlpha(0f);
            return;
        }
        if (state == SHOW_START) {
            // Đo bề ngang thật (chữ Nhật/Hàn/Trung rộng gần gấp đôi chữ số) rồi thu nhỏ cho vừa màn hình
            String go = getString(R.string.flash_countdown_start);
            Paint paint = new Paint(txtNumber.getPaint());
            paint.setTextSize(numberPx);
            float maxWidth = getResources().getDisplayMetrics().widthPixels * NUMBER_FILL;
            float width = paint.measureText(go);
            txtNumber.setTextSize(TypedValue.COMPLEX_UNIT_PX, width > maxWidth ? numberPx * maxWidth / width : numberPx);
            txtNumber.setTextColor(COLOR_COUNT);
            txtNumber.setText(go);
        } else if (state > SHOW_START) {
            txtNumber.setTextColor(COLOR_COUNT);
            txtNumber.setText(String.valueOf(state - 100));
        } else {
            if (state == 0) txtNumber.setTextSize(TypedValue.COMPLEX_UNIT_PX, numberPx);
            long n = question.numbers().get(state);
            txtNumber.setTextColor(n < 0 ? COLOR_MINUS : COLOR_NUMBER);
            txtNumber.setText(formatTerm(n));
            if (state != lastTicked) {
                lastTicked = state;
                AppSounds.playFlashTick();
            }
        }
        txtNumber.setAlpha(1f);
    }

    // Cỡ chữ cho cả câu (đặt một lần trước khi chớp): số dài nhất, kể cả dấu −, vừa bề ngang màn hình
    private float numberTextPx() {
        int longest = 1;
        for (long n : question.numbers()) longest = Math.max(longest, formatTerm(n).length());
        float density = getResources().getDisplayMetrics().density;
        float fit = getResources().getDisplayMetrics().widthPixels * NUMBER_FILL / (longest * DIGIT_EM);
        return Math.min(MAX_NUMBER_DP * density, fit);
    }

    // ===================== Màn đen =====================

    // Mờ dần sang đen (dark) hoặc về nền kem; xong thì chạy then. Nền gốc đổi theo để phần dưới thanh trạng thái và
    // thanh điều hướng cũng đen; biểu tượng trên hai thanh đổi sáng / tối cho khớp
    private void fadeStage(boolean dark, @Nullable Runnable then) {
        cancelFade();
        float from = stage.getVisibility() == View.VISIBLE ? stage.getAlpha() : 0f;
        float to = dark ? 1f : 0f;
        stage.setVisibility(View.VISIBLE);
        applyDark(from);
        if (dark) lightSystemBars(false);
        ValueAnimator animator = ValueAnimator.ofFloat(from, to);
        animator.setDuration(Math.round(FADE_MS * Math.abs(to - from)));
        animator.addUpdateListener(a -> applyDark((float) a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                if (fade != animator || root == null) return; // đã bị huỷ
                fade = null;
                applyDark(to);
                if (!dark) {
                    stage.setVisibility(View.GONE);
                    lightSystemBars(true);
                }
                if (then != null) then.run();
            }
        });
        fade = animator;
        animator.start();
    }

    // Huỷ mà không chạy phần việc lúc xong
    private void cancelFade() {
        ValueAnimator old = fade;
        fade = null;
        if (old != null) old.cancel();
    }

    private void applyDark(float f) {
        stage.setAlpha(f);
        root.setBackgroundColor(ColorUtils.blendARGB(COLOR_PAGE, Color.BLACK, f));
    }

    private void lightSystemBars(boolean light) {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(requireActivity().getWindow(), root);
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
    }

    // ===================== Trả lời =====================

    private void showAnswerInput() {
        answering = true;
        typed.setLength(0);
        renderTyped();
        txtAnswer.setBackgroundResource(R.drawable.bg_soi_answer_off);
        txtAnswer.setVisibility(View.VISIBLE);
        keypad.setVisibility(View.VISIBLE);
    }

    private void renderTyped() {
        boolean empty = typed.length() == 0;
        txtAnswer.setText(empty ? "?" : typed);
        txtAnswer.setTextColor(empty ? COLOR_OFF : COLOR_TYPING);
    }

    @Override
    public void onNumberPress(String number) {
        if (!answering || typed.length() >= MAX_ANSWER_DIGITS) return;
        if (typed.length() == 1 && typed.charAt(0) == '0') typed.setLength(0);
        typed.append(number);
        AppSounds.playClick();
        renderTyped();
    }

    @Override
    public void onDeletePress() {
        if (!answering || typed.length() == 0) return;
        typed.setLength(typed.length() - 1);
        AppSounds.playClick();
        renderTyped();
    }

    @Override
    public void onEnterPress() {
        if (!answering || typed.length() == 0) return;
        answering = false;
        keypad.setVisibility(View.GONE);
        boolean right = Long.parseLong(typed.toString()) == question.answer();
        results[index] = right ? RESULT_RIGHT : RESULT_WRONG;
        if (right) correct++;
        AppSounds.playAnswer(right);
        txtAnswer.setBackgroundResource(right ? R.drawable.bg_soi_answer_right : R.drawable.bg_soi_answer_wrong);
        txtAnswer.setTextColor(right ? COLOR_RIGHT : COLOR_WRONG);
        renderProgress();
        if (right && !isLadder()) {
            showReview(); // Tự chọn: vẫn cho Xem lại
        } else if (right) {
            handler.postDelayed(advance, NEXT_DELAY_MS);
        } else {
            showReview();
        }
    }

    // Lời giải: đáp án và cả dãy số; nút Tiếp (và Xem lại ở Tự chọn)
    private void showReview() {
        txtAnswer.setVisibility(View.VISIBLE);
        boolean right = results[index] == RESULT_RIGHT;
        StringBuilder text = new StringBuilder(right ? getString(R.string.flash_right)
                : getString(R.string.flash_answer_was, String.valueOf(question.answer())));
        text.append('\n');
        List<Long> numbers = question.numbers();
        text.append(numbers.get(0));
        for (int i = 1; i < numbers.size(); i++) {
            long n = numbers.get(i);
            text.append(n < 0 ? " − " : " + ").append(Math.abs(n));
        }
        txtExplain.setText(text);
        txtExplain.setVisibility(View.VISIBLE);
        btnReplay.setVisibility(isLadder() ? View.GONE : View.VISIBLE);
        buttons.setVisibility(View.VISIBLE);
    }

    private void replay() {
        if (question == null || flashing) return;
        startFlash(true);
    }

    // −45 (dấu trừ thật, không phải gạch nối)
    private static String formatTerm(long n) {
        return n < 0 ? "−" + (-n) : String.valueOf(n);
    }

    private void renderProgress() {
        txtProgress.setText(getString(R.string.soi_progress, Math.min(index + 1, FlashMaker.QUESTIONS),
                FlashMaker.QUESTIONS));
        for (int i = 0; i < bars.length; i++) {
            int r = results[i];
            bars[i].setBackgroundResource(r == RESULT_RIGHT ? R.drawable.bg_soi_progress_done
                    : r == RESULT_WRONG ? R.drawable.bg_soi_progress_wrong
                    : i == index ? R.drawable.bg_soi_progress_now : R.drawable.bg_soi_progress_todo);
        }
    }

    // ===================== Hết ván =====================

    private void finishGame() {
        stopFlash();
        answering = false;
        keypad.setVisibility(View.GONE);
        TextView verdict = root.findViewById(R.id.txt_flash_verdict);
        TextView detail = root.findViewById(R.id.txt_flash_result_detail);
        TextView goNext = root.findViewById(R.id.btn_flash_go_next);
        boolean newRecord = false;
        goNext.setVisibility(View.GONE);

        if (isLadder()) {
            newRecord = FlashStore.record(requireContext(), level, correct);
            String name = FlashStartFragment.levelName(requireContext(), FlashLevels.get(level));
            switch (FlashMaker.verdict(correct)) {
                case 2 -> {
                    verdict.setText(R.string.flash_pass);
                    detail.setText(getString(R.string.flash_pass_detail, name));
                    if (level < FlashLevels.ALL.size() - 1) {
                        goNext.setText(getString(R.string.flash_go_next,
                                FlashStartFragment.levelName(requireContext(), FlashLevels.get(level + 1))));
                        goNext.setVisibility(View.VISIBLE);
                    }
                }
                case 1 -> {
                    verdict.setText(R.string.flash_near);
                    detail.setText(getString(R.string.flash_near_detail, FlashMaker.PASS, FlashMaker.QUESTIONS));
                }
                default -> {
                    verdict.setText(R.string.flash_fail);
                    detail.setText(R.string.flash_fail_detail);
                }
            }
            if (correct >= FlashMaker.NEAR_PASS) AppSounds.playVictory();
        } else {
            verdict.setText(R.string.soi_done);
            detail.setText(getString(R.string.flash_custom_detail, digits, terms,
                    FlashStartFragment.seconds(totalMs)));
            AppSounds.playVictory();
        }
        root.findViewById(R.id.txt_flash_new_record).setVisibility(newRecord ? View.VISIBLE : View.GONE);
        ((TextView) root.findViewById(R.id.txt_flash_score)).setText(
                getString(R.string.soi_score, correct, FlashMaker.QUESTIONS));

        layoutResult.scrollTo(0, 0);
        layoutResult.setVisibility(View.VISIBLE);
        layoutResult.setAlpha(0f);
        layoutResult.animate().alpha(1f).setDuration(250).start();
    }

    private void goNextLevel() {
        if (!isLadder() || level >= FlashLevels.ALL.size() - 1) return;
        level++;
        FlashStore.saveLevel(requireContext(), level);
        renderLevelName();
        startGame();
    }
}

package com.nguyenvanhuy.sorobanmath.practice;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.common.KeypadManager;
import com.nguyenvanhuy.sorobanmath.scores.LocalScores;
import com.nguyenvanhuy.sorobanmath.progress.PracticeStore;
import com.nguyenvanhuy.sorobanmath.progress.StepTracker;
import com.nguyenvanhuy.sorobanmath.question.LevelRamp;
import com.nguyenvanhuy.sorobanmath.question.Question;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;
import java.util.Set;

public class PlayFragment extends Fragment {

    private String userAnswer = ""; 
    private TextView txtQuestion, txtInfoHeader, txtQuestionNo, number;
    private AbacusView sorobanView;
    private View sorobanFrame;
    private LinearLayout layoutkey;
    private AnswerFeedback answerFeedback;
    // Chế độ đáp án theo bàn tính (bánh răng trên bàn tính): ô đáp án hiện số đang gảy,
    // bấm nút tích để nộp, không dùng bàn phím
    private boolean abacusAnswer = false;
    private View btnSubmitAnswer;
    // Có dùng bàn tính không (PracticeSettings.ANSWER_TYPE == 1). Đổi được ngay giữa ván bằng bánh răng (applyAbacusOn):
    // tắt thì ẩn bàn tính, bàn phím số luôn hiện
    private boolean abacusOn;
    private View btnAbacusSettings;

    // Thời gian hiện chữ Đúng/Sai trước khi sang câu tiếp theo
    private static final long FEEDBACK_CORRECT_MS = 800;
    private static final long FEEDBACK_WRONG_MS = 1400;
    // Hiệu ứng lật sang trang câu mới
    private static final long PAGE_OUT_MS = 220;
    private static final long PAGE_IN_MS = 300;
    // Nút tích hiện lại từ từ sau khi câu mới đã vào chỗ
    private static final long SUBMIT_FADE_IN_MS = 400;
    private View questionCard;
    private boolean showingFeedback = false;
    private long feedbackStartTime;
    private Runnable pendingAdvance;
    private long pendingAdvanceAt; // lúc sẽ sang câu tiếp (để tạm dừng giữa chừng rồi chạy tiếp phần còn lại)
    private boolean pageTurning = false;

    // Tạm dừng: che đề, đứng mọi đồng hồ; chạy tiếp khi bấm "Tiếp tục"
    private View pauseOverlay;
    private boolean paused = false;
    private boolean gameFinished = false;
    private long pausedAt;
    private long pendingAdvanceRemainingMs = -1;
    private long countdownEndAt;               // Thời gian: lúc hết giờ
    private long countdownRemainingMs = -1;
    private long perQuestionEndAt;             // Chuỗi: lúc hết giờ câu hiện tại (0 = không chạy)
    private long perQuestionRemainingMs = -1;

    private long correctAnswer = 0;
    private String currentQuestionText = "";
    private String previousInlineText = ""; // câu vừa ra (dạng một dòng, chưa đổi ký hiệu) để không ra lại
    
    // Quản lý trạng thái trò chơi
    private int correctCount = 0;
    private int questionCount = 0;
    
    private long startTime;
    private long questionStartTime; 
    
    private int timeRemaining = 60; // Thời gian: số giây còn lại
    private int timePerQuestion = 5; // Chuỗi: 5 giây mỗi câu
    private CountDownTimer countDownTimer;
    private CountDownTimer perQuestionTimer; // Hẹn giờ cho mỗi câu (Chuỗi)

    // Đồng hồ đếm thời gian đã chơi (Tốc độ, Tùy chọn "Số câu")
    private final Handler elapsedHandler = new Handler(Looper.getMainLooper());
    private final Runnable elapsedTick = new Runnable() {
        @Override
        public void run() {
            updateInfoHeader();
            elapsedHandler.postDelayed(this, 1000);
        }
    };
    
    // Sinh câu theo kỹ năng soroban (bộ sinh đề sinhde), xem QuestionMaker
    private final QuestionMaker questionMaker = new QuestionMaker(new Random(), false);
    // Hồ sơ điểm yếu của học sinh (lưu trên máy): ra đề nhắm vào điểm yếu, cập nhật sau mỗi câu
    private HoSoHocSinh studentProfile;
    private Question currentQuestion;
    // Ghi lại những gì em gảy trên bàn tính ở câu hiện tại để biết sai ở bước nào (null: không có bàn tính)
    private StepTracker stepTracker;
    
    private final ArrayList<HistoryItem> historyList = new ArrayList<>();

    // Tính chuỗi: trang kết quả riêng, lưu đề dạng xếp dọc
    protected boolean isMitori() {
        return ModeFragment.SELECTED_OPERATOR == 5;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Mọi phép dùng chung giao diện Tính chuỗi (đề xếp dọc, ô đáp án ngay dưới); bàn tính ẩn/hiện bằng code
        View view = inflater.inflate(R.layout.fragment_play_mitori, container, false);
        abacusOn = PracticeSettings.ANSWER_TYPE == 1;
        // Giữ màn hình sáng suốt ván chơi (bật/tắt trong Cài đặt), tự hết khi rời màn chơi
        view.setKeepScreenOn(AppSettings.isKeepScreenOn(requireContext()));

        txtInfoHeader = view.findViewById(R.id.txt_info_header);
        txtQuestion = view.findViewById(R.id.txt_question);
        txtQuestionNo = view.findViewById(R.id.txt_question_no);
        View btnDapan = view.findViewById(R.id.btn_dapan);
        GridLayout layoutKeypad = view.findViewById(R.id.my_keypad);
        layoutkey = view.findViewById(R.id.keyboard_container);
        sorobanView = view.findViewById(R.id.soroban_view);
        sorobanFrame = view.findViewById(R.id.soroban_frame);
        number = view.findViewById(R.id.tv_entered_number);
        questionCard = view.findViewById(R.id.question_card);
        // Màn đổi chiều cao (chia đôi màn hình…) thì tính lại cỡ chữ câu hỏi
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (fittedRootHeight != 0 && v.getHeight() != fittedRootHeight) v.post(this::fitQuestionText);
        });
        answerFeedback = new AnswerFeedback((ConstraintLayout) view);

        pauseOverlay = inflater.inflate(R.layout.layout_pause_overlay, (ViewGroup) view, false);
        ConstraintLayout.LayoutParams overlayLp = new ConstraintLayout.LayoutParams(0, 0);
        overlayLp.startToStart = overlayLp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        overlayLp.topToTop = overlayLp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        ((ViewGroup) view).addView(pauseOverlay, overlayLp);
        pauseOverlay.findViewById(R.id.btn_pause_resume).setOnClickListener(v -> resumeGame());
        pauseOverlay.findViewById(R.id.btn_pause_quit).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());

        studentProfile = PracticeStore.loadProfile(requireContext());
        if (sorobanView != null) {
            sorobanView.setOnBoardChangeListener(board -> {
                if (showingFeedback) return;
                if (stepTracker != null) stepTracker.observe(board);
                if (abacusAnswer) {
                    // Bỏ số 0 ở đầu; cả bàn về 0 thì hiện 0 (đáp án 0 vẫn nộp được)
                    userAnswer = board.replaceFirst("^0+(?=.)", "");
                    number.setText(userAnswer);
                }
            });
        }
        btnSubmitAnswer = view.findViewById(R.id.btn_submit_answer);
        if (btnSubmitAnswer != null) {
            btnSubmitAnswer.setOnClickListener(v -> {
                if (!paused && !showingFeedback && !userAnswer.isEmpty()) checkAnswerAndContinue(false);
            });
        }
        btnAbacusSettings = view.findViewById(R.id.btn_abacus_settings);
        sorobanView.setShowDigits(AppSettings.isPracticeDigits(requireContext()));
        btnAbacusSettings.setOnClickListener(v -> showAbacusSettings());

        startTime = System.currentTimeMillis();
        setupGameMode();
        generateNewQuestion();

        KeypadManager keypadManager = new KeypadManager(layoutKeypad, new KeypadManager.KeypadListener() {
            @Override
            public void onNumberPress(String numberr) {
                if (showingFeedback) return;
                userAnswer += numberr;
                number.setText(userAnswer);
            }

            @Override
            public void onDeletePress() {
                if (!showingFeedback && !userAnswer.isEmpty()) {
                    userAnswer = userAnswer.substring(0, userAnswer.length() - 1);
                    number.setText(userAnswer);
                }
            }

            @Override
            public void onEnterPress() {
                if (!paused && !showingFeedback && !userAnswer.isEmpty()) {
                    checkAnswerAndContinue(false); // false nghĩa là do người dùng bấm
                }
            }
        });

        // Có bàn tính: chạm ô đáp án để bật/tắt bàn phím (chế độ đáp án theo bàn tính thì không có bàn phím).
        // Không có bàn tính: bàn phím luôn hiện, chạm không làm gì
        btnDapan.setOnClickListener(v -> {
            if (abacusOn && !abacusAnswer) setKeypadVisible(layoutkey.getVisibility() != View.VISIBLE);
        });
        // Chạm chỗ trống bất kì (chạm rơi xuống layout gốc) để ẩn bàn phím;
        // bản thân bàn phím có clickable="true" nên bấm phím không bị ẩn
        view.setOnClickListener(v -> {
            if (abacusOn) setKeypadVisible(false);
        });
        applyAbacusOn(abacusOn);

        // Nút Đóng: tạm dừng trước (che đề, dừng đồng hồ), chọn Tiếp tục hoặc Thoát ở màn tạm dừng
        view.findViewById(R.id.btn_play_close).setOnClickListener(v -> pauseGame());
        // Nút Back của máy cũng vậy; đang tạm dừng thì Back là chơi tiếp (như đóng hộp thoại)
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (paused) resumeGame(); else pauseGame();
                    }
                });

        return view;
    }
    
    // Tốc độ, hoặc Tùy chọn "Số câu": làm đủ số câu, đếm thời gian đã chơi
    static boolean isQuestionCountMode() {
        return ModeFragment.PLAY_MODE == 1
                || (ModeFragment.PLAY_MODE == 4 && ModeFragment.CUSTOM_TYPE == 1);
    }

    // Thời gian, hoặc Tùy chọn "Thời gian": đếm ngược tổng thời gian, đếm số câu làm được
    static boolean isCountdownMode() {
        return ModeFragment.PLAY_MODE == 2
                || (ModeFragment.PLAY_MODE == 4 && ModeFragment.CUSTOM_TYPE == 2);
    }

    // Tốc độ: chỉ tính câu đúng, sai thì sang câu khác; đủ 10 câu đúng là xong, kỷ lục tính theo thời gian
    public static boolean isSpeedMode() {
        return ModeFragment.PLAY_MODE == 1;
    }

    public static int getTargetQuestions() {
        return ModeFragment.PLAY_MODE == 4 ? ModeFragment.CUSTOM_QUESTION_COUNT : 10;
    }

    // Điểm tối thiểu để một ván được tính kỷ lục. Tốc độ: phải đủ số câu đúng thì thời gian mới so được
    public static int minCountedScore() {
        return isSpeedMode() ? getTargetQuestions() : 0;
    }

    static int getTotalDurationSec() {
        return ModeFragment.PLAY_MODE == 4 ? ModeFragment.CUSTOM_TIME_MINUTES * 60 : 60;
    }

    // Mã lưu kết quả trên máy (kỷ lục, biểu đồ) ứng với cài đặt đang chọn; cách đặt tên mã xem LocalScores.boardKey
    public static String currentBoardKey() {
        return LocalScores.boardKey(
                ModeFragment.PLAY_MODE, ModeFragment.CUSTOM_TYPE, PracticeSettings.currentSetup(),
                isQuestionCountMode() ? getTargetQuestions() : null,
                isCountdownMode() ? getTotalDurationSec() : null);
    }

    private void setupGameMode() {
        if (isCountdownMode()) {
            // Thời gian: 60 giây; Tùy chọn: số phút đã chọn
            timeRemaining = getTotalDurationSec();
            startCountdown(getTotalDurationSec() * 1000L);
        } else if (isQuestionCountMode()) {
            elapsedHandler.post(elapsedTick);
        }
        updateInfoHeader();
    }

    // Thời gian: đếm ngược tổng thời gian còn lại (gọi lại với phần còn lại sau khi tạm dừng)
    private void startCountdown(long ms) {
        countdownEndAt = System.currentTimeMillis() + ms;
        countDownTimer = new CountDownTimer(ms, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeRemaining = (int) (millisUntilFinished / 1000);
                updateInfoHeader();
            }

            @Override
            public void onFinish() {
                timeRemaining = 0;
                finishGame();
            }
        }.start();
    }

    // Chuỗi: đếm ngược thời gian của câu hiện tại; đang tạm dừng thì để dành tới lúc chạy tiếp
    private void startPerQuestionTimer(long ms) {
        if (paused) {
            perQuestionRemainingMs = ms;
            return;
        }
        perQuestionEndAt = System.currentTimeMillis() + ms;
        perQuestionTimer = new CountDownTimer(ms, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timePerQuestion = (int) (millisUntilFinished / 1000);
                updateInfoHeader();
            }

            @Override
            public void onFinish() {
                perQuestionEndAt = 0;
                timePerQuestion = 0;
                checkAnswerAndContinue(true); // Gửi cờ true (Hết giờ)
            }
        }.start();
    }

    private void stopPerQuestionTimer() {
        if (perQuestionTimer != null) perQuestionTimer.cancel();
        perQuestionEndAt = 0;
    }

    // Tạm dừng (nút Đóng, hoặc tự động khi rời app): che đề, đứng mọi đồng hồ và hiệu ứng đang chờ
    private void pauseGame() {
        if (paused || gameFinished) return;
        paused = true;
        long now = System.currentTimeMillis();
        pausedAt = now;

        elapsedHandler.removeCallbacks(elapsedTick);
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countdownRemainingMs = Math.max(0, countdownEndAt - now);
        }
        if (perQuestionEndAt > 0) {
            perQuestionRemainingMs = Math.max(0, perQuestionEndAt - now);
            stopPerQuestionTimer();
        }
        if (pendingAdvance != null) {
            elapsedHandler.removeCallbacks(pendingAdvance);
            pendingAdvanceRemainingMs = Math.max(0, pendingAdvanceAt - now);
        }
        // Đang lật trang thì lật xong ngay (đề mới bị che, chưa tính giờ)
        questionCard.animate().cancel();
        if (pageTurning) turnToNewQuestion();
        questionCard.setTranslationX(0f);
        questionCard.setAlpha(1f);
        if (btnSubmitAnswer != null) {
            btnSubmitAnswer.animate().cancel();
            btnSubmitAnswer.setAlpha(1f);
        }

        pauseOverlay.setVisibility(View.VISIBLE);
    }

    // Bấm "Tiếp tục": bỏ che đề, chạy tiếp mọi đồng hồ từ chỗ đã dừng; thời gian tạm dừng không tính
    private void resumeGame() {
        if (!paused) return;
        paused = false;
        long pausedFor = System.currentTimeMillis() - pausedAt;
        startTime += pausedFor;
        questionStartTime += pausedFor;
        if (showingFeedback) feedbackStartTime += pausedFor;

        if (countdownRemainingMs >= 0) {
            startCountdown(countdownRemainingMs);
            countdownRemainingMs = -1;
        }
        if (perQuestionRemainingMs >= 0) {
            long ms = perQuestionRemainingMs;
            perQuestionRemainingMs = -1;
            startPerQuestionTimer(ms);
        }
        if (pendingAdvanceRemainingMs >= 0) {
            pendingAdvanceAt = System.currentTimeMillis() + pendingAdvanceRemainingMs;
            elapsedHandler.postDelayed(pendingAdvance, pendingAdvanceRemainingMs);
            pendingAdvanceRemainingMs = -1;
        }
        if (isQuestionCountMode() && !showingFeedback) elapsedHandler.post(elapsedTick);

        pauseOverlay.setVisibility(View.GONE);
    }

    @Override
    public void onPause() {
        super.onPause();
        // Rời app (bấm Home, có cuộc gọi...) thì tự tạm dừng; đóng màn chơi thì thôi
        if (!isRemoving()) pauseGame();
    }

    private void updateInfoHeader() {
        if (isQuestionCountMode()) {
            // Tốc độ: thời gian đã chơi, câu x/10 (Tùy chọn: x/số câu đã chọn)
            int elapsedSec = (int) ((System.currentTimeMillis() - startTime) / 1000);
            txtInfoHeader.setText(formatTime(elapsedSec));
            // Tốc độ: chỉ tăng khi trả lời đúng (sai thì số câu giữ nguyên, đề đổi sang câu khác)
            int current = isSpeedMode() ? correctCount : questionCount;
            txtQuestionNo.setText(getString(R.string.question_no_of, current + 1, getTargetQuestions()));
        } else if (isCountdownMode()) {
            // Thời gian: thời gian còn lại
            txtInfoHeader.setText(formatTime(timeRemaining));
            txtQuestionNo.setText(getString(R.string.question_no, questionCount + 1));
        } else if (ModeFragment.PLAY_MODE == 3) {
            // Chuỗi: giây còn lại của câu hiện tại, số câu đúng
            txtInfoHeader.setText(formatTime(timePerQuestion));
            txtQuestionNo.setText(getString(R.string.question_no_correct, questionCount + 1, correctCount));
        }
    }

    private String formatTime(int totalSec) {
        return AppFormat.timer(totalSec);
    }

    // Chạm ô đáp án: bàn phím hiện đè lên phía trên bàn tính (bàn tính vẫn giữ nguyên).
    // Cột câu hỏi trượt lên để ô đáp án nằm ngay trên bàn phím, phần đầu phép tính bị che cũng được.
    // Cỡ chữ câu hỏi không đổi khi bật/tắt bàn phím
    private void setKeypadVisible(boolean visible) {
        layoutkey.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (abacusOn && questionCard.getLayoutParams() instanceof ConstraintLayout.LayoutParams lp) {
            lp.bottomToTop = visible ? R.id.keyboard_container : R.id.soroban_frame;
            // Cột cao hơn chỗ trống thì dồn phần thừa lên trên (ô đáp án luôn sát bàn phím)
            lp.verticalBias = visible ? 1f : 0.5f;
            questionCard.setLayoutParams(lp);
        }
    }

    // Bật/tắt bàn tính ngay giữa ván (giữ câu đang làm, số câu, đồng hồ). Kỷ lục chung cho cả hai kiểu.
    //   Tắt: ẩn bàn tính, bàn phím số luôn hiện, cột câu hỏi và bánh răng neo trên bàn phím
    //   Bật: hiện bàn tính (về 0), ẩn bàn phím, cột câu hỏi và bánh răng neo trên bàn tính,
    //        khôi phục "Đáp án theo bàn tính" nếu đang bật trong tùy chọn
    private void applyAbacusOn(boolean on) {
        abacusOn = on;
        sorobanFrame.setVisibility(on ? View.VISIBLE : View.GONE);
        if (btnAbacusSettings.getLayoutParams() instanceof ConstraintLayout.LayoutParams gear) {
            gear.bottomToTop = on ? R.id.soroban_frame : R.id.keyboard_container;
            btnAbacusSettings.setLayoutParams(gear);
        }
        if (on) {
            sorobanView.reset();
            stepTracker = currentQuestion != null ? new StepTracker(currentQuestion) : null;
            setKeypadVisible(false);
            if (AppSettings.isPracticeAbacusAnswer(requireContext())) setAbacusAnswer(true);
        } else {
            if (abacusAnswer) setAbacusAnswer(false);
            stepTracker = null;
            setKeypadVisible(true);
            // Như màn bàn phím số: cột câu hỏi nằm giữa khoảng trống phía trên bàn phím
            if (questionCard.getLayoutParams() instanceof ConstraintLayout.LayoutParams lp) {
                lp.bottomToTop = R.id.keyboard_container;
                lp.verticalBias = 0.5f;
                questionCard.setLayoutParams(lp);
            }
        }
        // Chỗ trống cho câu hỏi thay đổi nên tính lại cỡ chữ
        if (currentQuestion != null) txtQuestion.post(() -> {
            if (getView() != null) fitQuestionText();
        });
    }

    // Bật/tắt chế độ đáp án theo bàn tính: bật thì ẩn bàn phím, hiện nút tích, ô đáp án lấy số đang gảy;
    // tắt thì xoá ô đáp án để nhập lại bằng bàn phím
    private void setAbacusAnswer(boolean on) {
        abacusAnswer = on;
        if (on) setKeypadVisible(false);
        if (btnSubmitAnswer != null) {
            btnSubmitAnswer.animate().cancel();
            btnSubmitAnswer.setAlpha(1f);
            btnSubmitAnswer.setVisibility(on ? View.VISIBLE : View.GONE);
        }
        if (!showingFeedback) {
            userAnswer = on && sorobanView != null
                    ? sorobanView.boardDigits().replaceFirst("^0+(?=.)", "") : "";
            // Bàn tính còn trống (chưa gảy) thì để ô đáp án trống như lúc mới vào câu
            if (on && userAnswer.equals("0")) userAnswer = "";
            number.setText(userAnswer);
        }
    }

    // Bánh răng (trên bàn tính, hoặc trên bàn phím khi tắt bàn tính): bật/tắt bàn tính,
    // hiện/tắt số dưới cột, bật/tắt đáp án theo bàn tính (lưu cho lần sau)
    private void showAbacusSettings() {
        Context context = requireContext();
        Dialog dialog = Dialogs.create(context, R.layout.dialog_practice_abacus, 0.85f);

        TextView btnDigits = dialog.findViewById(R.id.btn_practice_show_digits);
        TextView btnAnswer = dialog.findViewById(R.id.btn_practice_abacus_answer);
        TextView btnAbacus = dialog.findViewById(R.id.btn_practice_abacus_on);
        View rowDigits = dialog.findViewById(R.id.row_practice_show_digits);
        View rowAnswer = dialog.findViewById(R.id.row_practice_abacus_answer);
        dialog.findViewById(R.id.row_practice_abacus_on).setVisibility(View.VISIBLE);
        Runnable update = () -> {
            btnAbacus.setSelected(abacusOn);
            btnAbacus.setText(abacusOn ? R.string.on : R.string.off);
            // Tắt bàn tính thì 2 tùy chọn của bàn tính không dùng tới
            rowDigits.setVisibility(abacusOn ? View.VISIBLE : View.GONE);
            rowAnswer.setVisibility(abacusOn ? View.VISIBLE : View.GONE);
            boolean digitsOn = AppSettings.isPracticeDigits(context);
            btnDigits.setSelected(digitsOn);
            btnDigits.setText(digitsOn ? R.string.on : R.string.off);
            btnAnswer.setSelected(abacusAnswer);
            btnAnswer.setText(abacusAnswer ? R.string.on : R.string.off);
        };
        // Bàn tính: đổi ngay, chơi tiếp; ghi vào ANSWER_TYPE để trang cấp độ và ván sau cũng theo
        btnAbacus.setOnClickListener(v -> {
            PracticeSettings.ANSWER_TYPE = abacusOn ? 2 : 1;
            applyAbacusOn(!abacusOn);
            update.run();
        });
        btnDigits.setOnClickListener(v -> {
            boolean on = !AppSettings.isPracticeDigits(context);
            AppSettings.setPracticeDigits(context, on);
            sorobanView.setShowDigits(on);
            update.run();
        });
        btnAnswer.setOnClickListener(v -> {
            boolean on = !abacusAnswer;
            AppSettings.setPracticeAbacusAnswer(context, on);
            setAbacusAnswer(on);
            update.run();
        });
        update.run();
        dialog.findViewById(R.id.btn_practice_menu_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // isTimeOut = true nếu hệ thống tự gọi do hết giờ (Chuỗi)
    private void checkAnswerAndContinue(boolean isTimeOut) {
        stopPerQuestionTimer();
        
        long timeTakenMs = System.currentTimeMillis() - questionStartTime;
        double timeTakenSec = Math.round((timeTakenMs / 1000.0) * 10.0) / 10.0;
        
        boolean isCorrect = false;
        if (!isTimeOut && !userAnswer.isEmpty()) {
            // So sánh dạng chữ số (bỏ số 0 ở đầu) để nhập dài bao nhiêu cũng không bị lỗi tràn số
            String normalized = userAnswer.replaceFirst("^0+(?=.)", "");
            isCorrect = normalized.equals(String.valueOf(correctAnswer));
        }
        
        questionCount++;
        HistoryItem historyItem = new HistoryItem(currentQuestionText, isTimeOut ? "" : userAnswer, correctAnswer, isCorrect, timeTakenSec);
        historyItem.timedOut = isTimeOut;
        if (isMitori()) {
            // Tính chuỗi: lưu thêm dạng xếp dọc để trang kết quả vẽ lại đúng như đề
            historyItem.verticalQuestion = txtQuestion.getText().toString();
        }
        recordProgress(isCorrect, timeTakenMs);
        historyList.add(historyItem);

        if (isCorrect) correctCount++;

        // Chuỗi: sai là kết thúc; Tốc độ: đủ 10 câu đúng là xong; Tùy chọn "Số câu": đủ số câu đã chọn (tính cả câu sai)
        int done = isSpeedMode() ? correctCount : questionCount;
        boolean gameOver = (!isCorrect && ModeFragment.PLAY_MODE == 3)
                || (isQuestionCountMode() && done >= getTargetQuestions());

        // Hiện chữ Đúng/Sai một lúc (giữ nguyên đáp án vừa nhập), rồi mới sang câu tiếp theo
        if (!isTimeOut) AppSounds.playAnswer(isCorrect);
        if (isCorrect) {
            answerFeedback.show(true, getString(R.string.feedback_correct), null);
        } else {
            answerFeedback.show(false,
                    getString(isTimeOut ? R.string.time_up_toast : R.string.feedback_wrong),
                    getString(R.string.feedback_answer_is, String.valueOf(correctAnswer)));
        }
        showingFeedback = true;
        feedbackStartTime = System.currentTimeMillis();
        // Đồng hồ thời gian đã chơi đứng yên lúc hiện chữ, không tính vào thành tích
        elapsedHandler.removeCallbacks(elapsedTick);
        if (!isCorrect && !gameOver) {
            // Sai mà chưa hết ván: không tự sang câu, chờ em chọn Làm lại (câu này) hoặc Tiếp tục (câu mới)
            answerFeedback.showChoices(this::retryQuestion, () -> advanceAfterFeedback(false));
            return;
        }
        pendingAdvance = () -> advanceAfterFeedback(gameOver);
        long delay = isCorrect ? FEEDBACK_CORRECT_MS : FEEDBACK_WRONG_MS;
        pendingAdvanceAt = feedbackStartTime + delay;
        elapsedHandler.postDelayed(pendingAdvance, delay);
    }

    // Ghi câu vừa làm vào quá trình luyện tập trên máy: chẩn đoán bước sai từ bàn tính (nếu em có gảy),
    // cập nhật hồ sơ điểm yếu và tiến độ level
    private void recordProgress(boolean isCorrect, long timeTakenMs) {
        if (currentQuestion == null) return;
        PracticeStore.record(requireContext(), studentProfile, currentQuestion, isCorrect, timeTakenMs,
                StepTracker.blame(currentQuestion, isCorrect, stepTracker, studentProfile));
    }

    // Bấm "Làm lại" sau khi sai: làm lại đúng câu đó từ đầu (xoá ô đáp án, bàn tính về 0).
    // Lần sai vẫn được ghi; lần làm lại tính như một lượt mới (tính giờ lại từ đầu)
    private void retryQuestion() {
        answerFeedback.hide();
        resumeAfterFeedback();
        userAnswer = "";
        number.setText(userAnswer);
        if (sorobanView != null) sorobanView.reset();
        stepTracker = abacusOn ? new StepTracker(currentQuestion) : null;
        questionStartTime = System.currentTimeMillis();
        updateInfoHeader();
    }

    private void advanceAfterFeedback(boolean gameOver) {
        pendingAdvance = null;
        answerFeedback.hide();
        if (gameOver) {
            resumeAfterFeedback();
            finishGame();
            return;
        }

        if (abacusOn) setKeypadVisible(false);

        // Lật trang: thẻ câu cũ (kèm đáp án vừa nhập) trượt ra bên trái,
        // thẻ câu mới trượt vào từ bên phải
        pageTurning = true;
        float distance = ((View) questionCard.getParent()).getWidth();
        // Nút tích mờ dần cùng lúc thẻ câu cũ trượt đi, rồi hiện lại từ từ khi thẻ câu mới đã vào chỗ
        if (btnSubmitAnswer != null && btnSubmitAnswer.getVisibility() == View.VISIBLE) {
            btnSubmitAnswer.animate().cancel();
            btnSubmitAnswer.animate().alpha(0f).setStartDelay(0).setDuration(PAGE_OUT_MS)
                    .withEndAction(() -> btnSubmitAnswer.animate().alpha(1f)
                            .setStartDelay(PAGE_IN_MS).setDuration(SUBMIT_FADE_IN_MS).start())
                    .start();
        }
        questionCard.animate()
                .translationX(-distance).alpha(0f)
                .setDuration(PAGE_OUT_MS).setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    turnToNewQuestion();
                    questionCard.setTranslationX(distance);
                    questionCard.animate()
                            .translationX(0f).alpha(1f)
                            .setDuration(PAGE_IN_MS).setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                })
                .start();
    }

    // Cỡ chữ câu hỏi khi đủ chỗ (như layout). Tính chuỗi dài (tới 10 số) thu nhỏ chữ, khoảng cách dòng
    // và đệm trên dưới theo cùng tỉ lệ cho vừa khung, nhưng không dưới mức tối thiểu để vẫn đọc được
    private static final float QUESTION_TEXT_SP = 32f;
    private static final float QUESTION_MIN_TEXT_SP = 10f;
    private static final float QUESTION_LINE_EXTRA_DP = 6f;
    private static final float QUESTION_PAD_V_DP = 12f;
    private static final float QUESTION_MIN_PAD_V_DP = 4f;
    // Khoảng chừa thêm giữa cột câu hỏi và bàn tính / bàn phím
    private static final float QUESTION_GAP_DP = 16f;
    // Chiều cao màn lần tính trước: đổi kích thước (chia đôi màn hình…) thì tính lại
    private int fittedRootHeight;

    private boolean isLaidOut() {
        View root = getView();
        return root != null && root.getHeight() > 0 && txtQuestionNo != null && txtQuestionNo.getBottom() > 0;
    }

    // Thu nhỏ chữ câu hỏi để cả cột số và ô đáp án nằm gọn giữa nhãn số câu và bàn tính / bàn phím
    // đang hiện. Màn chưa đo xong thì chờ đo rồi tính lại
    private void fitQuestionText() {
        if (txtQuestion == null || questionCard == null) return;
        // Câu đầu được sinh ngay trong onCreateView (getView() còn null): chờ màn hiện và đo xong rồi tính
        View root = getView();
        if (root == null || !isLaidOut()) {
            txtQuestion.post(() -> {
                if (getView() != null) fitQuestionText();
            });
            return;
        }
        fittedRootHeight = root.getHeight();
        // Màn bàn tính: tính theo lúc bàn phím ẩn (bàn phím mở thì được che phép tính);
        // màn bàn phím số: bàn phím luôn hiện
        boolean keypad = !abacusOn;
        boolean soroban = abacusOn;
        // Máy rất thấp đang mở bàn phím: nhỏ tới mức tối thiểu vẫn chưa vừa thì cho cột câu hỏi lên sát
        // thanh trên cùng, dùng cả khoảng trống cạnh nhãn số câu (nhãn lệch trái, cột câu hỏi ở giữa)
        boolean useLabelRow = !applyQuestionSize(questionSpace(keypad, soroban, false));
        if (useLabelRow) applyQuestionSize(questionSpace(keypad, soroban, true));
        if (questionCard.getLayoutParams() instanceof ConstraintLayout.LayoutParams lp) {
            int topAnchor = useLabelRow ? R.id.play_top_bar : R.id.txt_question_no;
            if (lp.topToBottom != topAnchor) {
                lp.topToBottom = topAnchor;
                questionCard.setLayoutParams(lp);
            }
        }
        // Lần đo thử trong applyQuestionSize để lại chữ xếp theo bề rộng hẹp; xếp lại theo khung thật,
        // không thì số của câu đầu nằm lệch trái (lúc đó không có gì khác yêu cầu xếp lại màn)
        txtQuestion.requestLayout();
    }

    // Chiều cao (px) dành cho ô câu hỏi khi bàn phím / bàn tính hiện hay ẩn. Tính theo chiều cao của chúng
    // chứ không theo vị trí, vì ngay sau khi bật/tắt bàn phím màn chưa kịp xếp lại.
    // Bàn tính neo đáy màn hình, bàn phím neo lên trên bàn tính (bàn tính ẩn thì xuống đáy màn hình).
    // labelRow: tính từ thanh trên cùng (mép trên nhãn số câu) thay vì từ dưới nhãn số câu
    private int questionSpace(boolean keypad, boolean soroban, boolean labelRow) {
        View root = requireView();
        float density = getResources().getDisplayMetrics().density;
        // Màn chơi có đệm đáy chừa chỗ cho thanh điều hướng
        int bottom = root.getHeight() - root.getPaddingBottom();
        if (soroban && sorobanFrame != null) bottom -= getResources().getDimensionPixelSize(R.dimen.soroban_height);
        if (keypad && layoutkey != null) bottom -= keypadHeight(root.getWidth());
        View btnDapan = root.findViewById(R.id.btn_dapan);
        int answerBox = btnDapan.getHeight() > 0 ? btnDapan.getHeight() : Math.round(76 * density);
        if (btnDapan.getLayoutParams() instanceof ViewGroup.MarginLayoutParams mlp) answerBox += mlp.topMargin;
        int top = labelRow ? txtQuestionNo.getTop() : txtQuestionNo.getBottom();
        return bottom - top - answerBox - Math.round(QUESTION_GAP_DP * density);
    }

    private int keypadHeight(int width) {
        if (layoutkey.getVisibility() == View.VISIBLE && layoutkey.getHeight() > 0) return layoutkey.getHeight();
        layoutkey.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        return layoutkey.getMeasuredHeight();
    }

    // Đặt cỡ chữ lớn nhất (tối đa 32sp) để ô câu hỏi cao không quá available px. Đo đúng TextView
    // (kể cả phần đệm của font) nên không bị lệch. Trả về false nếu nhỏ tới mức tối thiểu vẫn chưa vừa
    private boolean applyQuestionSize(int available) {
        float density = getResources().getDisplayMetrics().density;
        int unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        float sp = QUESTION_TEXT_SP;
        while (true) {
            float scale = sp / QUESTION_TEXT_SP;
            int padV = Math.round(Math.max(QUESTION_MIN_PAD_V_DP, QUESTION_PAD_V_DP * scale) * density);
            txtQuestion.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sp);
            txtQuestion.setLineSpacing(QUESTION_LINE_EXTRA_DP * scale * density, 1f);
            txtQuestion.setPadding(txtQuestion.getPaddingLeft(), padV, txtQuestion.getPaddingRight(), padV);
            txtQuestion.measure(unspecified, unspecified);
            if (txtQuestion.getMeasuredHeight() <= available) return true;
            if (sp <= QUESTION_MIN_TEXT_SP) return false;
            sp -= 0.5f;
        }
    }

    // Câu mới: xoá ô đáp án, đưa bàn tính về trống, sinh đề mới
    private void turnToNewQuestion() {
        pageTurning = false;
        userAnswer = "";
        number.setText(userAnswer);
        if (sorobanView != null) sorobanView.reset();
        resumeAfterFeedback();
        generateNewQuestion();
        updateInfoHeader();
    }

    // Mở khoá bàn phím và chạy lại đồng hồ; thời gian hiện chữ + lật trang không tính vào thành tích
    private void resumeAfterFeedback() {
        showingFeedback = false;
        if (isQuestionCountMode()) {
            // Đang tạm dừng thì chỉ trừ tới lúc dừng; phần tạm dừng được trừ khi bấm "Tiếp tục"
            long until = paused ? pausedAt : System.currentTimeMillis();
            startTime += until - feedbackStartTime;
            if (!paused) elapsedHandler.post(elapsedTick);
        }
    }

    private void finishGame() {
        gameFinished = true;
        AppSounds.playVictory();
        elapsedHandler.removeCallbacks(elapsedTick);
        if (pendingAdvance != null) elapsedHandler.removeCallbacks(pendingAdvance);
        if (countDownTimer != null) countDownTimer.cancel();
        stopPerQuestionTimer();
        
        long totalTimeMs = System.currentTimeMillis() - startTime;
        double totalTimeTakenSec = 0;
        if (isCountdownMode()) {
            totalTimeTakenSec = getTotalDurationSec();
        } else {
            totalTimeTakenSec = Math.round((totalTimeMs / 1000.0) * 10.0) / 10.0;
        }
        submitScore(totalTimeMs);

        Bundle args = new Bundle();
        args.putInt("CORRECT", correctCount);
        args.putDouble("TOTAL_TIME_SEC", totalTimeTakenSec);
        args.putSerializable("HISTORY", historyList);

        // Tính chuỗi có trang kết quả riêng dạng lưới các cột số
        Fragment summaryFragment = isMitori() ? new MitoriSummaryFragment() : new SummaryFragment();
        summaryFragment.setArguments(args);

        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, summaryFragment)
                .commit();
    }

    // Lưu ván vừa chơi vào máy (kỷ lục, biểu đồ tiến bộ). Mọi chế độ đều lưu, kể cả Tùy chọn
    private void submitScore(long totalTimeMs) {
        if (questionCount == 0) return; // thoát ngay khi chưa làm câu nào thì không tính
        LocalScores.add(requireContext(), currentBoardKey(), correctCount, totalTimeMs);
    }

    // Không ra đáp án trùng với các câu đã ra trong ván, xem QuestionMaker.nextFresh
    private final ArrayDeque<Long> recentAnswers = new ArrayDeque<>();

    // Tiến độ trong màn (0 = câu đầu, 1 = khó nhất) để tăng dần độ khó (xem LevelRamp).
    // Theo số câu: câu thứ mấy trên tổng số câu (Tốc độ chỉ đếm câu đúng);
    // Thời gian, Chuỗi: đạt mức khó nhất ở câu thứ LevelRamp.OPEN_ENDED_QUESTIONS
    private double currentProgress() {
        if (isQuestionCountMode()) {
            return LevelRamp.progress(isSpeedMode() ? correctCount : questionCount, getTargetQuestions());
        }
        return LevelRamp.progress(questionCount, LevelRamp.OPEN_ENDED_QUESTIONS);
    }

    private void generateNewQuestion() {
        // Không ra lại câu vừa làm, tránh đáp án đã ra trong ván (QuestionMaker.nextFresh).
        // Tổng hợp: mỗi câu chọn ngẫu nhiên một phép trong các phép đã bật (PracticeSettings.MIXED_OPS).
        // Level 1–4: giai đoạn theo số câu đã làm đúng (LevelStages)
        Set<DiemLuyen> weakPoints = PracticeStore.weakPoints(studentProfile);
        Question question = questionMaker.nextFresh(PracticeSettings.currentSetup(), currentProgress(), correctCount,
                weakPoints, previousInlineText, recentAnswers);
        previousInlineText = question.inlineText();
        currentQuestionText = AppFormat.question(question.inlineText());
        QuestionMaker.remember(recentAnswers, question.answer());

        txtQuestion.setText(AppFormat.question(question.text()));
        fitQuestionText();
        correctAnswer = question.answer();
        currentQuestion = question;
        // Số cột bàn tính theo phép của từng câu (PracticeAbacus)
        if (sorobanView != null) {
            int columns = PracticeAbacus.columnsFor(question.operator(), PracticeSettings.currentSetup());
            if (columns != sorobanView.getColumns()) {
                sorobanView.setColumns(columns);
                sorobanView.reset();
            }
        }
        stepTracker = abacusOn ? new StepTracker(question) : null;
        
        questionStartTime = System.currentTimeMillis();
        
        // Chuỗi: đếm ngược 5 giây cho câu này
        if (ModeFragment.PLAY_MODE == 3) {
            timePerQuestion = 5;
            startPerQuestionTimer(5000);
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        elapsedHandler.removeCallbacks(elapsedTick);
        if (pendingAdvance != null) elapsedHandler.removeCallbacks(pendingAdvance);
        // Huỷ lật trang dở dang để không sinh câu mới sau khi đã rời màn chơi
        questionCard.animate().cancel();
        if (btnSubmitAnswer != null) btnSubmitAnswer.animate().cancel();
        if (countDownTimer != null) countDownTimer.cancel();
        if (perQuestionTimer != null) perQuestionTimer.cancel();
    }
}
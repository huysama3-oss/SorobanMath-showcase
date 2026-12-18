package com.nguyenvanhuy.sorobanmath.guide;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.SpannableString;
import android.text.StaticLayout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;

// Một bài Hướng dẫn (mở từ GuideFragment): nền giấy kẻ ô, bàn tính ở giữa có lớp
// chú thích (GuideOverlayView), hội thoại Sóc – Nhím trong khung giấy cuộn, nút Quay lại / Tiếp và chấm trang ở hàng dưới.
// Mỗi bước là một câu: tên người nói, chữ hiện dần (chạm khung để hiện hết, chạm lần nữa sang câu tiếp), nhân vật đang
// nói nhấp nháy miệng rồi đổi vẻ mặt theo mood. Bước gảy thử: bàn tính mở khoá, nút Tiếp mờ cho tới khi gảy đúng số đích
// (hoặc bấm Xem mẫu để app tự gảy); bước có hint thì đứng yên một lúc mới hiện gợi ý. Bước dẫn dắt (guided): chỉ gảy
// được đúng hạt ngón tay chỉ ở cột kế tiếp (cả cụm đi theo), nút Quay lại khoá và không có Xem mẫu cho tới khi gảy
// đúng (nút Đóng vẫn bấm được); bước hai chặng (via): nói xong câu thì sang trang nhắc chặng đầu "(xóa về 0)",
// xong chặng đầu thì sang trang nhắc chặng sau "(ghi số 8)", mỗi trang thay hẳn chữ trong khung.
// Nút ☰ góc phải: mục lục các đoạn của bài (Step.sec), chọn một đoạn là nhảy tới bước mở đầu đoạn đó.
// Nội dung bài trong GuideLessons
public class GuideLessonFragment extends Fragment {

    private static final String ARG_TOPIC = "topic";
    private static final String ARG_START = "start"; // bước bắt đầu (mở từ một đoạn trên trang Hướng dẫn)
    private static final String STATE_STEP = "step";

    private static final int COLOR_EQUATION = 0xFF8B5A2B;
    private static final int COLOR_DONE = 0xFF43A047;
    private static final int COLOR_CALC_BORDER = 0xFFCFC19B;
    private static final int COLOR_SOC = 0xFFA0703F;
    private static final int COLOR_NHIM = 0xFF7A5C44;
    private static final int COLOR_STAGE = 0xFF8B5A2B; // dòng nhắc từng chặng "(xóa về 0)"
    private static final Pattern SIGNED = Pattern.compile("[+−]\\d+");

    private static final long TYPE_DELAY = 28;     // ms mỗi chữ khi chữ hiện dần
    private static final int TALK_EVERY = 5;       // đổi khẩu hình sau mỗi chừng ấy chữ
    private static final long HINT_DELAY = 5000;   // đứng yên chừng ấy ms thì hiện gợi ý (Step.hint)
    private static final long GROW_START = 450;    // bàn tính mọc thêm cột: chờ hạt về 0 rồi mới mọc
    private static final long GROW_EVERY = 380;
    private static final long STAGE_DELAY = 1200;  // nói xong câu chính bao lâu thì sang trang nhắc chặng đầu
    private static final long PLAY_START = 900;    // bước có play: vào bước bao lâu thì bàn tính tự gảy số đầu
    private static final long PLAY_EVERY = 1100;   // rồi cứ chừng ấy ms gảy số tiếp theo
    private static final float GHOST_ALPHA = 0.3f; // bàn tính tưởng tượng (tính nhẩm): mờ đi
    private static final Object PLAY_TOKEN = new Object(); // các lần gảy tự động đang chờ, để Xem lại huỷ được

    // Ảnh nhân vật: [0] bình thường, [1] mở miệng (đang nói), [2] vui, [3] nháy mắt / cười
    private static final int[] SOC_IMG = {R.drawable.guide_soc1, R.drawable.guide_soc2,
            R.drawable.guide_soc3, R.drawable.guide_soc4};
    private static final int[] NHIM_IMG = {R.drawable.guide_nhim1, R.drawable.guide_nhim2,
            R.drawable.guide_nhim3, R.drawable.guide_nhim4};
    // Nhím thắc mắc: [0] nghĩ, [1] ngạc nhiên, [2] có dấu hỏi, [3] cười
    private static final int[] ASK_IMG = {R.drawable.guide_nhim_hoi1, R.drawable.guide_nhim_hoi2,
            R.drawable.guide_nhim_hoi3, R.drawable.guide_nhim_hoi4};

    private GuideLessons.Topic topic;
    private GuideLessons.Step[] steps;
    private long[] starts;
    private int current;
    private boolean solved;    // bước gảy thử đã gảy đúng
    private boolean applying;  // app đang tự đặt số cho bàn tính, không tính là người dùng gảy
    private boolean hintShown; // bước có hint: đã hiện gợi ý
    private boolean viaReached; // bước dẫn dắt hai chặng: đã gảy về số via (chặng đầu xong)
    private boolean motionPlayed; // chuyển động của bước đã chạy lần đầu (sau khi câu nói hiện hết)

    // Chữ đang hiện dần
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CharSequence line;
    private int shown;
    private boolean typing;
    private final Runnable typeTick = this::typeNext;
    private final Runnable showHint = this::onIdleHint;
    private final Runnable nextStage = this::showNextStagePage;
    private int stagePage;      // bước hai chặng: 0 = câu chính, 1 = trang "(xóa về 0)", 2 = trang "(ghi số 8)"
    // Câu dài hơn khung (cao cố định): chia trang. fullText = cả câu (kể cả chữ các bước cont trước đó),
    // pages = [đầu, cuối) từng trang trong fullText; firstPage = trang đầu có chữ của bước này
    private CharSequence fullText;
    private final List<int[]> pages = new ArrayList<>();
    private int page, firstPage;
    private View talkBox;

    private AbacusView abacus;
    private GuideOverlayView overlay;
    private GuideIllustrationView picture;
    private TextView tvProgress, tvEquation, tvCalc, tvSpeaker, tvText, tvStatus, tvMore, btnDemo, btnPrev, btnNext, btnReplay, btnReset;
    private ImageView ivSoc, ivNhim;
    private StepDotsView dots;
    private ObjectAnimator moreBlink;
    private PopupWindow toc;
    private long tocClosedAt; // bấm ☰ lúc mục lục đang mở: chạm đó đóng mục lục, không mở lại ngay

    public static GuideLessonFragment newInstance(int topic) {
        return newInstance(topic, 0);
    }

    // Mở bài ở bước startStep (bước đầu một đoạn), học tiếp bình thường tới hết bài
    public static GuideLessonFragment newInstance(int topic, int startStep) {
        GuideLessonFragment fragment = new GuideLessonFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TOPIC, topic);
        args.putInt(ARG_START, startStep);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_guide_lesson, container, false);
        topic = GuideLessons.TOPICS[requireArguments().getInt(ARG_TOPIC)];
        view.findViewById(R.id.btn_lesson_close).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
        steps = topic.steps;
        starts = GuideLessons.startValues(steps);
        current = savedInstanceState != null ? savedInstanceState.getInt(STATE_STEP)
                : Math.max(0, Math.min(requireArguments().getInt(ARG_START, 0), steps.length - 1));

        float density = getResources().getDisplayMetrics().density;
        view.setBackground(new GridPaperDrawable(22 * density, Math.max(1f, density)));
        View scroll = view.findViewById(R.id.layout_lesson_scroll);
        talkBox = scroll;
        scroll.setBackground(new ScrollPaperDrawable(density));
        scroll.setOnClickListener(v -> onScrollTapped());

        abacus = view.findViewById(R.id.abacus_lesson);
        abacus.setFitFrame(true); // bàn tính ít cột (bài Cơ bản mở đầu 1 cột) thu gọn vào giữa
        abacus.setColumnsExact(topic.columns);
        abacus.setDivider(topic.divider);
        abacus.setDimIdle(topic.dimIdle); // hạt không được tính mờ đi cho phép tính nổi bật
        abacus.setArrowBand(topic.hasArrows());
        view.findViewById(R.id.space_lesson_calc).setVisibility(topic.hasCalc() ? View.INVISIBLE : View.GONE);
        abacus.setOnBoardChangeListener(board -> onBoardChanged(Long.parseLong(board)));
        overlay = view.findViewById(R.id.overlay_lesson);
        overlay.attach(abacus);
        picture = view.findViewById(R.id.picture_lesson);
        picture.attach(abacus);

        tvProgress = view.findViewById(R.id.tv_lesson_progress);
        tvEquation = view.findViewById(R.id.tv_lesson_equation);
        tvCalc = view.findViewById(R.id.tv_lesson_calc);
        tvSpeaker = view.findViewById(R.id.tv_lesson_speaker);
        tvText = view.findViewById(R.id.tv_lesson_text);
        tvStatus = view.findViewById(R.id.tv_lesson_status);
        tvMore = view.findViewById(R.id.tv_lesson_more);
        btnDemo = view.findViewById(R.id.btn_lesson_demo);
        btnPrev = view.findViewById(R.id.btn_lesson_prev);
        btnNext = view.findViewById(R.id.btn_lesson_next);
        btnReplay = view.findViewById(R.id.btn_lesson_replay);
        btnReplay.setOnClickListener(v -> runMotion());
        btnReset = view.findViewById(R.id.btn_lesson_reset);
        btnReset.setOnClickListener(v -> resetBoard());
        ivSoc = view.findViewById(R.id.iv_lesson_squirrel);
        ivNhim = view.findViewById(R.id.iv_lesson_hedgehog);
        dots = view.findViewById(R.id.dots_lesson);
        btnPrev.setText(getString(R.string.guide_lesson_back, getString(R.string.guide_back)));
        View btnMenu = view.findViewById(R.id.btn_lesson_menu);
        btnMenu.setVisibility(topic.sections().length > 1 ? View.VISIBLE : View.GONE);
        btnMenu.setOnClickListener(v -> {
            if (SystemClock.uptimeMillis() - tocClosedAt > 250) showToc(v);
        });

        moreBlink = ObjectAnimator.ofFloat(tvMore, View.ALPHA, 1f, 0.25f);
        moreBlink.setDuration(600);
        moreBlink.setRepeatMode(ValueAnimator.REVERSE);
        moreBlink.setRepeatCount(ValueAnimator.INFINITE);

        btnPrev.setOnClickListener(v -> {
            if (stagePage == 0 && page > firstPage) showPage(page - 1, false);
            else if (current > 0) showStep(current - 1, true);
        });
        btnNext.setOnClickListener(v -> goNext());
        btnDemo.setOnClickListener(v -> abacus.showNumber(steps[current].target));

        // Bàn tính chỉ có cột sau khi đo xong kích thước, đặt số trước đó sẽ không có tác dụng
        abacus.post(() -> {
            if (abacus != null) showStep(current);
        });
        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_STEP, current);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (moreBlink != null) moreBlink.cancel();
        if (toc != null) toc.dismiss();
        abacus = null;
        overlay = null;
        picture = null;
        talkBox = null;
    }

    // Câu chính còn trang sau (chưa sang trang nhắc chặng)
    private boolean morePages() {
        return stagePage == 0 && page < pages.size() - 1;
    }

    private void goNext() {
        if (morePages()) {
            showPage(page + 1, true);
        } else if (current == steps.length - 1) {
            requireActivity().getSupportFragmentManager().popBackStack();
        } else if (!steps[current].interactive() || solved) {
            showStep(current + 1);
        }
    }

    // Chạm khung giấy cuộn: đang hiện chữ thì hiện hết câu, hiện xong rồi thì sang câu tiếp (nếu không phải chờ gảy)
    private void onScrollTapped() {
        GuideLessons.Step step = steps[current];
        if (typing) {
            finishTyping();
        } else if (morePages()) {
            showPage(page + 1, true);
        } else if (stagePage == 0 && step.viaText != 0 && !solved) {
            showNextStagePage(); // không chờ, sang ngay trang nhắc chặng đầu
        } else if (!step.interactive() || solved) {
            goNext();
        }
    }

    private void showStep(int index) {
        showStep(index, false);
    }

    // atEnd: quay lại từ bước sau thì mở sẵn trang cuối của câu, hiện hết chữ
    private void showStep(int index, boolean atEnd) {
        handler.removeCallbacksAndMessages(null);
        current = index;
        solved = false;
        hintShown = false;
        GuideLessons.Step step = steps[index];
        viaReached = step.via < 0 || starts[index] == step.via;

        // Số cột của bước; bước grow: bắt đầu 1 cột, hạt về số đầu bước rồi mọc dần từng cột bên trái
        int columns = step.columns > 0 ? step.columns : topic.columns;
        boolean grow = step.grow && columns > 1;
        int startColumns = grow ? 1 : columns;
        if (abacus.getColumns() != startColumns) abacus.setColumnsExact(startColumns);
        applying = true;
        abacus.showNumber(starts[index]);
        applying = false;
        if (grow) {
            for (int n = 2; n <= columns; n++) {
                int count = n;
                handler.postDelayed(() -> {
                    if (abacus == null) return;
                    abacus.setColumnsExact(count);
                    AppSounds.playBead();
                    updateLiveEquation();
                    overlay.invalidate();
                }, GROW_START + (n - 2) * GROW_EVERY);
            }
        }
        abacus.setHighlight(step.highlight, step.column);
        abacus.setMarkCounted(step.mark, step.markFrom, step.markTo, step.markRed);
        abacus.setArrows(step.input, step.output, step.inputLabel, step.outputLabel);
        abacus.setLocked(!step.interactive());
        abacus.setBeadFilter(step.guided && step.interactive() ? this::canTouchGuided : null);
        overlay.setStep(step);
        overlay.setGuideTarget(guideTarget());
        showPicture(step);
        btnReset.setVisibility(resettable(step) ? View.VISIBLE : View.GONE);

        tvProgress.setText(getString(R.string.guide_progress_titled, getString(topic.title), index + 1, steps.length));
        tvEquation.setTextColor(COLOR_EQUATION);
        if (topic.liveEquation) {
            updateLiveEquation();
        } else {
            tvEquation.setText(paintedEquation(step));
        }
        showCalc(step);

        dots.setSteps(steps.length, index);

        startLine(index, atEnd);
        if (step.hint != 0 && step.interactive()) handler.postDelayed(showHint, HINT_DELAY);
        renderTask();
    }

    // Bài Giới thiệu: hình minh hoạ thay chỗ bàn tính (Suanpan – Soroban, phép tính đặt dọc) hoặc mũi tên đè lên;
    // bàn tính mờ đi khi nói về bàn tính tưởng tượng; bàn tính tự gảy lần lượt các số của step.play
    // Chuyển động (bàn tính tự gảy, hình động) chờ câu nói hiện hết mới chạy, để người đọc xong chữ rồi xem;
    // nút ↻ Xem lại chạy lại từ đầu
    private void showPicture(GuideLessons.Step step) {
        picture.setStep(step);
        int kind = step.picture;
        boolean covers = kind == GuideIllustrationView.PICTURE_COMPARE || kind == GuideIllustrationView.PICTURE_WRITTEN
                || kind == GuideIllustrationView.PICTURE_HANDS;
        abacus.setVisibility(covers ? View.INVISIBLE : View.VISIBLE);
        abacus.animate().cancel();
        abacus.animate().alpha(step.ghost ? GHOST_ALPHA : 1f).setDuration(step.ghost ? 900 : 200).start();
        motionPlayed = false;
        btnReplay.setVisibility(View.GONE);
    }

    // Bước người học tự gảy không có tay chỉ (dễ gảy sai): có nút ↺ Đặt lại ở góc trái dưới bàn tính
    private boolean resettable(GuideLessons.Step step) {
        return step.interactive() && !step.guided;
    }

    // Đưa bàn tính về số đầu bước, như lúc mới vào bước (chặng via, gợi ý đếm lại từ đầu)
    private void resetBoard() {
        GuideLessons.Step step = steps[current];
        if (abacus == null || solved || !resettable(step)) return;
        applying = true;
        abacus.showNumber(starts[current]);
        applying = false;
        boolean wasReached = viaReached;
        viaReached = step.via < 0 || starts[current] == step.via;
        if (wasReached && !viaReached && step.targetText != 0) showStagePage(1);
        overlay.setGuideTarget(guideTarget());
        updateLiveEquation();
        overlay.invalidate();
        if (step.hint != 0 && !hintShown) {
            handler.removeCallbacks(showHint);
            handler.postDelayed(showHint, HINT_DELAY);
        }
        AppSounds.playBead();
    }

    private boolean hasMotion(GuideLessons.Step step) {
        return step.play.length > 0 || picture.animates();
    }

    private void runMotion() {
        GuideLessons.Step step = steps[current];
        if (!hasMotion(step)) return;
        motionPlayed = true;
        handler.removeCallbacksAndMessages(PLAY_TOKEN);
        applying = true;
        abacus.showNumber(starts[current]);
        applying = false;
        if (step.finish != null && !topic.liveEquation) {
            // Xem lại: trả dòng số và ô +/− về như lúc chưa gảy
            tvEquation.setTextColor(COLOR_EQUATION);
            tvEquation.setText(paintedEquation(step));
            abacus.setMarkCounted(step.mark, step.markFrom, step.markTo, step.markRed);
            abacus.setArrows(step.input, step.output, step.inputLabel, step.outputLabel);
        }
        picture.play();
        long now = SystemClock.uptimeMillis();
        for (int i = 0; i < step.play.length; i++) {
            long value = step.play[i];
            boolean last = i == step.play.length - 1;
            handler.postAtTime(() -> {
                if (abacus == null) return;
                applying = true;
                abacus.showNumber(value);
                applying = false;
                if (last && step.finish != null && !topic.liveEquation) {
                    // Máy gảy xong ví dụ: hiện kết quả như khi người dùng tự gảy đúng
                    tvEquation.setText(step.finish);
                    tvEquation.setTextColor(COLOR_DONE);
                    abacus.setMarkCounted(true);
                    abacus.setArrows(-1, -1);
                }
            }, PLAY_TOKEN, now + PLAY_START + i * PLAY_EVERY);
        }
        btnReplay.setVisibility(View.VISIBLE);
    }

    // ===================== Mục lục =====================

    // Các đoạn của bài xếp dọc ngay dưới nút ☰, mỗi đoạn một viên kem viền nâu (đoạn đang học: viên nâu),
    // không có tấm nền chung: nền popup trong suốt, chạm ra ngoài là đóng
    private void showToc(View anchor) {
        int[] sections = topic.sections();
        if (sections.length == 0) return;
        float dp = getResources().getDisplayMetrics().density;
        int here = 0;
        for (int i = 0; i < sections.length; i++) if (sections[i] <= current) here = i;

        LinearLayout list = new LinearLayout(requireContext());
        list.setOrientation(LinearLayout.VERTICAL);
        list.setGravity(Gravity.END);
        int pad = Math.round(6 * dp); // chừa chỗ cho bóng của từng viên
        list.setPadding(pad, 0, pad, pad);
        list.setClipToPadding(false);

        PopupWindow popup = new PopupWindow(list, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        for (int i = 0; i < sections.length; i++) {
            GuideLessons.Step step = steps[sections[i]];
            String title = (i + 1) + ". " + getString(step.section);
            boolean now = i == here;
            TextView item = new TextView(requireContext());
            item.setText(title);
            item.setTextSize(15);
            item.setTextColor(now ? Color.WHITE : 0xFF5C3A1E);
            item.setTypeface(null, now ? Typeface.BOLD : Typeface.NORMAL);
            item.setBackgroundResource(now ? R.drawable.bg_guide_toc_current : R.drawable.bg_guide_toc_item);
            item.setPadding(Math.round(16 * dp), Math.round(9 * dp), Math.round(16 * dp), Math.round(10 * dp));
            item.setMaxWidth(Math.round(290 * dp));
            item.setElevation(3 * dp);
            int index = sections[i];
            item.setOnClickListener(v -> {
                popup.dismiss();
                if (abacus != null) showStep(index);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Math.round(6 * dp);
            list.addView(item, lp);
            // Các viên rơi nhẹ xuống lần lượt
            item.setAlpha(0f);
            item.setTranslationY(-8 * dp);
            item.animate().alpha(1f).translationY(0f).setStartDelay(30L * i).setDuration(160).start();
        }

        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(0);
        popup.setOnDismissListener(() -> {
            tocClosedAt = SystemClock.uptimeMillis();
            if (toc == popup) toc = null;
        });
        toc = popup;
        // Mép phải thẳng với mép phải nút ☰ (trừ phần chừa bóng)
        popup.showAsDropDown(anchor, pad, Math.round(2 * dp), Gravity.END);
    }

    // ===================== Hội thoại =====================

    // Câu của bước; câu nối tiếp (cont) thì ghép sau chữ các bước trước, chữ cũ hiện sẵn, chỉ phần mới hiện dần.
    // Câu dài hơn khung thì chia trang, mở trang đầu có chữ của bước này (atEnd: trang cuối, hiện hết)
    private void startLine(int index, boolean atEnd) {
        GuideLessons.Step step = steps[index];
        int first = index;
        while (first > 0 && steps[first].append) first--;
        CharSequence text = "";
        int prefix = 0;
        for (int i = first; i <= index; i++) {
            CharSequence part = steps[i].arg != null ? getString(steps[i].text, steps[i].arg) : getText(steps[i].text);
            if (text.length() > 0) text = TextUtils.concat(text, joiner(text));
            if (i == index) prefix = text.length(); // chữ các bước trước (kể cả chỗ nối) hiện sẵn
            text = TextUtils.concat(text, part);
        }

        boolean soc = step.speaker == GuideLessons.SOC;
        tvSpeaker.setText(soc ? R.string.guide_name_soc : R.string.guide_name_nhim);
        tvSpeaker.setBackgroundTintList(ColorStateList.valueOf(soc ? COLOR_SOC : COLOR_NHIM));
        ((LinearLayout.LayoutParams) tvSpeaker.getLayoutParams()).gravity = soc ? Gravity.START : Gravity.END;
        tvSpeaker.requestLayout();
        focusSpeaker(step);

        stagePage = 0;
        fullText = text;
        paginate(text, textRoom(step));
        firstPage = 0;
        while (firstPage < pages.size() - 1 && pages.get(firstPage)[1] <= prefix) firstPage++;
        page = firstPage;
        if (atEnd) {
            showPage(pages.size() - 1, false);
        } else {
            line = text.subSequence(pages.get(page)[0], pages.get(page)[1]);
            shown = Math.max(0, prefix - pages.get(page)[0]);
            typing = true;
            typeNext();
        }
    }

    // Sang một trang của câu chính: type = hiện dần, không thì hiện hết ngay (quay lại trang trước)
    private void showPage(int index, boolean type) {
        handler.removeCallbacks(typeTick);
        handler.removeCallbacks(nextStage);
        page = index;
        line = fullText.subSequence(pages.get(index)[0], pages.get(index)[1]);
        shown = 0;
        typing = true;
        setTalkFrame(true);
        if (type) {
            typeNext();
            renderTask();
        } else {
            finishTyping();
        }
    }

    // Chiều cao dành cho chữ trong khung cao cố định: trừ tên người nói, và ở bước gảy thử cả dòng nhắc,
    // nút Xem mẫu (lấy dòng nhắc dài nhất trong các dòng có thể hiện) để trang không bị đè khi chúng hiện ra
    private int textRoom(GuideLessons.Step step) {
        if (talkBox == null || talkBox.getHeight() == 0) return Integer.MAX_VALUE;
        int room = talkBox.getHeight() - talkBox.getPaddingTop() - talkBox.getPaddingBottom()
                - outerHeight(tvSpeaker, tvSpeaker.getText()) - margins(tvText)
                - tvText.getPaddingTop() - tvText.getPaddingBottom();
        if (step.interactive()) {
            int status = Math.max(outerHeight(tvStatus, getText(R.string.guide_try)),
                    outerHeight(tvStatus, getText(R.string.guide_correct)));
            if (step.hint != 0) status = Math.max(status, outerHeight(tvStatus, getText(step.hint)));
            room -= status + outerHeight(btnDemo, btnDemo.getText());
        }
        return Math.max(room, tvText.getLineHeight());
    }

    // Chiều cao một dòng chữ nhỏ trong khung (tên người nói, dòng nhắc, nút) nếu hiện text, kể cả lề
    private int outerHeight(TextView view, CharSequence text) {
        int width = textWidth() - view.getPaddingLeft() - view.getPaddingRight();
        return layoutFor(view, text, width).getHeight() + view.getPaddingTop() + view.getPaddingBottom() + margins(view);
    }

    private static int margins(View view) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        return lp.topMargin + lp.bottomMargin;
    }

    private int textWidth() {
        return talkBox.getWidth() - talkBox.getPaddingLeft() - talkBox.getPaddingRight();
    }

    private static StaticLayout layoutFor(TextView view, CharSequence text, int width) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), view.getPaint(), Math.max(1, width))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(view.getLineSpacingExtra(), view.getLineSpacingMultiplier())
                .setIncludePad(view.getIncludeFontPadding())
                .setBreakStrategy(view.getBreakStrategy())
                .setHyphenationFrequency(view.getHyphenationFrequency())
                .build();
    }

    // Chia câu thành các trang vừa khung: mỗi trang lấy được càng nhiều câu trọn vẹn càng tốt; một câu dài quá
    // khung thì ngắt ở dấu phẩy, hai chấm, gạch ngang; vẫn quá thì ngắt theo dòng
    private void paginate(CharSequence text, int room) {
        pages.clear();
        int width = talkBox == null ? 0 : textWidth() - tvText.getPaddingLeft() - tvText.getPaddingRight();
        int start = skipSpaces(text, 0);
        if (width <= 0 || room == Integer.MAX_VALUE) {
            pages.add(new int[]{start, text.length()});
            return;
        }
        // Lượt đầu xếp càng nhiều càng tốt để biết cần mấy trang; lượt sau chia đều chữ cho chừng ấy trang
        // (tránh trang cuối chỉ còn một câu ngắn)
        splitPages(text, start, width, room, 0);
        int count = pages.size();
        if (count > 1) {
            pages.clear();
            splitPages(text, start, width, room, count);
        }
        if (pages.isEmpty()) pages.add(new int[]{0, text.length()});
    }

    // count > 0: mỗi trang nhắm khoảng (chữ còn lại / số trang còn lại), chọn chỗ ngắt gần mức đó nhất
    private void splitPages(CharSequence text, int start, int width, int room, int count) {
        while (start < text.length()) {
            int end = text.length();
            int left = count - pages.size();
            int target = count > 0 && left > 1 ? start + (text.length() - start) / left : -1;
            if (!fits(text, start, end, width, room) || target > 0) {
                end = bestBreak(text, start, width, room, true, target);
                if (end < 0) end = bestBreak(text, start, width, room, false, target);
                if (end < 0) {
                    StaticLayout layout = layoutFor(tvText, text.subSequence(start, text.length()), width);
                    int line = layout.getLineForVertical(room);
                    while (line > 0 && layout.getLineBottom(line) > room) line--;
                    end = start + Math.max(1, layout.getLineEnd(line));
                }
            }
            pages.add(new int[]{start, trimEnd(text, start, end)});
            start = skipSpaces(text, end);
        }
    }

    // Chỗ ngắt mà phần từ start tới đó còn vừa khung: xa nhất, hoặc gần target nhất (target ≥ 0);
    // sentence: cuối câu (. ! ? …), không thì dấu phẩy…
    private int bestBreak(CharSequence text, int start, int width, int room, boolean sentence, int target) {
        int best = -1;
        for (int i = start + 1; i < text.length(); i++) {
            char c = text.charAt(i - 1);
            boolean mark = sentence ? ".!?…。！？".indexOf(c) >= 0 : ",;:—，、；：".indexOf(c) >= 0;
            char next = text.charAt(i);
            if (!mark || !(Character.isWhitespace(next) || c >= 0x2E80)) continue;
            if (!fits(text, start, i, width, room)) break;
            if (target < 0 || best < 0 || Math.abs(i - target) <= Math.abs(best - target)) best = i;
        }
        return best;
    }

    private boolean fits(CharSequence text, int start, int end, int width, int room) {
        return layoutFor(tvText, text.subSequence(start, trimEnd(text, start, end)), width).getHeight() <= room;
    }

    private static int skipSpaces(CharSequence text, int at) {
        while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++;
        return at;
    }

    private static int trimEnd(CharSequence text, int start, int end) {
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) end--;
        return end;
    }

    // Bước hai chặng, câu chính đã nói xong: sang trang nhắc chặng đầu (chặng đầu xong sẵn thì sang thẳng chặng sau)
    private void showNextStagePage() {
        GuideLessons.Step step = steps[current];
        if (stagePage != 0 || step.viaText == 0 || solved) return;
        showStagePage(viaReached && step.targetText != 0 ? 2 : 1);
    }

    // Trang nhắc một chặng: thay hẳn chữ trong khung bằng dòng nhắc (chữ nâu đậm), hiện dần như câu nói
    private void showStagePage(int page) {
        GuideLessons.Step step = steps[current];
        handler.removeCallbacks(nextStage);
        handler.removeCallbacks(typeTick);
        stagePage = page;
        SpannableString s = new SpannableString(getString(page == 1 ? step.viaText : step.targetText));
        s.setSpan(new ForegroundColorSpan(COLOR_STAGE), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new StyleSpan(Typeface.BOLD), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        line = s;
        shown = 0;
        typing = true;
        setTalkFrame(true);
        typeNext();
        renderTask();
    }

    // Tiếng Việt, Anh…: nối hai câu bằng khoảng trắng; chữ Hán, Nhật (câu trước kết thúc bằng chữ / dấu CJK): nối liền
    private static CharSequence joiner(CharSequence before) {
        char last = before.charAt(before.length() - 1);
        return last >= 0x2E80 ? "" : " ";
    }

    private void typeNext() {
        if (line == null || tvText == null) return;
        if (shown >= line.length()) {
            finishTyping();
            return;
        }
        shown++;
        renderLine();
        if (shown % TALK_EVERY == 0) setTalkFrame((shown / TALK_EVERY) % 2 == 1);
        handler.postDelayed(typeTick, TYPE_DELAY);
    }

    private void finishTyping() {
        handler.removeCallbacks(typeTick);
        shown = line.length();
        typing = false;
        renderLine();
        restFace();
        renderTask();
        GuideLessons.Step step = steps[current];
        if (stagePage == 0 && !morePages() && step.viaText != 0 && !solved) handler.postDelayed(nextStage, STAGE_DELAY);
        if (!motionPlayed) runMotion();
    }

    // Phần chưa tới lượt hiện vẫn đặt sẵn nhưng trong suốt, để khung không co giãn khi chữ hiện dần
    private void renderLine() {
        SpannableStringBuilder text = new SpannableStringBuilder(line);
        if (shown < text.length()) {
            text.setSpan(new ForegroundColorSpan(0x00000000), shown, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        tvText.setText(text);
    }

    // Người đang nói: rõ, to hơn một chút và nhún nhẹ; người nghe: hơi mờ, nhỏ lại, vẻ mặt bình thường
    private void focusSpeaker(GuideLessons.Step step) {
        boolean soc = step.speaker == GuideLessons.SOC;
        ImageView talker = soc ? ivSoc : ivNhim, listener = soc ? ivNhim : ivSoc;
        listener.setImageResource(soc ? NHIM_IMG[0] : SOC_IMG[0]);
        listener.animate().alpha(0.8f).scaleX(0.94f).scaleY(0.94f).translationY(listenerOffset()).setDuration(200).start();
        talker.animate().alpha(1f).scaleX(1.06f).scaleY(1.06f).setDuration(200).start();
        float hop = -8 * getResources().getDisplayMetrics().density;
        talker.setTranslationY(listenerOffset());
        talker.animate().translationY(hop).setDuration(140).withEndAction(() ->
                talker.animate().translationY(listenerOffset()).setDuration(160).start()).start();
        setTalkFrame(true);
    }

    private float listenerOffset() {
        return 6 * getResources().getDisplayMetrics().density;
    }

    private int[] talkerImages(GuideLessons.Step step) {
        if (step.speaker == GuideLessons.SOC) return SOC_IMG;
        return step.speaker == GuideLessons.NHIM_ASK ? ASK_IMG : NHIM_IMG;
    }

    private ImageView talkerView(GuideLessons.Step step) {
        return step.speaker == GuideLessons.SOC ? ivSoc : ivNhim;
    }

    // Đang nói: luân phiên ảnh bình thường / mở miệng
    private void setTalkFrame(boolean open) {
        GuideLessons.Step step = steps[current];
        talkerView(step).setImageResource(talkerImages(step)[open ? 1 : 0]);
    }

    // Nói xong: vẻ mặt theo mood; Nhím thắc mắc: câu hỏi thì ảnh có dấu hỏi, câu khác thì ngạc nhiên
    private void restFace() {
        GuideLessons.Step step = steps[current];
        int frame;
        if (step.mood == GuideLessons.MOOD_HAPPY) frame = 2;
        else if (step.mood == GuideLessons.MOOD_WINK) frame = 3;
        else if (step.speaker == GuideLessons.NHIM_ASK) frame = endsWithQuestion(line) ? 2 : 1;
        else frame = 0;
        talkerView(step).setImageResource(talkerImages(step)[frame]);
    }

    private static boolean endsWithQuestion(CharSequence text) {
        String s = text.toString().trim();
        return s.endsWith("?") || s.endsWith("？");
    }

    // ===================== Gảy thử =====================

    // Số bước dẫn dắt đang hướng tới: bước hai chặng thì về số via trước, xong mới tới số đích
    private long guideTarget() {
        GuideLessons.Step step = steps[current];
        return viaReached ? step.target : step.via;
    }

    // Bước dẫn dắt: chỉ chạm được hạt cần gảy ở cột kế tiếp (từ trái sang phải) để ra số đang hướng tới
    private boolean canTouchGuided(int column, boolean upper, int index) {
        long goal = guideTarget();
        if (abacus == null || column != GuideLessons.nextColumn(abacus, goal)) return false;
        int target = GuideLessons.targetDigit(goal, abacus.getColumns(), column);
        int[] tap = GuideLessons.tapTarget(abacus.getDigit(column), target);
        // Chỉ đúng hạt ngón tay chỉ: gảy hạt đó thì cả cụm hạt cùng phía đi theo, nhả tay là cả cụm lên / xuống
        return tap != null && (tap[0] == 1) == upper && (upper || tap[1] == index);
    }

    // Bước gảy thử: nhắc gảy hạt / gợi ý / khen khi đúng, nút Tiếp chỉ sáng khi đã gảy đúng;
    // dấu ▼ ở góc khung khi câu đã hiện hết và chạm khung là đi tiếp được
    private void renderTask() {
        GuideLessons.Step step = steps[current];
        boolean waiting = step.interactive() && !solved;
        boolean holdHint = step.hint != 0 && waiting && !hintShown;
        // Bước có dòng nhắc từng chặng thì không cần thêm dòng "Gảy hạt…" (chỉ hiện lời khen khi xong)
        boolean stageLines = step.viaText != 0 && !solved;
        tvStatus.setVisibility(step.interactive() && !holdHint && !stageLines ? View.VISIBLE : View.GONE);
        tvStatus.setText(solved ? getText(R.string.guide_correct)
                : hintShown ? getText(step.hint) : getText(R.string.guide_try));
        tvStatus.setTextColor(solved ? COLOR_DONE : 0xFF5C3A1E);
        boolean guiding = waiting && step.guided;
        btnDemo.setVisibility(waiting && !holdHint && !guiding ? View.VISIBLE : View.GONE);
        // Câu còn trang sau: nút Tiếp, chạm khung sang trang tiếp, kể cả khi đang chờ gảy
        boolean pagesLeft = morePages();
        boolean nextOff = waiting && !pagesLeft;
        btnNext.setEnabled(!nextOff);
        btnNext.setAlpha(nextOff ? 0.4f : 1f);
        boolean done = current == steps.length - 1 && !pagesLeft;
        btnNext.setText(done ? getString(R.string.guide_lesson_done, getString(R.string.guide_done))
                : getString(R.string.guide_lesson_next, getString(R.string.guide_next)));
        btnPrev.setVisibility(current > 0 || (stagePage == 0 && page > firstPage) ? View.VISIBLE : View.INVISIBLE);
        btnPrev.setEnabled(!guiding);
        btnPrev.setAlpha(guiding ? 0.4f : 1f);

        boolean more = !typing && (pagesLeft || (!waiting && current < steps.length - 1));
        tvMore.setVisibility(more ? View.VISIBLE : View.INVISIBLE);
        if (more && !moreBlink.isStarted()) moreBlink.start();
        if (!more) moreBlink.cancel();
    }

    // Người dùng đứng yên lâu ở bước có gợi ý: hiện gợi ý (mờ dần lên) và nút Xem mẫu
    private void onIdleHint() {
        if (abacus == null || solved) return;
        hintShown = true;
        renderTask();
        tvStatus.setAlpha(0f);
        tvStatus.animate().alpha(1f).setDuration(500).start();
    }

    private void updateLiveEquation() {
        if (!topic.liveEquation || abacus == null) return;
        tvEquation.setText("= " + Long.parseLong(abacus.boardDigits()));
    }

    private void onBoardChanged(long value) {
        if (abacus == null) return;
        GuideLessons.Step step = steps[current];
        if (topic.liveEquation && !(solved && step.finish != null)) tvEquation.setText("= " + value);
        overlay.invalidate(); // chú thích theo số đang có (cột kế tiếp cần gảy)
        if (applying) return;
        if (step.hint != 0 && !solved && !hintShown) {
            // Người dùng đang gảy: chưa cần gợi ý, đếm lại thời gian đứng yên
            handler.removeCallbacks(showHint);
            handler.postDelayed(showHint, HINT_DELAY);
        }
        if (!viaReached && value == step.via) {
            // Xong chặng đầu (ví dụ đã xoá về 0): giờ hướng tới số đích
            viaReached = true;
            overlay.setGuideTarget(guideTarget());
            if (step.targetText != 0) showStagePage(2); // sang trang nhắc chặng sau
            return;
        }
        if (!step.interactive() || solved || !viaReached || value != step.target) return;
        solved = true;
        handler.removeCallbacks(showHint);
        btnReset.setVisibility(View.GONE);
        overlay.setSolved(true);
        abacus.setBeadFilter(null);
        // Gảy đúng rồi thì khoá bàn tính, người dùng chỉ còn bấm Tiếp sang bước sau (vào lại bước thì mở khoá)
        abacus.setLocked(true);
        AppSounds.playAnswer(true);
        if (step.finish != null) {
            // Gảy xong ví dụ: hiện kết quả trên dòng số lớn, tô vàng hạt kết quả, bỏ mũi tên và ô +/−
            tvEquation.setText(step.finish);
            abacus.setMarkCounted(true);
            abacus.setArrows(-1, -1);
        }
        tvEquation.setTextColor(COLOR_DONE);
        // Khen: sóc vui, nhím cười
        if (typing) finishTyping();
        ivSoc.setImageResource(SOC_IMG[2]);
        ivNhim.setImageResource(NHIM_IMG[2]);
        renderTask();
    }

    // ===================== Dòng số lớn, ô phép tính con =====================

    // Dòng số lớn, tô màu riêng các ký tự bước chỉ định (bài Chia: số đang chia, số chia)
    private CharSequence paintedEquation(GuideLessons.Step step) {
        if (step.equation == null) return "";
        SpannableString text = new SpannableString(step.equation);
        for (int i = 0; i + 1 < step.paint.length; i += 2) {
            int at = step.paint[i];
            if (at < 0 || at >= text.length()) continue;
            text.setSpan(new ForegroundColorSpan(step.paint[i + 1]), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    // Ô phép tính con dưới bàn tính: ước thương chữ đỏ bên phải (phía thương),
    // nhân lại để trừ chữ nâu bên trái (phía số bị chia); viền ô cùng màu chữ.
    // Bài Cộng, Trừ: ô ở giữa viền kem, trong chữ các số +… đỏ, −… nâu đậm
    private void showCalc(GuideLessons.Step step) {
        tvCalc.setVisibility(step.calc != null ? View.VISIBLE : View.INVISIBLE);
        if (step.calc == null) return;
        int color = step.calcCenter ? COLOR_EQUATION
                : step.calcLeft ? AbacusView.COLOR_ARROW_INPUT : AbacusView.COLOR_ARROW_OUTPUT;
        tvCalc.setText(step.calcCenter ? signColored(step.calc) : step.calc);
        tvCalc.setTextColor(color);
        if (tvCalc.getBackground() instanceof GradientDrawable) {
            float density = getResources().getDisplayMetrics().density;
            ((GradientDrawable) tvCalc.getBackground().mutate())
                    .setStroke(Math.round(2 * density), step.calcCenter ? COLOR_CALC_BORDER : color);
        }
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) tvCalc.getLayoutParams();
        // calcMirror (bài Chia kiểu Soroban: thương ở bên trái): ô đổi bên, màu giữ nguyên
        boolean left = step.calcLeft != step.calcMirror;
        // Nút ↻ Xem lại ở mép phải / ↺ Đặt lại ở mép trái: ô giữa lùi về phía còn lại cho khỏi bị nút che
        float center = hasMotion(step) ? 0.2f : resettable(step) ? 0.8f : 0.5f;
        params.horizontalBias = step.calcCenter ? center : left ? 0.12f : 0.88f;
        tvCalc.setLayoutParams(params);
    }

    // Tô "+số" đỏ, "−số" nâu đậm, cùng màu với ô và mũi tên trên bàn tính
    private static CharSequence signColored(String text) {
        SpannableString span = new SpannableString(text);
        Matcher m = SIGNED.matcher(text);
        while (m.find()) {
            int color = text.charAt(m.start()) == '+' ? AbacusView.COLOR_ARROW_OUTPUT : AbacusView.COLOR_ARROW_INPUT;
            span.setSpan(new ForegroundColorSpan(color), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return span;
    }
}

package com.nguyenvanhuy.sorobanmath.practice;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AnticipateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.nguyenvanhuy.sorobanmath.R;

// Chữ "Đúng rồi!" / "Sai mất rồi…" nổi lên giữa màn chơi sau mỗi câu (chữ to, viền đậm).
// Đúng: chữ đỏ hồng bật nảy ra và lắc lư; sai: chữ xanh rơi xuống, nảy rồi lắc đầu, kèm dòng đáp án đúng.
// Sai mà chưa hết ván: thêm hai nút Làm lại / Tiếp tục (showChoices) để em chọn, không tự sang câu.
final class AnswerFeedback {

    private static final int CORRECT_FILL = Color.parseColor("#FFE6EA");
    private static final int CORRECT_STROKE = Color.parseColor("#F0474F");
    private static final int WRONG_FILL = Color.parseColor("#E4E7FF");
    private static final int WRONG_STROKE = Color.parseColor("#1F2FE0");

    private final LinearLayout container;
    private final FrameLayout titleBox;
    private final TextView titleFill, titleStroke, subFill, subStroke;
    private final LinearLayout choices;
    private final FrameLayout btnRetry, btnNext;

    AnswerFeedback(ConstraintLayout parent) {
        container = new LinearLayout(parent.getContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setElevation(dp(24));
        container.setVisibility(View.GONE);
        // Không bắt chạm: chạm xuyên qua xuống màn chơi bên dưới
        container.setClickable(false);

        titleStroke = outlined(parent, 54, true);
        titleFill = outlined(parent, 54, false);
        titleBox = stack(parent, titleStroke, titleFill);
        subStroke = outlined(parent, 28, true);
        subFill = outlined(parent, 28, false);
        FrameLayout subBox = stack(parent, subStroke, subFill);
        container.addView(titleBox);
        container.addView(subBox);

        // Trả lời sai: hai nút Làm lại / Tiếp tục dưới dòng đáp án (ẩn khi không cần chọn)
        choices = new LinearLayout(parent.getContext());
        choices.setOrientation(LinearLayout.HORIZONTAL);
        choices.setGravity(Gravity.CENTER);
        choices.setVisibility(View.GONE);
        btnRetry = choiceButton(parent, R.string.feedback_retry);
        btnNext = choiceButton(parent, R.string.feedback_next);
        choices.addView(btnRetry);
        choices.addView(btnNext);
        LinearLayout.LayoutParams choicesLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        choicesLp.topMargin = (int) dp(12);
        container.addView(choices, choicesLp);

        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.WRAP_CONTENT, ConstraintLayout.LayoutParams.WRAP_CONTENT);
        lp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        parent.addView(container, lp);
    }

    // subtitle = null: chỉ hiện dòng chữ lớn
    void show(boolean correct, String title, String subtitle) {
        cancel();
        int fill = correct ? CORRECT_FILL : WRONG_FILL;
        int stroke = correct ? CORRECT_STROKE : WRONG_STROKE;
        setText(titleFill, titleStroke, title, fill, stroke);
        boolean hasSub = subtitle != null;
        subFill.setVisibility(hasSub ? View.VISIBLE : View.GONE);
        subStroke.setVisibility(hasSub ? View.VISIBLE : View.GONE);
        if (hasSub) setText(subFill, subStroke, subtitle, fill, stroke);

        View subBox = (View) subFill.getParent();
        choices.setVisibility(View.GONE);
        container.setVisibility(View.VISIBLE);
        container.setAlpha(1f);
        container.setScaleX(1f);
        container.setScaleY(1f);
        titleBox.setTranslationX(0f);
        titleBox.setRotation(0f);

        if (correct) {
            // Bật nảy từ nhỏ ra to, xoay nhẹ, rồi lắc lư vui vẻ
            titleBox.setScaleX(0.2f);
            titleBox.setScaleY(0.2f);
            titleBox.setRotation(-14f);
            titleBox.setTranslationY(0f);
            titleBox.animate().scaleX(1f).scaleY(1f).rotation(0f)
                    .setDuration(380).setInterpolator(new OvershootInterpolator(3.5f))
                    .withEndAction(() -> wiggle(titleBox, "rotation", 0f, 6f, -6f, 4f, -3f, 0f))
                    .start();
        } else {
            // Rơi từ trên xuống, nảy tưng tưng, rồi lắc đầu "không đúng đâu"
            titleBox.setScaleX(1f);
            titleBox.setScaleY(1f);
            titleBox.setTranslationY(-dp(120));
            titleBox.animate().translationY(0f)
                    .setDuration(520).setInterpolator(new BounceInterpolator())
                    .withEndAction(() -> wiggle(titleBox, "translationX",
                            0f, -dp(14), dp(14), -dp(9), dp(9), -dp(4), 0f))
                    .start();
            if (hasSub) {
                subBox.setAlpha(0f);
                subBox.setTranslationY(dp(16));
                subBox.animate().alpha(1f).translationY(0f)
                        .setStartDelay(380).setDuration(260).start();
            }
        }
    }

    // Gọi sau show(false, …): hiện hai nút Làm lại / Tiếp tục dưới dòng đáp án, hiện dần sau khi chữ đã rơi xong.
    // Bấm nút nào cũng chỉ chạy một lần
    void showChoices(Runnable onRetry, Runnable onNext) {
        choices.animate().cancel();
        choices.setVisibility(View.VISIBLE);
        choices.setAlpha(0f);
        choices.setTranslationY(dp(16));
        choices.animate().alpha(1f).translationY(0f).setStartDelay(520).setDuration(260).start();
        btnRetry.setOnClickListener(v -> {
            clearChoiceListeners();
            onRetry.run();
        });
        btnNext.setOnClickListener(v -> {
            clearChoiceListeners();
            onNext.run();
        });
    }

    private void clearChoiceListeners() {
        btnRetry.setOnClickListener(null);
        btnNext.setOnClickListener(null);
    }

    // Thu nhỏ và mờ dần rồi ẩn đi
    void hide() {
        if (container.getVisibility() != View.VISIBLE) return;
        container.animate().alpha(0f).scaleX(0.7f).scaleY(0.7f)
                .setDuration(180).setInterpolator(new AnticipateInterpolator())
                .withEndAction(() -> container.setVisibility(View.GONE))
                .start();
    }

    void cancel() {
        container.animate().cancel();
        titleBox.animate().cancel();
        ((View) subFill.getParent()).animate().cancel();
        choices.animate().cancel();
        clearChoiceListeners();
        container.setVisibility(View.GONE);
    }

    // Nút chữ viền đậm cùng kiểu với dòng chữ Sai / đáp án (xanh, viền xanh đậm), nhỏ hơn một chút,
    // có khung bo tròn mảnh cùng màu viền bao quanh; bấm thì hơi thu nhỏ
    private FrameLayout choiceButton(View parent, int textRes) {
        String text = parent.getContext().getString(textRes);
        TextView stroke = outlined(parent, 22, true);
        TextView fill = outlined(parent, 22, false);
        setText(fill, stroke, text, WRONG_FILL, WRONG_STROKE);
        FrameLayout b = stack(parent, stroke, fill);
        b.setClickable(true);
        b.setFocusable(true);
        b.setContentDescription(text);
        GradientDrawable ring = new GradientDrawable();
        ring.setCornerRadius(dp(100));
        ring.setStroke((int) dp(2.5f), WRONG_STROKE);
        b.setBackground(ring);
        b.setPadding((int) dp(8), (int) dp(2), (int) dp(8), (int) dp(4));
        StateListAnimator press = new StateListAnimator();
        press.addState(new int[]{android.R.attr.state_pressed}, scaleTo(b, 0.88f));
        press.addState(new int[0], scaleTo(b, 1f));
        b.setStateListAnimator(press);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = lp.rightMargin = (int) dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private static ObjectAnimator scaleTo(View v, float scale) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, scale),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, scale));
        a.setDuration(90);
        return a;
    }

    private static void wiggle(View v, String property, float... values) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, property, values);
        a.setDuration(420);
        a.start();
    }

    private static void setText(TextView fillView, TextView strokeView, String text, int fill, int stroke) {
        fillView.setText(text);
        fillView.setTextColor(fill);
        strokeView.setText(text);
        strokeView.setTextColor(stroke);
    }

    // Hai lớp chữ chồng lên nhau: lớp dưới vẽ viền dày, lớp trên tô màu ruột
    private static FrameLayout stack(View parent, TextView back, TextView front) {
        FrameLayout box = new FrameLayout(parent.getContext());
        box.addView(back);
        box.addView(front);
        return box;
    }

    private TextView outlined(View parent, int sizeSp, boolean isStroke) {
        TextView tv = new TextView(parent.getContext());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setMaxLines(1);
        tv.setGravity(Gravity.CENTER);
        // Chừa chỗ cho nét viền khỏi bị cắt
        int pad = (int) dp(8);
        tv.setPadding(pad, 0, pad, 0);
        if (isStroke) {
            Paint p = tv.getPaint();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(dp(sizeSp >= 40 ? 9 : sizeSp >= 26 ? 6 : 5));
        }
        return tv;
    }

    private float dp(float v) {
        return v * container.getResources().getDisplayMetrics().density;
    }
}

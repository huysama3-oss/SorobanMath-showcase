package com.nguyenvanhuy.sorobanmath.guide;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;

// Hình minh hoạ của bài Giới thiệu, nằm đúng chỗ bàn tính (cùng khung với abacus_lesson):
// - PICTURE_COMPARE: bàn tính Suanpan (2 hạt trên, 5 hạt dưới) cạnh Soroban (1 – 4); counts: ghi số hạt mỗi ngăn;
//   shrink: hạt thừa của Suanpan mờ dần, khung co lại còn 1 – 4 như Soroban. Bàn tính thật ẩn đi.
// - PICTURE_WRITTEN: phép tính đặt dọc trên giấy, tính từ phải sang trái (hàng đơn vị trước, nhớ 1 ghi nhỏ phía
//   trên hàng chục); read: thêm mũi tên xanh đọc kết quả từ trái sang phải. Bàn tính thật ẩn đi.
// - PICTURE_LTR: mũi tên xanh chạy từ trái sang phải phía trên bàn tính thật (bàn tính vẫn hiện)
// Bước có animate thì vẽ dần khi vào bước, không thì vẽ sẵn trạng thái cuối
public class GuideIllustrationView extends View {

    static final int PICTURE_NONE = 0;
    static final int PICTURE_COMPARE = 1;
    static final int PICTURE_WRITTEN = 2;
    static final int PICTURE_LTR = 3;
    static final int PICTURE_HANDS = 4; // bài Cơ bản: thẻ ngón cái, ngón trỏ và việc của từng ngón

    private static final int COLOR_INNER = 0xFFEAE3CD;
    private static final int COLOR_FRAME = 0xFFCFC19B;
    private static final int COLOR_BEAD_LIGHT = 0xFFA0714F;
    private static final int COLOR_BEAD_DARK = 0xFF865A3A;
    private static final int COLOR_TEXT = 0xFF5C3A1E;
    private static final int COLOR_LABEL = 0xFF8B5A2B;
    private static final int COLOR_RED = AbacusView.COLOR_ARROW_OUTPUT;
    private static final int COLOR_GREEN = 0xFF43A047;
    private static final int COLOR_COLUMN = 0x3343A047;
    private static final int COLOR_PAPER = 0xFFFFFDF6;
    private static final int COLOR_PAPER_EDGE = 0xFFD9CBA8;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float density;

    private AbacusView abacus;
    private ValueAnimator animator;
    private float progress = 1f;
    private boolean animates;

    private int picture = PICTURE_NONE;
    private boolean counts, shrink, read;
    private String[] written; // {số trên, dấu, số dưới, kết quả, chữ số nhớ (ghi trên hàng chục) hoặc ""}

    public GuideIllustrationView(Context context) {
        this(context, null);
    }

    public GuideIllustrationView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
    }

    void attach(AbacusView view) {
        abacus = view;
    }

    int getPicture() {
        return picture;
    }

    void setStep(GuideLessons.Step step) {
        if (animator != null) animator.cancel();
        picture = step.picture;
        counts = step.compareCounts;
        shrink = step.compareShrink;
        read = step.writtenRead;
        written = step.written;
        setVisibility(picture == PICTURE_NONE ? GONE : VISIBLE);
        animates = picture != PICTURE_NONE && step.pictureAnimate;
        // Hình có chuyển động: đứng ở khung đầu, chờ play() (khi câu nói đã hiện hết, hoặc bấm Xem lại)
        progress = animates || step.writtenBlank ? 0f : 1f;
        invalidate();
    }

    boolean animates() {
        return animates;
    }

    // Chạy chuyển động của hình từ đầu
    void play() {
        if (!animates) return;
        if (animator != null) animator.cancel();
        progress = 0f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(picture == PICTURE_COMPARE ? 1400 : 2600);
        animator.setStartDelay(300);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (picture == PICTURE_COMPARE) drawCompare(canvas);
        else if (picture == PICTURE_WRITTEN && written != null) drawWritten(canvas);
        else if (picture == PICTURE_LTR) drawAbacusArrow(canvas);
        else if (picture == PICTURE_HANDS) drawHands(canvas);
    }

    // ===================== Ngón cái, ngón trỏ (bài Cơ bản) =====================

    // Hai thẻ giấy cạnh nhau: hình ngón tay, tên ngón, việc của ngón đó
    private void drawHands(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float gap = 0.04f * w;
        float cardW = Math.min((w - 3 * gap) / 2f, 0.62f * h);
        float cardH = Math.min(h * 0.86f, cardW * 1.45f);
        float top = (h - cardH) / 2f;
        float left = (w - 2 * cardW - gap) / 2f;
        drawHandCard(canvas, left, top, cardW, cardH, "👍",
                R.string.guide_hand_thumb, R.string.guide_hand_thumb_job);
        drawHandCard(canvas, left + cardW + gap, top, cardW, cardH, "☝️",
                R.string.guide_hand_index, R.string.guide_hand_index_job);
    }

    private void drawHandCard(Canvas canvas, float left, float top, float cardW, float cardH, String emoji,
                              int name, int job) {
        float r = 0.08f * cardW;
        rect.set(left, top, left + cardW, top + cardH);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_PAPER);
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * density);
        paint.setColor(COLOR_PAPER_EDGE);
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setStyle(Paint.Style.FILL);

        float cx = left + cardW / 2f;
        Typeface serif = text.getTypeface();
        text.setTypeface(Typeface.DEFAULT);
        text.setColor(0xFF000000);
        text.setTextSize(0.42f * cardW);
        canvas.drawText(emoji, cx, top + 0.46f * cardH, text);

        text.setTypeface(serif);
        text.setColor(COLOR_LABEL);
        text.setTextSize(0.13f * cardW);
        canvas.drawText(getContext().getString(name), cx, top + 0.66f * cardH, text);

        text.setTypeface(Typeface.DEFAULT);
        text.setColor(COLOR_TEXT);
        float size = 0.085f * cardW;
        text.setTextSize(size);
        String[] lines = getContext().getString(job).split("\n");
        float y = top + 0.78f * cardH;
        for (String line : lines) {
            while (text.measureText(line) > 0.9f * cardW && text.getTextSize() > 0.05f * cardW) {
                text.setTextSize(text.getTextSize() * 0.95f);
            }
            canvas.drawText(line, cx, y, text);
            y += 1.35f * size;
        }
        text.setTypeface(serif);
    }

    // ===================== Suanpan – Soroban =====================

    private void drawCompare(Canvas canvas) {
        float w = getWidth(), hgt = getHeight();
        // Khung cao nhất (Suanpan): 3 + 6 ô hạt, thanh ngang 0.6, viền 2 × 0.45, chừa 1.8 cho tên bên dưới
        // Bề ngang: mỗi khung 7.5 (3 cột × 2.2 + viền), mỗi khung chừa 1.5 bên phải cho ô số hạt, giữa hai bên 1.5
        float bead = Math.min(hgt / (9f + 0.6f + 0.9f + 1.8f), w / 20.5f);
        float beam = 0.6f * bead, edge = 0.45f * bead;
        float beamTop = (hgt - 1.8f * bead - (9f * bead + beam)) / 2f + 3f * bead;
        float p = shrink ? smooth(progress) : 0f;
        float leftCenter = (w - 19.5f * bead) / 2f + 3.75f * bead;
        drawFrame(canvas, leftCenter, beamTop, bead, beam, edge, true, p);
        drawFrame(canvas, leftCenter + 10.5f * bead, beamTop, bead, beam, edge, false, 0f);
    }

    // Một bàn tính 3 cột, thanh ngang ở beamTop; suanpan: 2 – 5 hạt, p (0..1) là mức bớt hạt thừa và co khung
    private void drawFrame(Canvas canvas, float cx, float beamTop, float bead, float beam, float edge,
                           boolean suanpan, float p) {
        float pitch = 2.2f * bead, side = 0.45f * bead;
        float width = 3 * pitch + 2 * side;
        float upperH = (suanpan ? 3f - p : 2f) * bead;
        float lowerH = (suanpan ? 6f - p : 5f) * bead;
        float left = cx - width / 2f, right = cx + width / 2f;
        float top = beamTop - upperH - edge, beamBottom = beamTop + beam;
        float bottom = beamBottom + lowerH + edge;

        paint.setAlpha(255);
        paint.setColor(COLOR_FRAME);
        canvas.drawRect(left, top, right, bottom, paint);
        paint.setColor(COLOR_INNER);
        canvas.drawRect(left + side, top + edge, right - side, bottom - edge, paint);
        paint.setColor(COLOR_FRAME);
        float rod = 0.22f * bead;
        for (int c = 0; c < 3; c++) {
            float x = left + side + pitch * (c + 0.5f);
            canvas.drawRect(x - rod / 2f, top + edge, x + rod / 2f, bottom - edge, paint);
        }
        canvas.drawRect(left, beamTop, right, beamBottom, paint);

        float beadW = Math.min(pitch * 0.92f, 2f * bead);
        for (int c = 0; c < 3; c++) {
            float x = left + side + pitch * (c + 0.5f);
            // Hạt trên nằm sát viền trên, hạt dưới sát viền dưới (bàn tính đang là 0)
            if (suanpan) {
                drawBead(canvas, x, beamTop - 3f * bead, beadW, bead, true, 1f - p); // hạt thừa ở trên cùng
                drawBead(canvas, x, beamTop - 2f * bead, beadW, bead, true, 1f);
                for (int k = 0; k < 4; k++) drawBead(canvas, x, beamBottom + (1 + k) * bead, beadW, bead, true, 1f);
                drawBead(canvas, x, beamBottom + 5f * bead, beadW, bead, true, 1f - p); // hạt thừa dưới cùng
            } else {
                drawBead(canvas, x, beamTop - 2f * bead, beadW, bead, false, 1f);
                for (int k = 0; k < 4; k++) drawBead(canvas, x, beamBottom + (1 + k) * bead, beadW, bead, false, 1f);
            }
        }

        // Tên bàn tính bên dưới
        text.setColor(COLOR_TEXT);
        text.setTextSize(0.95f * bead);
        canvas.drawText(suanpan ? "Suanpan" : "Soroban", cx, bottom + 1.25f * bead, text);

        // Số hạt mỗi ngăn: ô đỏ bên phải khung; Suanpan đang bớt hạt thì đổi 2 → 1, 5 → 4 khi đã co xong một nửa
        if (counts || shrink) {
            boolean reduced = !suanpan || p > 0.5f;
            drawBadge(canvas, right + 0.15f * bead, (top + beamTop) / 2f, bead, reduced ? "1" : "2");
            drawBadge(canvas, right + 0.15f * bead, (beamBottom + bottom) / 2f, bead, reduced ? "4" : "5");
        }
    }

    // Hạt Suanpan bầu tròn, hạt Soroban hình thoi vát như bàn tính trong app
    private void drawBead(Canvas canvas, float x, float top, float beadW, float h, boolean round, float alpha) {
        if (alpha <= 0.01f) return;
        int a = Math.round(255 * alpha);
        float half = beadW / 2f, mid = top + h / 2f;
        if (round) {
            rect.set(x - half, top + 0.04f * h, x + half, top + 0.96f * h);
            paint.setColor(COLOR_BEAD_DARK);
            paint.setAlpha(a);
            canvas.drawOval(rect, paint);
            rect.set(x - half * 0.94f, top + 0.06f * h, x + half * 0.94f, mid + 0.06f * h);
            paint.setColor(COLOR_BEAD_LIGHT);
            paint.setAlpha(a);
            canvas.drawOval(rect, paint);
        } else {
            float flat = beadW * 0.2f;
            path.reset();
            path.moveTo(x - flat, top);
            path.lineTo(x + flat, top);
            path.lineTo(x + half, mid);
            path.lineTo(x - half, mid);
            path.close();
            paint.setColor(COLOR_BEAD_LIGHT);
            paint.setAlpha(a);
            canvas.drawPath(path, paint);
            path.reset();
            path.moveTo(x - half, mid);
            path.lineTo(x + half, mid);
            path.lineTo(x + flat, top + h);
            path.lineTo(x - flat, top + h);
            path.close();
            paint.setColor(COLOR_BEAD_DARK);
            paint.setAlpha(a);
            canvas.drawPath(path, paint);
        }
        paint.setAlpha(255);
    }

    private void drawBadge(Canvas canvas, float left, float cy, float bead, String value) {
        float r = 0.62f * bead;
        paint.setColor(COLOR_RED);
        canvas.drawCircle(left + r, cy, r, paint);
        text.setColor(0xFFFFFFFF);
        text.setTextSize(0.85f * bead);
        canvas.drawText(value, left + r, cy - (text.descent() + text.ascent()) / 2f, text);
    }

    // ===================== Phép tính đặt dọc =====================

    // Tính từ phải sang trái theo progress: 0.1–0.45 hàng đơn vị (hiện chữ số kết quả, rồi chữ số nhớ),
    // 0.5–0.85 hàng chục; mũi tên nâu dưới kết quả dài dần từ phải sang trái. read: mũi tên xanh đọc kết quả
    // từ trái sang phải (khi đó phần tính đã xong sẵn)
    private void drawWritten(Canvas canvas) {
        float w = getWidth(), hgt = getHeight();
        String top = written[0], op = written[1], bottom = written[2], result = written[3], carry = written[4];
        int digits = Math.max(Math.max(top.length(), bottom.length()), result.length());

        // Tờ giấy: 6 dòng cao (nhớ, số trên, số dưới, gạch, kết quả, mũi tên)
        float size = Math.min(hgt / 6.6f, w / (digits + 3.5f) / 0.95f);
        float col = 0.95f * size;
        float paperW = col * (digits + 3f), paperH = size * 6.2f;
        float paperL = (w - paperW) / 2f, paperT = (hgt - paperH) / 2f;
        rect.set(paperL, paperT, paperL + paperW, paperT + paperH);
        paint.setColor(COLOR_PAPER);
        canvas.drawRoundRect(rect, 10 * density, 10 * density, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * density);
        paint.setColor(COLOR_PAPER_EDGE);
        canvas.drawRoundRect(rect, 10 * density, 10 * density, paint);
        paint.setStyle(Paint.Style.FILL);

        float unitsX = paperL + paperW - 1.3f * col; // tâm cột hàng đơn vị
        float yCarry = paperT + 1.05f * size, yTop = paperT + 2.15f * size, yBottom = paperT + 3.2f * size;
        float yLine = yBottom + 0.35f * size, yResult = yLine + 1.1f * size, yArrow = yResult + 0.55f * size;

        float p = read ? 1f : progress;
        // Ô xanh nhạt đánh dấu cột đang tính
        int active = p > 0.1f && p < 0.45f ? 0 : p >= 0.5f && p < 0.85f ? 1 : -1;
        if (active >= 0) {
            float x = unitsX - active * col;
            rect.set(x - col * 0.48f, yCarry - 0.85f * size, x + col * 0.48f, yResult + 0.3f * size);
            paint.setColor(COLOR_COLUMN);
            canvas.drawRoundRect(rect, 6 * density, 6 * density, paint);
        }

        text.setTextSize(size);
        text.setColor(COLOR_TEXT);
        drawDigits(canvas, top, unitsX, col, yTop, top.length());
        drawDigits(canvas, bottom, unitsX, col, yBottom, bottom.length());
        canvas.drawText(op, unitsX - col * digits - 0.2f * col, yBottom, text);
        paint.setColor(COLOR_TEXT);
        paint.setStrokeWidth(2 * density);
        canvas.drawLine(unitsX - col * (digits + 0.7f), yLine, unitsX + col * 0.5f, yLine, paint);

        // Kết quả hiện dần từ hàng đơn vị
        int shown = p >= 0.65f ? result.length() : p >= 0.25f ? 1 : 0;
        if (shown >= result.length()) shown = result.length();
        text.setColor(read || p >= 1f ? COLOR_GREEN : COLOR_RED);
        drawDigits(canvas, result, unitsX, col, yResult, shown);

        // Chữ số nhớ, ghi nhỏ trên hàng chục
        if (!carry.isEmpty() && p >= 0.38f) {
            text.setColor(COLOR_RED);
            text.setTextSize(size * 0.6f);
            canvas.drawText(carry, unitsX - col, yCarry, text);
            text.setTextSize(size);
        }

        // Mũi tên tính: từ phải sang trái
        float arrowRight = unitsX + 0.5f * col, arrowLeft = unitsX - col * (result.length() - 0.5f);
        float grow = Math.min(1f, p / 0.85f);
        if (grow > 0f) {
            float head = arrowRight - (arrowRight - arrowLeft) * grow;
            drawArrow(canvas, arrowRight, head, yArrow, 0.13f * size, read ? 0x66A0703F : 0xFFA0703F);
        }
        // Mũi tên đọc: từ trái sang phải, phía dưới
        if (read) {
            float g = smooth(progress);
            if (g > 0f) {
                drawArrow(canvas, arrowLeft, arrowLeft + (arrowRight - arrowLeft) * g, yArrow + 0.42f * size,
                        0.13f * size, COLOR_GREEN);
            }
        }
    }

    // Chữ số của value, căn phải tại cột đơn vị; chỉ vẽ count chữ số cuối
    private void drawDigits(Canvas canvas, String value, float unitsX, float col, float y, int count) {
        for (int i = 0; i < count && i < value.length(); i++) {
            char c = value.charAt(value.length() - 1 - i);
            canvas.drawText(String.valueOf(c), unitsX - i * col, y, text);
        }
    }

    // ===================== Mũi tên trên bàn tính thật =====================

    private void drawAbacusArrow(Canvas canvas) {
        if (abacus == null || abacus.getColumns() == 0) return;
        abacus.getFrameRect(rect);
        float bead = abacus.getBeadHeight();
        float thick = Math.max(3 * density, 0.28f * bead);
        float y = Math.max(thick * 2.2f, rect.top - thick * 0.6f);
        float from = rect.left + 0.4f * bead, to = rect.right - 0.4f * bead;
        float g = smooth(progress);
        if (g > 0f) drawArrow(canvas, from, from + (to - from) * g, y, thick / 2f, COLOR_GREEN);
    }

    // Mũi tên ngang từ x1 tới x2 (đầu nhọn ở x2), nét dày 2 × half
    private void drawArrow(Canvas canvas, float x1, float x2, float y, float half, int color) {
        float dir = Math.signum(x2 - x1);
        if (dir == 0) return;
        float headLen = Math.min(Math.abs(x2 - x1), half * 5f), headHalf = half * 3.2f;
        paint.setColor(color);
        paint.setStrokeWidth(half * 2f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x1, y, x2 - dir * headLen * 0.8f, y, paint);
        path.reset();
        path.moveTo(x2, y);
        path.lineTo(x2 - dir * headLen, y - headHalf);
        path.lineTo(x2 - dir * headLen, y + headHalf);
        path.close();
        canvas.drawPath(path, paint);
    }

    private static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3 - 2 * t);
    }
}

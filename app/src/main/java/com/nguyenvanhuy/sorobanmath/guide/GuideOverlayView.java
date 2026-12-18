package com.nguyenvanhuy.sorobanmath.guide;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;

import java.util.ArrayList;
import java.util.List;

// Lớp chú thích vẽ đè lên bàn tính trong bài Hướng dẫn, lấy toạ độ từ AbacusView:
//   làm tối bàn tính, chừa sáng những chỗ được khoanh (Step.dim + rings)
//   khoanh sáng xanh có quầng (rings), hạt nháy vàng (pulses), ngón tay mờ chỉ hạt cần đẩy / gạt (pushes)
//   bước dẫn dắt (Step.guided): hạt cần chạm ở cột kế tiếp nhấp nháy, ngón tay chỉ vào hạt đó
//   nhãn chữ có mũi tên cong chỉ vào hạt / thanh ngang (note), tên hàng dưới cột (headers)
// View phủ cả màn bài học, không bắt chạm (chạm xuyên xuống bàn tính bên dưới)
public class GuideOverlayView extends View {

    private static final int COLOR_DIM = 0x993B2A1A;
    private static final int COLOR_RING = 0xFF43A047;
    private static final int COLOR_GLOW = 0x5543A047;
    private static final int COLOR_PULSE = 0xFFFFD54F;
    private static final int FINGER_ALPHA = 190;   // ngón tay hơi mờ để vẫn thấy hạt bên dưới
    private static final float FINGER_TIP = 0.35f; // đầu ngón trỏ nằm ở 35% bề ngang ảnh (drawable guide_finger)
    private static final int COLOR_NOTE = 0xFFE09A2B;
    private static final int COLOR_NOTE_TEXT = 0xFF5C3A1E;
    private static final int COLOR_TAG_FILL = 0xFFFFF6E0;
    private static final int COLOR_TAG_EDGE = 0xFFC9A878;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Drawable finger;
    private boolean solved;
    private long guideTarget = -1; // số bước dẫn dắt đang hướng tới (chặng đầu của bước hai chặng: Step.via)
    private final RectF rect = new RectF();
    private final RectF frame = new RectF();
    private final RectF bead = new RectF();
    private final float dp;
    private final ValueAnimator wave;
    private float phase; // 0..1..0 lặp lại: nhịp nháy, nhấp nhô

    private AbacusView abacus;
    private GuideLessons.Step step;

    // Chỗ được khoanh: hình chữ nhật bo góc hoặc hình tròn (chấm trên thanh ngang)
    private static final class Spot {
        final RectF box = new RectF();
        boolean round;
    }

    private final List<Spot> spots = new ArrayList<>();

    public GuideOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        text.setTypeface(Typeface.DEFAULT_BOLD);
        Drawable hand = ContextCompat.getDrawable(context, R.drawable.guide_finger);
        finger = hand != null ? hand.mutate() : null; // mutate: đặt độ mờ riêng, không ảnh hưởng chỗ khác dùng ảnh
        wave = ValueAnimator.ofFloat(0f, 1f);
        wave.setDuration(900);
        wave.setRepeatMode(ValueAnimator.REVERSE);
        wave.setRepeatCount(ValueAnimator.INFINITE);
        wave.setInterpolator(new LinearInterpolator());
        wave.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    public void attach(AbacusView abacus) {
        this.abacus = abacus;
    }

    // Bước gảy thử đã gảy đúng: thôi nháy hạt, thôi chỉ tay
    public void setSolved(boolean solved) {
        this.solved = solved;
        invalidate();
    }

    // Bước dẫn dắt hai chặng: đổi số đang hướng tới (về số via trước, rồi số đích)
    public void setGuideTarget(long target) {
        guideTarget = target;
        invalidate();
    }

    public void setStep(GuideLessons.Step step) {
        this.step = step;
        solved = false;
        guideTarget = step != null ? step.target : -1;
        boolean moving = step != null && (!step.pulses.isEmpty() || !step.pushes.isEmpty()
                || !step.rings.isEmpty() || step.note != 0 || step.guided);
        if (moving && !wave.isStarted() && isAttachedToWindow()) wave.start();
        if (!moving) wave.cancel();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (step != null) setStep(step);
    }

    @Override
    protected void onDetachedFromWindow() {
        wave.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (abacus == null || step == null || abacus.getColumns() == 0 || abacus.getWidth() == 0) return;
        canvas.save();
        canvas.translate(abacus.getX() - getX(), abacus.getY() - getY());
        abacus.getFrameRect(frame);

        spots.clear();
        for (int[] mark : step.rings) collectSpots(mark);

        if (step.dim) drawDim(canvas);
        for (int[] mark : step.pulses) drawPulse(canvas, mark);
        drawRings(canvas);
        if (step.guided && step.interactive() && !solved) drawGuide(canvas);
        for (int[] push : step.pushes) drawPush(canvas, push);
        if (step.headersFrom >= 0) drawHeaders(canvas);
        if (step.note != 0 && step.noteTarget != null) drawNote(canvas);
        canvas.restore();
    }

    // ===================== Chỗ được chỉ tới =====================

    private void collectSpots(int[] mark) {
        int columns = abacus.getColumns();
        float pad = 0.22f * abacus.getBeadHeight();
        switch (mark[0]) {
            case GuideLessons.MARK_COLUMNS:
                for (int c = Math.max(0, mark[1]); c <= Math.min(columns - 1, mark[2]); c++) {
                    Spot s = new Spot();
                    float x = abacus.getRodX(c), half = abacus.getBeadWidth() / 2f + pad / 2f;
                    s.box.set(x - half, frame.top + pad / 2f, x + half, frame.bottom - pad / 2f);
                    spots.add(s);
                }
                break;
            case GuideLessons.MARK_FRAME:
                Spot whole = new Spot();
                whole.box.set(frame);
                whole.box.inset(-pad / 2f, -pad / 2f);
                spots.add(whole);
                break;
            case GuideLessons.MARK_ORDER:
                int next = GuideLessons.nextColumn(abacus, guideTarget);
                if (next >= 0) collectSpots(GuideLessons.cols(next, next));
                break;
            case GuideLessons.MARK_DOTS:
                RectF beam = new RectF();
                abacus.getBeamRect(beam);
                float r = Math.max(10 * dp, (beam.height()) * 1.1f);
                for (int c = 0; c < columns; c++) {
                    if (!abacus.hasDot(c) || (mark[1] >= 0 && c != mark[1])) continue;
                    Spot s = new Spot();
                    s.round = true;
                    float x = abacus.getRodX(c), y = beam.centerY();
                    s.box.set(x - r, y - r, x + r, y + r);
                    spots.add(s);
                }
                break;
            default:
                Spot s = new Spot();
                if (targetRect(mark, s.box)) {
                    s.box.inset(-pad, -pad);
                    spots.add(s);
                }
        }
    }

    // Khung bao của thanh ngang / hạt trên / nhóm hạt dưới; false nếu cột không có trên bàn tính
    private boolean targetRect(int[] mark, RectF out) {
        int columns = abacus.getColumns();
        if (mark[0] == GuideLessons.MARK_BEAM) {
            abacus.getBeamRect(out);
            out.left += 0.3f * abacus.getBeadHeight();
            out.right -= 0.3f * abacus.getBeadHeight();
            return true;
        }
        int from = mark[1] < 0 ? 0 : mark[1], to = mark[2] < 0 ? columns - 1 : mark[2];
        if (from >= columns) return false;
        to = Math.min(to, columns - 1);
        out.setEmpty();
        for (int c = from; c <= to; c++) {
            if (mark[0] == GuideLessons.MARK_UPPER) {
                abacus.getBeadRect(c, true, 0, bead);
                out.union(bead);
            } else if (mark[0] == GuideLessons.MARK_LOWER) {
                for (int k = mark[3]; k <= mark[4]; k++) {
                    abacus.getBeadRect(c, false, k, bead);
                    out.union(bead);
                }
            } else {
                return false;
            }
        }
        return !out.isEmpty();
    }

    // ===================== Vẽ =====================

    // Phủ tối khung bàn tính, khoét sáng các chỗ được khoanh
    private void drawDim(Canvas canvas) {
        int layer = canvas.saveLayer(frame.left - 4 * dp, frame.top - 4 * dp, frame.right + 4 * dp,
                frame.bottom + 4 * dp, null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_DIM);
        float r = 6 * dp;
        canvas.drawRoundRect(frame, r, r, paint);
        for (Spot s : spots) drawSpot(canvas, s, clear);
        canvas.restoreToCount(layer);
    }

    private void drawRings(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(COLOR_GLOW);
        paint.setStrokeWidth((5 + 4 * phase) * dp);
        for (Spot s : spots) drawSpot(canvas, s, paint);
        paint.setColor(COLOR_RING);
        paint.setStrokeWidth(3 * dp);
        for (Spot s : spots) drawSpot(canvas, s, paint);
    }

    private void drawSpot(Canvas canvas, Spot s, Paint p) {
        if (s.round) {
            canvas.drawCircle(s.box.centerX(), s.box.centerY(), s.box.width() / 2f, p);
        } else {
            float r = Math.min(10 * dp, s.box.width() / 2f);
            canvas.drawRoundRect(s.box, r, r, p);
        }
    }

    // Hạt nháy: quầng vàng mờ dần lên xuống phủ lên nhóm hạt
    private void drawPulse(Canvas canvas, int[] mark) {
        if (!targetRect(mark, rect)) return;
        // Lề ngang không quá nửa khe giữa hai cột: quầng của hai cột sát nhau không chờm lên nhau
        float side = 3 * dp;
        if (abacus.getColumns() > 1) {
            float gap = abacus.getRodX(1) - abacus.getRodX(0) - abacus.getBeadWidth();
            side = Math.max(0f, Math.min(side, gap / 2f - 0.5f * dp));
        }
        rect.inset(-side, -3 * dp);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_PULSE);
        paint.setAlpha(Math.round(40 + 110 * phase));
        float r = Math.min(10 * dp, rect.width() / 2f);
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setColor(COLOR_PULSE);
        canvas.drawRoundRect(rect, r, r, paint);
    }

    // Ngón tay chỉ hạt cần đẩy / gạt ở bước giải thích (Step.push)
    private void drawPush(Canvas canvas, int[] push) {
        int column = push[0];
        if (column >= abacus.getColumns()) return;
        abacus.getBeadRect(column, push[1] == 1, push[2], bead);
        drawFinger(canvas, bead, push[3]);
    }

    // Bước dẫn dắt: chỉ hạt cần chạm ở cột kế tiếp nhấp nháy vàng, ngón tay chỉ vào hạt đó
    private void drawGuide(Canvas canvas) {
        int column = GuideLessons.nextColumn(abacus, guideTarget);
        if (column < 0) return;
        int target = GuideLessons.targetDigit(guideTarget, abacus.getColumns(), column);
        int[] tap = GuideLessons.tapTarget(abacus.getDigit(column), target);
        if (tap == null) return;
        abacus.getBeadRect(column, tap[0] == 1, tap[1], bead);
        drawBlink(canvas, bead);
        drawFinger(canvas, bead, tap[2]);
    }

    // Hạt nhấp nháy: lớp vàng hình hạt (lục giác dẹt như AbacusView) đậm nhạt theo nhịp
    private void drawBlink(Canvas canvas, RectF b) {
        float half = b.width() / 2f + 2 * dp, flat = b.width() * 0.2f;
        float top = b.top - 2 * dp, bottom = b.bottom + 2 * dp, mid = b.centerY(), x = b.centerX();
        path.reset();
        path.moveTo(x - flat, top);
        path.lineTo(x + flat, top);
        path.lineTo(x + half, mid);
        path.lineTo(x + flat, bottom);
        path.lineTo(x - flat, bottom);
        path.lineTo(x - half, mid);
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_PULSE);
        paint.setAlpha(Math.round(30 + 170 * phase));
        canvas.drawPath(path, paint);
        paint.setAlpha(255);
    }

    // Ngón trỏ hơi mờ: đẩy lên (dir 1) thì tay ở dưới, đầu ngón chạm nửa dưới hạt; gạt xuống (dir -1) thì xoay
    // ngược, tay ở trên chạm nửa trên hạt. Nhấp nhô nhẹ theo hướng gảy
    private void drawFinger(Canvas canvas, RectF b, int dir) {
        if (finger == null) return;
        float h = abacus.getBeadHeight();
        float fh = Math.max(34 * dp, Math.min(52 * dp, 1.25f * h));
        float fw = fh * finger.getIntrinsicWidth() / finger.getIntrinsicHeight();
        float tipX = b.centerX();
        float bob = (0.5f - phase) * 0.3f * h;
        float tipY = dir > 0 ? b.bottom - 0.3f * h + bob : b.top + 0.3f * h - bob;
        canvas.save();
        if (dir < 0) canvas.rotate(180, tipX, tipY);
        int left = Math.round(tipX - FINGER_TIP * fw);
        int top = Math.round(tipY);
        finger.setBounds(left, top, left + Math.round(fw), top + Math.round(fh));
        finger.setAlpha(FINGER_ALPHA);
        finger.draw(canvas);
        canvas.restore();
    }

    // Tên hàng (Đơn vị, Chục, Trăm, Nghìn…) trong ô nhỏ dưới hàng số của từng cột
    private void drawHeaders(Canvas canvas) {
        int columns = abacus.getColumns();
        text.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        text.setTextAlign(Paint.Align.CENTER);
        float top = abacus.getHeight() + 2 * dp;
        float boxH = 22 * dp;
        float maxW = columns > 1 ? abacus.getRodX(1) - abacus.getRodX(0) - 4 * dp : 200 * dp;
        for (int c = Math.max(0, step.headersFrom); c < columns; c++) {
            String name = placeName(columns - 1 - c);
            if (name == null) continue;
            float x = abacus.getRodX(c);
            float w = Math.min(maxW, text.measureText(name) + 14 * dp);
            rect.set(x - w / 2f, top, x + w / 2f, top + boxH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(COLOR_TAG_FILL);
            canvas.drawRoundRect(rect, boxH / 2f, boxH / 2f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * dp);
            paint.setColor(COLOR_TAG_EDGE);
            canvas.drawRoundRect(rect, boxH / 2f, boxH / 2f, paint);
            text.setColor(COLOR_NOTE_TEXT);
            canvas.save();
            canvas.clipRect(rect);
            canvas.drawText(name, x, rect.centerY() - (text.descent() + text.ascent()) / 2f, text);
            canvas.restore();
        }
    }

    private String placeName(int place) {
        switch (place) {
            case 0:
                return getContext().getString(R.string.guide_place_ones);
            case 1:
                return getContext().getString(R.string.guide_place_tens);
            case 2:
                return getContext().getString(R.string.guide_place_hundreds);
            case 3:
                return getContext().getString(R.string.guide_place_thousands);
            default:
                return null;
        }
    }

    // Nhãn chữ trong ô kem viền cam, mũi tên cong từ nhãn chỉ vào chỗ được nói tới.
    // Bên phải bàn tính còn chỗ thì đặt nhãn bên phải ngang chỗ đó, không thì đặt phía trên khung
    private void drawNote(Canvas canvas) {
        if (!targetRect(step.noteTarget, rect)) return;
        String label = getContext().getString(step.note);
        text.setTextSize(16 * getResources().getDisplayMetrics().scaledDensity);
        text.setTextAlign(Paint.Align.LEFT);
        float padX = 10 * dp, padY = 5 * dp;
        float w = text.measureText(label) + 2 * padX;
        float boxH = text.descent() - text.ascent() + 2 * padY;
        float viewRight = getWidth() - (abacus.getX() - getX());
        float viewLeft = -(abacus.getX() - getX());
        float ax, ay, left, top;
        if (viewRight - frame.right >= w + 12 * dp) {
            // Bên phải khung (bàn tính ít cột còn chỗ), cao hơn chỗ chỉ; mũi tên vòng xuống mép phải chỗ chỉ
            // (thanh ngang dài hết khung: chỉ vào đầu bên phải của thanh)
            left = Math.min(viewRight - w - 6 * dp, frame.right + 14 * dp);
            top = rect.centerY() - boxH - 34 * dp;
            ax = Math.min(rect.right, frame.right) + 2 * dp;
            ay = rect.centerY();
            if (step.noteTarget[0] == GuideLessons.MARK_BEAM) ax = frame.right - 4 * dp;
        } else {
            // Phía trên khung, lệch sang phải chỗ chỉ; mũi tên vòng xuống mép trên chỗ chỉ
            float cx = rect.centerX() + w / 3f;
            left = Math.max(viewLeft + 8 * dp, Math.min(viewRight - w - 8 * dp, cx - w / 2f));
            top = frame.top - boxH - 6 * dp;
            ax = rect.centerX();
            ay = rect.top - 3 * dp;
        }
        RectF box = new RectF(left, top, left + w, top + boxH);

        // Mũi tên cong: từ đáy nhãn (phía gần chỗ chỉ) uốn tới chỗ chỉ, đầu tam giác
        float sx = ax < box.left ? box.left + w * 0.25f : (ax > box.right ? box.right - w * 0.25f : box.centerX() - w * 0.2f);
        float sy = box.bottom;
        float cx1 = sx, cy1 = (sy + ay) / 2f + 10 * dp;
        float bob = (phase - 0.5f) * 4 * dp;
        path.reset();
        path.moveTo(sx, sy);
        path.quadTo(cx1, cy1, ax, ay + bob);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(3 * dp);
        paint.setColor(COLOR_NOTE);
        canvas.drawPath(path, paint);
        // Đầu mũi tên theo hướng đoạn cuối đường cong
        double angle = Math.atan2(ay + bob - cy1, ax - cx1);
        float head = 11 * dp;
        path.reset();
        path.moveTo(ax, ay + bob);
        path.lineTo((float) (ax - head * Math.cos(angle - 0.45)), (float) (ay + bob - head * Math.sin(angle - 0.45)));
        path.lineTo((float) (ax - head * Math.cos(angle + 0.45)), (float) (ay + bob - head * Math.sin(angle + 0.45)));
        path.close();
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(path, paint);

        // Ô nhãn
        float r = boxH / 2f;
        paint.setColor(COLOR_TAG_FILL);
        canvas.drawRoundRect(box, r, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setColor(COLOR_NOTE);
        canvas.drawRoundRect(box, r, r, paint);
        text.setColor(COLOR_NOTE_TEXT);
        canvas.drawText(label, box.left + padX, box.top + padY - text.ascent(), text);
    }
}

package com.nguyenvanhuy.sorobanmath.guide;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

// Khung giấy cuộn chứa lời giải thích của bài Hướng dẫn:
// tờ giấy kem viền nâu, hai trục cuộn gỗ hai bên nhô cao hơn tờ giấy, đầu trục có núm
public class ScrollPaperDrawable extends Drawable {

    private static final int PAPER = 0xFFFBF3E1;
    private static final int PAPER_EDGE = 0xFFC9A878;
    private static final int PAPER_INNER = 0xFFEBDDBE;
    private static final int SHADOW = 0x33603A1A;
    private static final int ROD_LIGHT = 0xFFE3C796;
    private static final int ROD_DARK = 0xFFB48A55;
    private static final int ROD_EDGE = 0xFF8B6A42;
    private static final int KNOB = 0xFF7A5530;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final RectF rect = new RectF();

    public ScrollPaperDrawable(float density) {
        dp = density;
        stroke.setStyle(Paint.Style.STROKE);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect b = getBounds();
        float rodW = 14 * dp;
        float knob = 5 * dp;
        float paperTop = b.top + knob + 4 * dp;
        float paperBottom = b.bottom - knob - 4 * dp;
        float paperLeft = b.left + rodW * 0.6f;
        float paperRight = b.right - rodW * 0.6f;
        float corner = 6 * dp;

        // Bóng đổ nhẹ phía dưới tờ giấy
        fill.setShader(null);
        fill.setColor(SHADOW);
        rect.set(paperLeft + 2 * dp, paperTop + 4 * dp, paperRight + 2 * dp, paperBottom + 4 * dp);
        canvas.drawRoundRect(rect, corner, corner, fill);

        // Tờ giấy
        fill.setColor(PAPER);
        rect.set(paperLeft, paperTop, paperRight, paperBottom);
        canvas.drawRoundRect(rect, corner, corner, fill);
        stroke.setColor(PAPER_EDGE);
        stroke.setStrokeWidth(2 * dp);
        canvas.drawRoundRect(rect, corner, corner, stroke);
        stroke.setColor(PAPER_INNER);
        stroke.setStrokeWidth(1.2f * dp);
        rect.inset(7 * dp, 7 * dp);
        canvas.drawRoundRect(rect, corner, corner, stroke);

        // Hai trục cuộn
        drawRod(canvas, b.left, b.top + knob, rodW, b.bottom - knob, knob);
        drawRod(canvas, b.right - rodW, b.top + knob, rodW, b.bottom - knob, knob);
    }

    private void drawRod(Canvas canvas, float left, float top, float width, float bottom, float knob) {
        float cx = left + width / 2f;
        fill.setShader(null);
        fill.setColor(KNOB);
        canvas.drawCircle(cx, top, knob, fill);
        canvas.drawCircle(cx, bottom, knob, fill);

        rect.set(left, top + knob * 0.4f, left + width, bottom - knob * 0.4f);
        fill.setShader(new LinearGradient(left, 0, left + width, 0,
                new int[]{ROD_DARK, ROD_LIGHT, ROD_DARK}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, width / 2f, width / 2f, fill);
        fill.setShader(null);
        stroke.setColor(ROD_EDGE);
        stroke.setStrokeWidth(1.5f * dp);
        canvas.drawRoundRect(rect, width / 2f, width / 2f, stroke);
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}

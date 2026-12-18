package com.nguyenvanhuy.sorobanmath.abacus;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

// Nền hoa văn sóng biển (seigaiha) cho thanh bên trang Bàn tính tự do:
// các hàng quạt tròn xếp so le, hàng dưới đè lên hàng trên
public class WavePatternDrawable extends Drawable {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int background;
    private final float radius;

    public WavePatternDrawable(int background, int lineColor, float radius) {
        this.background = background;
        this.radius = radius;
        fill.setColor(background);
        line.setColor(lineColor);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(radius * 0.09f);
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.save();
        canvas.clipRect(getBounds());
        canvas.drawColor(background);
        float left = getBounds().left, top = getBounds().top;
        int rows = (int) (getBounds().height() / (radius / 2f)) + 3;
        int cols = (int) (getBounds().width() / (radius * 2f)) + 2;
        for (int row = 0; row < rows; row++) {
            float y = top + row * radius / 2f;
            float shift = row % 2 == 0 ? 0 : radius;
            for (int col = -1; col < cols; col++) {
                float x = left + col * radius * 2f + shift;
                canvas.drawCircle(x, y, radius, fill);
                for (int ring = 1; ring <= 4; ring++) {
                    canvas.drawCircle(x, y, radius * ring / 4f - line.getStrokeWidth(), line);
                }
            }
        }
        canvas.restore();
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}

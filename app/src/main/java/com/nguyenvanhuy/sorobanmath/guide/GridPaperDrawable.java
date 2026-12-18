package com.nguyenvanhuy.sorobanmath.guide;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

// Nền giấy kẻ ô vuông của bài Hướng dẫn: nền kem, đường kẻ nâu nhạt
public class GridPaperDrawable extends Drawable {

    private static final int PAPER = 0xFFF7F1E3;
    private static final int LINE = 0xFFE7DDC7;

    private final Paint line = new Paint();
    private final float cell;

    public GridPaperDrawable(float cell, float lineWidth) {
        this.cell = cell;
        line.setColor(LINE);
        line.setStrokeWidth(lineWidth);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect b = getBounds();
        canvas.save();
        canvas.clipRect(b);
        canvas.drawColor(PAPER);
        // Lưới canh giữa theo chiều ngang cho hai mép trái phải cân nhau
        float startX = b.left + (b.width() % cell) / 2f;
        for (float x = startX; x <= b.right; x += cell) canvas.drawLine(x, b.top, x, b.bottom, line);
        for (float y = b.top; y <= b.bottom; y += cell) canvas.drawLine(b.left, y, b.right, y, line);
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

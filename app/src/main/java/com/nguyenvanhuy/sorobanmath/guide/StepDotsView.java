package com.nguyenvanhuy.sorobanmath.guide;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

// Chấm trang giữa hai nút Quay lại / Tiếp của bài Hướng dẫn: chấm đậm là bước đang xem,
// chấm đã qua nâu nhạt, chấm chưa tới xám kem. Bài nhiều bước quá chỗ thì vẽ thanh tiến độ thay cho chấm
public class StepDotsView extends View {

    private static final int COLOR_CURRENT = 0xFF8B5A2B;
    private static final int COLOR_DONE = 0xFFC9A878;
    private static final int COLOR_TODO = 0xFFDDD3BF;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float radius, currentRadius, gap;
    private int count, current;

    public StepDotsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;
        radius = 4 * dp;
        currentRadius = 6 * dp;
        gap = 7 * dp;
    }

    public void setSteps(int count, int current) {
        this.count = count;
        this.current = current;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (count <= 0) return;
        float width = getWidth() - getPaddingLeft() - getPaddingRight();
        float cy = getHeight() / 2f;
        float step = radius * 2 + gap;
        float needed = (count - 1) * step + currentRadius * 2;
        if (needed <= width) {
            float x = getPaddingLeft() + (width - (count - 1) * step) / 2f;
            for (int i = 0; i < count; i++, x += step) {
                paint.setColor(i == current ? COLOR_CURRENT : i < current ? COLOR_DONE : COLOR_TODO);
                canvas.drawCircle(x, cy, i == current ? currentRadius : radius, paint);
            }
        } else {
            // Thanh tiến độ: rãnh kem, phần đã đi nâu nhạt, chấm đậm ở bước đang xem
            float left = getPaddingLeft() + currentRadius, right = getPaddingLeft() + width - currentRadius;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(radius * 1.5f);
            paint.setColor(COLOR_TODO);
            canvas.drawLine(left, cy, right, cy, paint);
            float at = count == 1 ? left : left + (right - left) * current / (count - 1f);
            paint.setColor(COLOR_DONE);
            canvas.drawLine(left, cy, at, cy, paint);
            paint.setColor(COLOR_CURRENT);
            canvas.drawCircle(at, cy, currentRadius, paint);
        }
    }
}

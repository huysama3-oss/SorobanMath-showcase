package com.nguyenvanhuy.sorobanmath.chart;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;

// Biểu đồ tiến bộ của người chơi (mở từ nút Biểu đồ ở trang cấp độ), hiện cùng lúc các ván gần nhất:
//   đường xám   – kết quả từng ván theo thứ tự thời gian chơi
//   đường cam   – kỷ lục riêng (tốt nhất trong mọi ván)
//   đường xanh  – trung bình các ván đang hiện
// Chạm vào một ván để xem số liệu trong hộp chú thích; giữ tay rê sang trái/phải thì ván được chọn chạy theo.
// lowerIsBetter (Tốc độ: số giây) thì trục dọc đảo ngược để kết quả tốt hơn luôn nằm cao hơn.
// Nền trong suốt để thấy tờ giấy img_8 phía sau.
public class ProgressChartView extends View {

    private static final int COLOR_SERIES = 0xFF4A4A4A;
    private static final int COLOR_BEST = 0xFFE8620F;
    private static final int COLOR_AVERAGE = 0xFF3F7FD6;
    private static final int COLOR_GRID = 0xFFE4DCC4;
    private static final int COLOR_AXIS_TEXT = 0xFF555555;

    private float[] values = new float[0];
    private boolean lowerIsBetter;
    private String valueLabel = "";
    private boolean decimals;
    private float best;
    private float average;
    private int selected = -1;

    // Trục dọc đã làm tròn đẹp
    private float axisMin;
    private float axisMax;
    private float axisStep;

    private final RectF plot = new RectF();
    private final RectF tooltipBox = new RectF();

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandPaint = new Paint();
    private final Paint tooltipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint legendDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public ProgressChartView(Context context) {
        this(context, null);
    }

    public ProgressChartView(Context context, AttributeSet attrs) {
        super(context, attrs);

        gridPaint.setColor(COLOR_GRID);
        gridPaint.setStrokeWidth(dp(2));
        axisPaint.setColor(COLOR_SERIES);
        axisPaint.setStrokeWidth(dp(3));
        axisTextPaint.setColor(COLOR_AXIS_TEXT);
        axisTextPaint.setTextSize(sp(15));
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        dotFillPaint.setColor(Color.WHITE);
        dotStrokePaint.setStyle(Paint.Style.STROKE);

        bandPaint.setColor(0x1A000000);
        tooltipPaint.setColor(0xCC7A7A7A);
        tooltipTextPaint.setColor(Color.WHITE);
        tooltipTextPaint.setTextSize(sp(15));

        emptyPaint.setColor(COLOR_AXIS_TEXT);
        emptyPaint.setTextSize(sp(16));
        emptyPaint.setTextAlign(Paint.Align.CENTER);
    }

    // values: các ván đang hiện theo thứ tự thời gian chơi (cũ → mới);
    // best: kỷ lục riêng của mọi ván (có thể nằm ngoài các ván đang hiện)
    public void setData(float[] values, float best, boolean lowerIsBetter, String valueLabel, boolean decimals) {
        this.values = values;
        this.best = best;
        this.lowerIsBetter = lowerIsBetter;
        this.valueLabel = valueLabel;
        this.decimals = decimals;

        float sum = 0;
        for (float v : values) sum += v;
        average = values.length > 0 ? sum / values.length : 0;

        computeAxis();
        selected = values.length - 1; // chọn sẵn ván mới nhất
        invalidate();
    }

    private void computeAxis() {
        if (values.length == 0) return;
        float min = best;
        float max = best;
        for (float v : values) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max - min < 1e-3f) { // các ván bằng nhau: nới ra cho có khoảng
            min -= 1;
            max += 1;
        }
        axisStep = niceStep((max - min) / 5f);
        axisMin = (float) Math.floor(min / axisStep) * axisStep;
        axisMax = (float) Math.ceil(max / axisStep) * axisStep;
        if (axisMin < 0) axisMin = 0;
        if (axisMax <= axisMin) axisMax = axisMin + axisStep;
    }

    // Bước chia 1, 2, 5 × 10^n gần nhất với bước thô
    private static float niceStep(float raw) {
        double exp = Math.pow(10, Math.floor(Math.log10(raw)));
        double f = raw / exp;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10;
        return (float) Math.max(nice * exp, 0.1);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float labelWidth = axisTextPaint.measureText("000,0") + dp(10);
        plot.set(labelWidth, dp(14), w - dp(10), h - dp(14));
    }

    private float spacing() {
        return values.length <= 1 ? 0 : (plot.width() - dp(20)) / (values.length - 1);
    }

    private float xOf(int index) {
        if (values.length <= 1) return plot.centerX();
        return plot.left + dp(10) + index * spacing();
    }

    private float yOf(float value) {
        float t = (value - axisMin) / (axisMax - axisMin);
        return lowerIsBetter ? plot.top + t * plot.height() : plot.bottom - t * plot.height();
    }

    // Ván gần ngón tay nhất theo chiều ngang (rê ra ngoài mép thì dừng ở ván đầu/cuối)
    private int nearestIndex(float x) {
        if (values.length <= 1) return values.length - 1;
        int i = Math.round((x - plot.left - dp(10)) / spacing());
        return Math.max(0, Math.min(values.length - 1, i));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (values.length == 0) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Đang rê trên biểu đồ thì không cho khung cha giành sự kiện
                getParent().requestDisallowInterceptTouchEvent(true);
                // fall through: chọn ngay ván dưới ngón tay
            case MotionEvent.ACTION_MOVE:
                int index = nearestIndex(event.getX());
                if (index != selected) {
                    selected = index;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (values.length == 0) {
            canvas.drawText(getContext().getString(R.string.chart_empty_line1), getWidth() / 2f, getHeight() / 2f - dp(12), emptyPaint);
            canvas.drawText(getContext().getString(R.string.chart_empty_line2), getWidth() / 2f, getHeight() / 2f + dp(12), emptyPaint);
            return;
        }
        drawGrid(canvas);
        drawSelectedBand(canvas);
        drawHorizontalSeries(canvas, best, COLOR_BEST);
        drawHorizontalSeries(canvas, average, COLOR_AVERAGE);
        drawSeries(canvas);
        canvas.drawLine(plot.left, plot.top - dp(6), plot.left, plot.bottom, axisPaint);
        drawTooltip(canvas);
    }

    private void drawGrid(Canvas canvas) {
        Paint.FontMetrics fm = axisTextPaint.getFontMetrics();
        float textOffset = -(fm.ascent + fm.descent) / 2f;
        int steps = Math.round((axisMax - axisMin) / axisStep);
        for (int i = 0; i <= steps; i++) {
            float v = axisMin + i * axisStep;
            float y = yOf(v);
            canvas.drawLine(plot.left, y, plot.right, y, gridPaint);
            canvas.drawText(formatAxis(v), plot.left - dp(8), y + textOffset, axisTextPaint);
        }
    }

    private void drawSelectedBand(Canvas canvas) {
        if (selected < 0) return;
        float x = xOf(selected);
        float half = Math.max(dp(8), Math.min(spacing(), dp(40)) / 2f);
        canvas.drawRect(x - half, plot.top, x + half, plot.bottom, bandPaint);
    }

    // Kỷ lục và trung bình: đường ngang, có chấm tại vị trí từng ván
    private void drawHorizontalSeries(Canvas canvas, float value, int color) {
        float y = yOf(value);
        linePaint.setColor(color);
        linePaint.setStrokeWidth(dp(3));
        canvas.drawLine(plot.left, y, plot.right, y, linePaint);
        for (int i = 0; i < values.length; i++) {
            drawDot(canvas, xOf(i), y, color, i == selected);
        }
    }

    private void drawSeries(Canvas canvas) {
        path.reset();
        for (int i = 0; i < values.length; i++) {
            if (i == 0) path.moveTo(xOf(i), yOf(values[i]));
            else path.lineTo(xOf(i), yOf(values[i]));
        }
        linePaint.setColor(COLOR_SERIES);
        linePaint.setStrokeWidth(dp(3.5f));
        canvas.drawPath(path, linePaint);
        for (int i = 0; i < values.length; i++) {
            drawDot(canvas, xOf(i), yOf(values[i]), COLOR_SERIES, i == selected);
        }
    }

    private void drawDot(Canvas canvas, float x, float y, int color, boolean big) {
        float r = big ? dp(7) : dp(3.5f);
        dotStrokePaint.setColor(color);
        dotStrokePaint.setStrokeWidth(big ? dp(2) : dp(1.5f));
        canvas.drawCircle(x, y, r, dotFillPaint);
        canvas.drawCircle(x, y, r, dotStrokePaint);
    }

    // Hộp chú thích cho ván đang chọn; nằm phía đối diện với ván đó để không che điểm
    private void drawTooltip(Canvas canvas) {
        if (selected < 0) return;
        String[] lines = {
                valueLabel + " : " + formatValue(values[selected]),
                getContext().getString(R.string.chart_best, formatValue(best)),
                getContext().getString(R.string.chart_average, formatAverage(average))
        };
        int[] colors = {COLOR_SERIES, COLOR_BEST, COLOR_AVERAGE};

        Paint.FontMetrics fm = tooltipTextPaint.getFontMetrics();
        float lineHeight = fm.descent - fm.ascent + dp(6);
        float dot = dp(7);
        float padding = dp(10);
        float textWidth = 0;
        for (String l : lines) textWidth = Math.max(textWidth, tooltipTextPaint.measureText(l));
        float boxWidth = Math.min(padding * 2 + dot * 2 + dp(8) + textWidth, plot.width());
        float boxHeight = padding * 2 + lineHeight * lines.length - dp(6);

        boolean pointOnRight = xOf(selected) > plot.centerX();
        float left = pointOnRight ? plot.left + dp(10) : plot.right - boxWidth;
        float top = plot.top + plot.height() * 0.58f;
        if (top + boxHeight > plot.bottom) top = plot.bottom - boxHeight;
        tooltipBox.set(left, top, left + boxWidth, top + boxHeight);
        canvas.drawRect(tooltipBox, tooltipPaint);

        for (int i = 0; i < lines.length; i++) {
            float baseline = tooltipBox.top + padding - fm.ascent + i * lineHeight;
            float cy = baseline + (fm.ascent + fm.descent) / 2f;
            legendDotPaint.setColor(colors[i]);
            canvas.drawCircle(tooltipBox.left + padding + dot, cy, dot, legendDotPaint);
            canvas.drawText(lines[i], tooltipBox.left + padding + dot * 2 + dp(8), baseline, tooltipTextPaint);
        }
    }

    private String formatValue(float v) {
        return decimals ? AppFormat.decimal(v) : String.valueOf(Math.round(v));
    }

    private String formatAverage(float v) {
        return AppFormat.decimal(v);
    }

    // Nhãn trục: bỏ phần ",0" thừa (30 thay vì 30,0)
    private String formatAxis(float v) {
        if (Math.abs(v - Math.round(v)) < 1e-3f) return String.valueOf(Math.round(v));
        return AppFormat.decimal(v);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}

package com.nguyenvanhuy.sorobanmath.abacus;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.AppSounds;

// Bàn tính gảy được, dùng chung cho màn Luyện tập (kiểu practice) và trang Bàn tính tự do (kiểu board).
// Trong layout (res/values/attrs.xml): app:abacusStyle board (mặc định) | practice, app:columns (mặc định 12),
// app:showDigits (mặc định true: hiện số dưới mỗi cột).
// Mọi kích thước tính theo chiều cao hạt h: hạt rộng 2h, cột cách nhau 2,09h,
// cột và viền bên dày 0,24h, viền trên/dưới và thanh ngang dày 0,36h, ngăn trên cao 2,3h, ngăn dưới 5,45h.
// Khung phủ hết view, thêm bớt cột thì các cột chia đều lại trong khung; số của từng cột hiện bên dưới.
// Kéo hạt (được nhiều ngón cùng lúc) hoặc chạm vào hạt để gảy; nhấc tay thì hạt tự trượt về chỗ gần nhất.
// Mỗi cột có 1 hạt trên (5) và 4 hạt dưới (1); trong code hạt dưới số 0 là hạt sát thanh ngang.
// Bài Hướng dẫn dùng thêm setHighlight (khung xanh chỉ vào cột / hạt / thanh ngang), setMarkCounted, setLocked,
// setColumnsExact + setFitFrame (bàn tính ít cột thu gọn vào giữa) và các hàm get…Rect để vẽ chú thích đè lên bàn tính;
// bài Chia dùng setDivider (vạch nét đứt giữa số bị chia và thương) và setArrows (mũi tên dưới cột đang chia / cột ghi thương)
public class AbacusView extends View {

    public static final int MIN_COLUMNS = 3;
    public static final int MAX_COLUMNS = 23;
    public static final int DEFAULT_COLUMNS = 12;

    // Kiểu dáng (app:abacusStyle)
    // board: Bàn tính tự do: khung màu kem đậm có viền bốn phía, trong khung nền kem, cột đầu/cuối cách xa viền
    public static final int STYLE_BOARD = 0;
    // practice: màn Luyện tập: chỉ có viền gỗ trên/dưới, trong khung trong suốt (lộ nền mặt nước của layout),
    // hạt trải hết bề ngang, thanh ngang gỗ sáng viền tối như bàn tính cũ
    public static final int STYLE_PRACTICE = 1;

    // Khung tô sáng (setHighlight), dùng trong bài Hướng dẫn để chỉ vào một phần của bàn tính
    public static final int HIGHLIGHT_NONE = 0;
    public static final int HIGHLIGHT_RODS = 1;   // từng cột một khung (hoặc chỉ một cột)
    public static final int HIGHLIGHT_UPPER = 2;  // dãy hạt trên
    public static final int HIGHLIGHT_LOWER = 3;  // dãy hạt dưới
    public static final int HIGHLIGHT_BEAM = 4;   // thanh ngang
    public static final int HIGHLIGHT_DOTS = 5;   // điểm chấm định vị trên thanh ngang

    // Tỉ lệ theo chiều cao hạt
    private static final float SPACING = 2.09f;
    private static final float ROD = 0.24f;
    private static final float UPPER = 2.3f;         // ngăn trên
    private static final float LOWER = 5.45f;        // ngăn dưới
    private static final float BEAD_GAP = 0f;        // khe giữa các hạt dưới: hạt nằm sát nhau
    private static final float DIGIT_BAND = 1.1f;    // hàng số dưới khung
    private static final float LABEL_BAND = 1.0f;    // hàng ô chữ +2 / −6 dưới hàng số (setArrowBand)
    private static final float ARROW_BAND = 1.1f;    // hàng mũi tên dưới hàng ô chữ

    // Thay đổi theo kiểu dáng (xem applyStyle)
    private float beadMaxWidth;  // hạt rộng tối đa bao nhiêu lần chiều cao (thường là 2)
    private float frameSide;     // viền trái/phải
    private float frameEdge;     // viền trên/dưới
    private float beamRatio;     // thanh ngang
    private float endMargin;     // từ mép trong khung tới cột đầu/cuối, tính theo khoảng cách cột
    private float outer;         // chừa quanh bàn tính
    private int colorInner;      // 0 = trong suốt
    private int colorFrame;      // khung và viền thanh ngang
    private int colorBeamMiddle; // 0 = thanh ngang một màu
    private int colorRod;
    private int colorDot;

    private static final int COLOR_BEAD_LIGHT = 0xFFA0714F;
    private static final int COLOR_BEAD_DARK = 0xFF865A3A;
    private static final int COLOR_HELD_LIGHT = 0xFFFFCA28;
    private static final int COLOR_HELD_DARK = 0xFFF0B400;
    private static final int COLOR_RED_LIGHT = 0xFFEF5350;
    private static final int COLOR_RED_DARK = 0xFFD32F2F;
    private static final int TINT_NONE = 0;
    private static final int TINT_YELLOW = 1;
    private static final int TINT_RED = 2;
    private static final int TINT_DIM = 3;
    private static final float DIM_AMOUNT = 0.55f; // hạt không được tính: trộn 55% màu nền (setDimIdle)
    private static final int COLOR_SHADOW = 0x2E000000;
    private static final int COLOR_DIGIT = 0xFF8B5A2B;
    private static final int COLOR_HIGHLIGHT = 0xFF43A047;
    // Bài Chia dùng chung các màu này cho chữ: nâu = phía số bị chia (nhân rồi trừ), đỏ = phía thương (ước thương),
    // vàng = hạt / số đang được dùng
    public static final int COLOR_ARROW_INPUT = 0xFF5C3A1E;
    public static final int COLOR_ARROW_OUTPUT = 0xFFE53935;
    public static final int COLOR_MARK = COLOR_HELD_DARK;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint digitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrowPath = new Path();
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBox = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path beadPath = new Path();
    private final float density;
    private final int touchSlop;

    // Số cột người dùng chọn; số cột thật bị giới hạn bởi chiều rộng màn hình (xem maxColumns)
    private int requestedColumns = DEFAULT_COLUMNS;
    private int columns;
    private int maxColumns = MAX_COLUMNS;
    private boolean showDigits = true;
    // Số của từng cột, cột trái trước
    private int[] digits = new int[0];

    // Hướng dẫn: khung tô sáng, tô vàng hạt đang được tính, khoá không cho gảy
    private int highlight = HIGHLIGHT_NONE;
    private int highlightColumn = -1; // -1 = mọi cột
    private boolean markCounted;
    private int markFrom = -1;   // chỉ tô hạt các cột markFrom..markTo; -1 = mọi cột
    private int markTo = -1;
    private boolean markRed;     // tô đỏ thay vì vàng
    private boolean dimIdle;     // hạt không được tính (xa thanh ngang) vẽ mờ đi
    private boolean locked;
    private boolean displayOnly;    // chỉ để xem (mini game Soi Bàn Tính): không gảy, chạm xuyên qua view cha
    private float minColumnDp = 40; // cột hẹp nhất còn dễ gảy; chỉ để xem thì cho hẹp hơn
    private long pendingNumber = -1; // setNumberNow gọi trước khi có cột: đặt sau khi relayout
    private boolean fitFrame;    // khung chỉ rộng vừa số cột, nằm giữa view (thay vì phủ hết bề ngang)
    // Bài Chia: vạch chia nằm sau cột dividerAfter (-1 = không có); mũi tên dưới cột inputColumn / outputColumn
    private int dividerAfter = -1;
    private boolean arrowBand;
    private int inputColumn = -1;
    private int outputColumn = -1;
    private String inputLabel, outputLabel;

    // Mép trên hiện tại của từng hạt: đang kéo hoặc đang trượt về chỗ
    private float[] upperTop = new float[0];
    private float[][] lowerTop = new float[0][4];
    private ValueAnimator[] snaps = new ValueAnimator[0];

    // Kích thước (pixel), tính lại mỗi khi đổi cỡ màn hình, số cột hoặc bật/tắt hàng số
    private float h, beadW, spacing, rodW, pitch, upperTravel, lowerTravel;
    private float frameL, frameT, frameR, frameB, sideThick, edgeThick;
    private float innerTop, innerBottom, beamTop, beamBottom, firstRodX;
    private float digitY, arrowTop, arrowSize, labelMid, labelH;

    // Ngón tay đang giữ hạt nào (theo mã ngón tay)
    private final SparseArray<Drag> drags = new SparseArray<>();

    private static class Drag {
        int column;
        boolean upper;
        int index;      // hạt dưới thứ mấy (0 = sát thanh ngang)
        float offset;   // ngón tay cách mép trên hạt bao nhiêu
        float downX, downY;
        boolean moved;
        boolean atStop = true;
    }

    // Tạo trong code: kiểu board, 12 cột, có hàng số; đổi bằng setColumns, setShowDigits
    public AbacusView(Context context) {
        this(context, null);
    }

    public AbacusView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        // Chạm hạt chỉ kêu tiếng hạt: clickable (không listener) để ClickSound coi bàn tính là lớp chặn,
        // không tìm xuống view cha có listener (ví dụ gốc màn chơi: chạm chỗ trống ẩn bàn phím) rồi phát tiếng click
        setClickable(true);
        fill.setStyle(Paint.Style.FILL);
        digitPaint.setColor(COLOR_DIGIT);
        digitPaint.setTextAlign(Paint.Align.CENTER);
        highlightPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setColor(COLOR_HIGHLIGHT);
        highlightPaint.setStrokeWidth(3 * density);
        dividerPaint.setStyle(Paint.Style.STROKE);
        dividerPaint.setColor(COLOR_HIGHLIGHT);
        dividerPaint.setStrokeWidth(2.5f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
        labelBox.setStrokeWidth(2 * density);
        dividerPaint.setPathEffect(new DashPathEffect(new float[]{8 * density, 6 * density}, 0));
        setSaveEnabled(true);

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.AbacusView);
        applyStyle(a.getInt(R.styleable.AbacusView_abacusStyle, STYLE_BOARD));
        requestedColumns = a.getInt(R.styleable.AbacusView_columns, DEFAULT_COLUMNS);
        showDigits = a.getBoolean(R.styleable.AbacusView_showDigits, true);
        a.recycle();
    }

    private void applyStyle(int style) {
        if (style == STYLE_PRACTICE) {
            beadMaxWidth = 3f;
            frameSide = 0f;
            frameEdge = 0.6f;
            beamRatio = 0.5f;
            endMargin = 0.5f;
            outer = 0f;
            colorInner = 0;
            colorFrame = 0xFF310F03;
            colorBeamMiddle = 0xFFFCE4B4;
            colorRod = 0xFF774F2C;
            colorDot = 0xFF310F03;
            // Hàng số nằm trên nền nước xanh: chữ nâu đậm như viền khung, in đậm cho dễ đọc
            digitPaint.setColor(0xFF310F03);
            digitPaint.setFakeBoldText(true);
        } else {
            beadMaxWidth = 2f;
            frameSide = 0.24f;
            frameEdge = 0.36f;
            beamRatio = 0.36f;
            endMargin = 0.88f;
            outer = 0.3f;
            colorInner = 0xFFEAE3CD;
            colorFrame = 0xFFCFC19B;
            colorBeamMiddle = 0;
            colorRod = 0xFFCFC19B;
            colorDot = 0xFF8B5A2B;
            digitPaint.setColor(COLOR_DIGIT);
            digitPaint.setFakeBoldText(false);
        }
    }

    // ===================== Cài đặt từ bên ngoài =====================

    public void setColumns(int count) {
        requestedColumns = Math.max(MIN_COLUMNS, Math.min(MAX_COLUMNS, count));
        relayout();
    }

    // Như setColumns nhưng cho phép ít hơn MIN_COLUMNS (bài Hướng dẫn mở đầu với 1 cột)
    public void setColumnsExact(int count) {
        requestedColumns = Math.max(1, Math.min(MAX_COLUMNS, count));
        relayout();
    }

    // Khung chỉ rộng vừa đủ số cột và nằm giữa view; nhiều cột quá thì vẫn phủ hết bề ngang
    public void setFitFrame(boolean fit) {
        if (fitFrame == fit) return;
        fitFrame = fit;
        relayout();
    }

    // Số cột đang hiện (có thể ít hơn số đã chọn nếu màn hình hẹp)
    public int getColumns() {
        return columns;
    }

    // Số cột nhiều nhất còn vừa màn hình mà cột không hẹp quá minColumnDp (40dp cho dễ gảy; chỉ để xem: 20dp)
    public int getMaxColumns() {
        return maxColumns;
    }

    public void setShowDigits(boolean show) {
        showDigits = show;
        relayout();
    }

    // Đưa mọi hạt về 0, cả bàn chỉ kêu một tiếng
    public void clear() {
        boolean changed = false;
        for (int c = 0; c < columns; c++) {
            if (digits[c] != 0) {
                digits[c] = 0;
                snapColumn(c, false);
                changed = true;
            }
        }
        if (changed) AppSounds.playBead();
        drags.clear();
        if (changed) notifyBoardChanged();
    }

    // Đưa mọi hạt về 0 ngay, không trượt, không kêu (màn Luyện tập: sang câu mới)
    public void reset() {
        drags.clear();
        for (int c = 0; c < columns; c++) {
            if (snaps[c] != null) snaps[c].cancel();
            digits[c] = 0;
            placeColumn(c);
        }
        invalidate();
    }

    // Gảy cho bàn tính hiện số value (hạt trượt tới chỗ, cả bàn chỉ kêu một tiếng), như người dùng tự gảy:
    // báo OnBoardChangeListener nếu số đổi. Dùng trong Hướng dẫn: nút Xem mẫu, đặt số bắt đầu của bước
    public void showNumber(long value) {
        drags.clear();
        boolean changed = false;
        long rest = Math.max(0, value);
        for (int c = columns - 1; c >= 0; c--) {
            int digit = (int) (rest % 10);
            rest /= 10;
            if (digits[c] != digit) {
                digits[c] = digit;
                snapColumn(c, false);
                changed = true;
            }
        }
        if (changed) {
            AppSounds.playBead();
            notifyBoardChanged();
        }
    }

    // Vẽ khung xanh quanh một phần bàn tính; column: cột đếm từ trái (0), -1 = mọi cột
    public void setHighlight(int kind, int column) {
        highlight = kind;
        highlightColumn = column;
        invalidate();
    }

    // Hạt đang chạm thanh ngang (được tính vào số) tô vàng
    public void setMarkCounted(boolean mark) {
        setMarkCounted(mark, -1, -1, false);
    }

    // Chỉ tô hạt các cột from..to (đếm từ trái), from = -1: mọi cột; red: tô đỏ thay vì vàng
    public void setMarkCounted(boolean mark, int from, int to, boolean red) {
        markCounted = mark;
        markFrom = from;
        markTo = to;
        markRed = red;
        invalidate();
    }

    // Hạt không được tính (nằm xa thanh ngang) vẽ mờ đi để hạt đang biểu diễn số nổi bật hơn
    public void setDimIdle(boolean dim) {
        dimIdle = dim;
        invalidate();
    }

    // Vạch nét đứt giữa cột afterColumn và cột kế bên phải; -1 = bỏ vạch
    public void setDivider(int afterColumn) {
        dividerAfter = afterColumn;
        invalidate();
    }

    // Chừa một hàng dưới hàng số để vẽ mũi tên (setArrows). Bật cho cả bài để bàn tính không co giãn giữa các bước
    public void setArrowBand(boolean band) {
        if (arrowBand == band) return;
        arrowBand = band;
        relayout();
    }

    // Mũi tên nâu dưới cột đang chia, mũi tên đỏ dưới cột ghi thương; -1 = không vẽ
    public void setArrows(int input, int output) {
        setArrows(input, output, null, null);
    }

    // Như trên, kèm ô nhỏ ghi chữ (ví dụ "+2" bên thương, "−6" bên số bị chia) nằm giữa hàng số và mũi tên; null = không có ô
    public void setArrows(int input, int output, String inputLabel, String outputLabel) {
        inputColumn = input;
        outputColumn = output;
        this.inputLabel = inputLabel;
        this.outputLabel = outputLabel;
        invalidate();
    }

    // Hướng dẫn gảy từng bước: chỉ những hạt filter cho phép mới chạm / kéo được; null = mọi hạt
    public interface BeadFilter {
        boolean canTouch(int column, boolean upper, int index);
    }

    private BeadFilter beadFilter;

    public void setBeadFilter(BeadFilter filter) {
        beadFilter = filter;
    }

    // Số đang có ở cột (đếm từ trái)
    public int getDigit(int column) {
        return digits[column];
    }

    // Khoá: chạm vào bàn tính không gảy được hạt nào
    public void setLocked(boolean locked) {
        this.locked = locked;
        if (locked) {
            // Ngón khác còn đang kéo hạt: thả ra, hạt trượt về chỗ theo số hiện tại của cột
            for (int i = 0; i < drags.size(); i++) snapColumn(drags.valueAt(i).column, false);
            drags.clear();
        }
        invalidate();
    }

    // Chỉ để xem: không gảy được, không bắt chạm (thẻ chứa bàn tính bấm được), cột được hẹp tới 20dp để
    // 4 cột vẫn vừa ô nhỏ; không lưu số khi xoay vì số do màn chơi đặt lại
    public void setDisplayOnly(boolean display) {
        displayOnly = display;
        setClickable(!display);
        setSaveEnabled(!display);
        minColumnDp = display ? 20 : 40;
        if (display) drags.clear();
        relayout();
    }

    // Đặt số ngay: hạt nhảy tới chỗ, không trượt, không kêu, không báo OnBoardChangeListener
    public void setNumberNow(long value) {
        if (columns == 0) {
            pendingNumber = value; // chưa đo xong kích thước: đặt khi relayout có cột
            return;
        }
        pendingNumber = -1;
        drags.clear();
        long rest = Math.max(0, value);
        for (int c = columns - 1; c >= 0; c--) {
            if (snaps[c] != null) snaps[c].cancel();
            digits[c] = (int) (rest % 10);
            rest /= 10;
            placeColumn(c);
        }
        invalidate();
    }

    // ===================== Bố cục =====================

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        relayout();
    }

    private void relayout() {
        float width = getWidth(), height = getHeight();
        if (width == 0 || height == 0) return;

        // Khung cố định: phủ hết bề ngang và chiều cao trang, không đổi khi thêm bớt cột.
        // unit = chiều cao hạt lớn nhất mà khung vừa chiều cao; độ dày khung, thanh ngang, cột tính theo unit
        float digitBand = showDigits ? DIGIT_BAND : 0;
        float band = arrowBand ? LABEL_BAND + ARROW_BAND : 0;
        float frameHeight = 2 * frameEdge + UPPER + beamRatio + LOWER;
        float unit = height / (2 * outer + frameHeight + digitBand + band);
        sideThick = frameSide * unit;
        edgeThick = frameEdge * unit;
        frameL = outer * unit;
        frameR = width - outer * unit;
        frameT = outer * unit;
        frameB = frameT + frameHeight * unit;
        innerTop = frameT + edgeThick;
        innerBottom = frameB - edgeThick;
        float innerW = frameR - frameL - 2 * sideThick;

        // Cột rộng tối thiểu minColumnDp; các cột chia đều bề ngang khung
        maxColumns = Math.max(MIN_COLUMNS, Math.min(MAX_COLUMNS,
                (int) (innerW / (minColumnDp * density) - 2 * endMargin + 1)));
        resizeColumns(Math.min(requestedColumns, maxColumns));
        if (fitFrame) {
            float needed = (columns - 1 + 2 * endMargin) * SPACING * unit;
            if (needed < innerW) {
                innerW = needed;
                frameL = (width - innerW) / 2f - sideThick;
                frameR = frameL + innerW + 2 * sideThick;
            }
        }
        spacing = innerW / (columns - 1 + 2 * endMargin);
        firstRodX = frameL + sideThick + spacing * endMargin;

        // Hạt rộng gấp 2 cao; nhiều cột thì hạt hẹp lại, thấp đi để vẫn dẹt (rộng ít nhất gấp 1,5 cao),
        // phần chiều cao dư thành khoảng trống cho hạt trượt
        beadW = Math.min(beadMaxWidth * unit, spacing * 0.96f);
        h = Math.min(unit, beadW / 1.5f);
        rodW = Math.min(ROD * unit, beadW * 0.15f);
        pitch = h * (1 + BEAD_GAP);
        float beam = beamRatio * unit;
        float upper = (innerBottom - innerTop - beam) * UPPER / (UPPER + LOWER);
        beamTop = innerTop + upper;
        beamBottom = beamTop + beam;
        upperTravel = upper - h;
        lowerTravel = (innerBottom - beamBottom) - (4 * pitch - BEAD_GAP * h);

        digitPaint.setTextSize(0.6f * unit);
        digitY = frameB + 0.55f * unit - (digitPaint.descent() + digitPaint.ascent()) / 2f;
        labelMid = frameB + (digitBand + LABEL_BAND / 2f) * unit;
        labelH = 0.8f * unit;
        labelPaint.setTextSize(0.5f * unit);
        arrowTop = frameB + (digitBand + LABEL_BAND + 0.1f) * unit;
        arrowSize = 0.9f * unit;

        for (int c = 0; c < columns; c++) {
            if (snaps[c] != null) snaps[c].cancel();
            placeColumn(c);
        }
        drags.clear();
        invalidate();
        if (pendingNumber >= 0) setNumberNow(pendingNumber);
    }

    // Đổi số cột: giữ số cũ dồn về bên phải (hàng đơn vị vẫn là cột cuối)
    private void resizeColumns(int count) {
        if (count == columns && digits.length == count) return;
        int[] newDigits = new int[count];
        for (int i = 1; i <= Math.min(count, digits.length); i++) {
            newDigits[count - i] = digits[digits.length - i];
        }
        for (ValueAnimator snap : snaps) {
            if (snap != null) snap.cancel();
        }
        digits = newDigits;
        columns = count;
        upperTop = new float[count];
        lowerTop = new float[count][4];
        snaps = new ValueAnimator[count];
    }

    private float rodX(int column) {
        return firstRodX + column * spacing;
    }

    // Chỗ cao nhất hạt dưới thứ k lên được (cả cột dồn sát thanh ngang); thấp nhất là cộng thêm lowerTravel
    private float lowerMin(int k) {
        return beamBottom + k * pitch;
    }

    // Chỗ nằm yên của hạt theo số của cột
    private float upperRest(int digit) {
        return digit >= 5 ? innerTop + upperTravel : innerTop;
    }

    private float lowerRest(int digit, int k) {
        return k < digit % 5 ? lowerMin(k) : lowerMin(k) + lowerTravel;
    }

    private void placeColumn(int c) {
        upperTop[c] = upperRest(digits[c]);
        for (int k = 0; k < 4; k++) lowerTop[c][k] = lowerRest(digits[c], k);
    }

    // Đọc số của cột từ vị trí hạt: hạt nào gần thanh ngang hơn thì được tính
    private int readColumn(int c) {
        int value = upperTop[c] > innerTop + upperTravel / 2f ? 5 : 0;
        for (int k = 0; k < 4; k++) {
            if (lowerTop[c][k] < lowerMin(k) + lowerTravel / 2f) value++;
        }
        return value;
    }

    // Hạt trượt từ chỗ đang ở về chỗ nằm yên theo digits[c]; sound: kêu khi hạt chạm chỗ dừng
    private void snapColumn(int c, boolean sound) {
        if (snaps[c] != null) snaps[c].cancel();
        float fromUpper = upperTop[c];
        float[] fromLower = lowerTop[c].clone();
        float toUpper = upperRest(digits[c]);
        float[] toLower = new float[4];
        float distance = Math.abs(toUpper - fromUpper);
        for (int k = 0; k < 4; k++) {
            toLower[k] = lowerRest(digits[c], k);
            distance = Math.max(distance, Math.abs(toLower[k] - fromLower[k]));
        }
        if (distance < 1) {
            placeColumn(c);
            invalidate();
            return;
        }
        ValueAnimator snap = ValueAnimator.ofFloat(0f, 1f);
        snap.setDuration(Math.min(140, (long) (60 + 80 * distance / h)));
        snap.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            upperTop[c] = fromUpper + (toUpper - fromUpper) * t;
            for (int k = 0; k < 4; k++) lowerTop[c][k] = fromLower[k] + (toLower[k] - fromLower[k]) * t;
            invalidate();
        });
        snap.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (sound) AppSounds.playBead();
            }
        });
        snaps[c] = snap;
        snap.start();
    }

    // ===================== Vẽ =====================

    @Override
    protected void onDraw(Canvas canvas) {
        if (columns == 0) return;

        // Khung: viền trên, dưới, hai bên (kiểu practice không có viền bên); trong khung tô màu hoặc để trong suốt
        fill.setColor(colorFrame);
        canvas.drawRect(frameL, frameT, frameR, innerTop, fill);
        canvas.drawRect(frameL, innerBottom, frameR, frameB, fill);
        if (sideThick > 0) {
            canvas.drawRect(frameL, innerTop, frameL + sideThick, innerBottom, fill);
            canvas.drawRect(frameR - sideThick, innerTop, frameR, innerBottom, fill);
        }
        if (colorInner != 0) {
            fill.setColor(colorInner);
            canvas.drawRect(frameL + sideThick, innerTop, frameR - sideThick, innerBottom, fill);
        }

        // Cột
        fill.setColor(colorRod);
        for (int c = 0; c < columns; c++) {
            float x = rodX(c);
            canvas.drawRect(x - rodW / 2f, innerTop, x + rodW / 2f, innerBottom, fill);
        }

        // Thanh ngang chạy hết bề ngang khung; kiểu practice: viền tối, giữa gỗ sáng
        fill.setColor(colorFrame);
        canvas.drawRect(frameL, beamTop, frameR, beamBottom, fill);
        if (colorBeamMiddle != 0) {
            float edge = (beamBottom - beamTop) * 0.24f;
            fill.setColor(colorBeamMiddle);
            canvas.drawRect(frameL + sideThick, beamTop + edge, frameR - sideThick, beamBottom - edge, fill);
        }

        // Chấm định vị trên thanh ngang: cột đơn vị và cứ 3 cột một (nghìn, triệu…)
        fill.setColor(colorDot);
        float dot = Math.max(3 * density, 0.08f * h);
        float beamMid = (beamTop + beamBottom) / 2f;
        for (int c = 0; c < columns; c++) {
            if ((columns - 1 - c) % 3 == 0) {
                float x = rodX(c);
                canvas.drawRect(x - dot / 2f, beamMid - dot / 2f, x + dot / 2f, beamMid + dot / 2f, fill);
            }
        }

        for (int c = 0; c < columns; c++) {
            float x = rodX(c);
            boolean marked = markCounted && drags.size() == 0
                    && (markFrom < 0 || markFrom <= c && c <= markTo);
            drawBead(canvas, x, upperTop[c], beadTint(isHeld(c, true, 0), digits[c] >= 5, marked));
            for (int k = 0; k < 4; k++) {
                drawBead(canvas, x, lowerTop[c][k], beadTint(isHeld(c, false, k), k < digits[c] % 5, marked));
            }
            if (showDigits) canvas.drawText(String.valueOf(digits[c]), x, digitY, digitPaint);
        }
        drawHighlight(canvas);
        drawDivisionMarks(canvas);
    }

    private void drawDivisionMarks(Canvas canvas) {
        if (dividerAfter >= 0 && dividerAfter < columns - 1) {
            float x = (rodX(dividerAfter) + rodX(dividerAfter + 1)) / 2f;
            canvas.drawLine(x, frameT, x, frameB, dividerPaint);
        }
        if (!arrowBand) return;
        drawArrow(canvas, inputColumn, COLOR_ARROW_INPUT);
        drawArrow(canvas, outputColumn, COLOR_ARROW_OUTPUT);
        drawLabel(canvas, inputColumn, inputLabel, COLOR_ARROW_INPUT);
        drawLabel(canvas, outputColumn, outputLabel, COLOR_ARROW_OUTPUT);
    }

    // Ô nhỏ nền kem viền màu, chữ cùng màu, ngay trên mũi tên của cột
    private void drawLabel(Canvas canvas, int column, String text, int color) {
        if (text == null || column < 0 || column >= columns) return;
        float x = rodX(column);
        float halfW = Math.max(labelH * 0.8f, labelPaint.measureText(text) / 2f + labelH * 0.35f);
        float top = labelMid - labelH / 2f, bottom = labelMid + labelH / 2f;
        float r = labelH * 0.3f;
        labelBox.setStyle(Paint.Style.FILL);
        labelBox.setColor(0xFFFFFDF6);
        canvas.drawRoundRect(x - halfW, top, x + halfW, bottom, r, r, labelBox);
        labelBox.setStyle(Paint.Style.STROKE);
        labelBox.setColor(color);
        canvas.drawRoundRect(x - halfW, top, x + halfW, bottom, r, r, labelBox);
        labelPaint.setColor(color);
        canvas.drawText(text, x, labelMid - (labelPaint.descent() + labelPaint.ascent()) / 2f, labelPaint);
    }

    // Mũi tên chỉ lên: đầu tam giác, thân hình chữ nhật, cao arrowSize
    private void drawArrow(Canvas canvas, int column, int color) {
        if (column < 0 || column >= columns) return;
        float x = rodX(column);
        float head = arrowSize * 0.5f;
        float halfW = Math.min(arrowSize * 0.5f, spacing * 0.4f);
        float stem = halfW * 0.45f;
        arrowPath.reset();
        arrowPath.moveTo(x, arrowTop);
        arrowPath.lineTo(x + halfW, arrowTop + head);
        arrowPath.lineTo(x + stem, arrowTop + head);
        arrowPath.lineTo(x + stem, arrowTop + arrowSize);
        arrowPath.lineTo(x - stem, arrowTop + arrowSize);
        arrowPath.lineTo(x - stem, arrowTop + head);
        arrowPath.lineTo(x - halfW, arrowTop + head);
        arrowPath.close();
        fill.setColor(color);
        canvas.drawPath(arrowPath, fill);
    }

    private void drawHighlight(Canvas canvas) {
        if (highlight == HIGHLIGHT_NONE) return;
        float pad = 0.25f * h;
        float r = 0.35f * h;
        int from = highlightColumn >= 0 ? highlightColumn : 0;
        int to = highlightColumn >= 0 ? highlightColumn : columns - 1;
        if (from >= columns) return;
        float left = rodX(from) - beadW / 2f - pad;
        float right = rodX(to) + beadW / 2f + pad;
        if (highlight == HIGHLIGHT_RODS) {
            for (int c = from; c <= to; c++) {
                float x = rodX(c);
                canvas.drawRoundRect(x - beadW / 2f - pad / 2f, frameT + pad / 2f,
                        x + beadW / 2f + pad / 2f, frameB - pad / 2f, r, r, highlightPaint);
            }
        } else if (highlight == HIGHLIGHT_UPPER) {
            canvas.drawRoundRect(left, innerTop - pad / 2f, right, beamTop + pad / 2f, r, r, highlightPaint);
        } else if (highlight == HIGHLIGHT_LOWER) {
            canvas.drawRoundRect(left, beamBottom - pad / 2f, right, innerBottom + pad / 2f, r, r, highlightPaint);
        } else if (highlight == HIGHLIGHT_BEAM) {
            canvas.drawRoundRect(frameL + pad / 2f, beamTop - pad, frameR - pad / 2f, beamBottom + pad, r, r,
                    highlightPaint);
        } else if (highlight == HIGHLIGHT_DOTS) {
            float dotR = Math.max(6 * density, 0.16f * h);
            float beamMid = (beamTop + beamBottom) / 2f;
            for (int c = from; c <= to; c++) {
                if ((columns - 1 - c) % 3 == 0) {
                    float x = rodX(c);
                    canvas.drawCircle(x, beamMid, dotR, highlightPaint);
                }
            }
        }
    }

    private boolean isHeld(int column, boolean upper, int index) {
        for (int i = 0; i < drags.size(); i++) {
            Drag d = drags.valueAt(i);
            if (d.column == column && d.upper == upper && (upper || d.index == index)) return true;
        }
        return false;
    }

    // Hạt lục giác dẹt: mặt trên và dưới phẳng rộng 40% bề ngang, nhọn ở giữa;
    // nửa trên sáng, nửa dưới sẫm hơn một chút, bóng mờ lệch xuống dưới bên phải.
    // Hạt đang giữ màu vàng để biết mình đang kéo hạt nào; hạt được tô (setMarkCounted) vàng hoặc đỏ
    // held: đang kéo; counted: hạt đang chạm thanh ngang (được tính vào số); marked: cột đang được tô (setMarkCounted)
    private int beadTint(boolean held, boolean counted, boolean marked) {
        if (held) return TINT_YELLOW;
        if (counted && marked) return markRed ? TINT_RED : TINT_YELLOW;
        if (!counted && dimIdle) return TINT_DIM;
        return TINT_NONE;
    }

    // Trộn màu hạt với nền trong khung (hạt mờ đi nhưng vẫn đặc, không lộ cột phía sau)
    private int dimmed(int color) {
        int back = colorInner != 0 ? colorInner : 0xFFFFFFFF;
        float t = DIM_AMOUNT;
        int r = Math.round(((color >> 16) & 0xFF) * (1 - t) + ((back >> 16) & 0xFF) * t);
        int g = Math.round(((color >> 8) & 0xFF) * (1 - t) + ((back >> 8) & 0xFF) * t);
        int b = Math.round((color & 0xFF) * (1 - t) + (back & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void drawBead(Canvas canvas, float x, float top, int tint) {
        float bottom = top + h, mid = top + h / 2f;
        float half = beadW / 2f, flat = beadW * 0.2f;

        float s = Math.max(1f, 0.04f * h);
        beadPath.reset();
        beadPath.moveTo(x - flat + s, top + s);
        beadPath.lineTo(x + flat + s, top + s);
        beadPath.lineTo(x + half + s, mid + s);
        beadPath.lineTo(x + flat + s, bottom + s);
        beadPath.lineTo(x - flat + s, bottom + s);
        beadPath.lineTo(x - half + s, mid + s);
        beadPath.close();
        fill.setColor(COLOR_SHADOW);
        canvas.drawPath(beadPath, fill);

        beadPath.reset();
        beadPath.moveTo(x - flat, top);
        beadPath.lineTo(x + flat, top);
        beadPath.lineTo(x + half, mid);
        beadPath.lineTo(x - half, mid);
        beadPath.close();
        fill.setColor(tint == TINT_YELLOW ? COLOR_HELD_LIGHT : tint == TINT_RED ? COLOR_RED_LIGHT
                : tint == TINT_DIM ? dimmed(COLOR_BEAD_LIGHT) : COLOR_BEAD_LIGHT);
        canvas.drawPath(beadPath, fill);

        beadPath.reset();
        beadPath.moveTo(x - half, mid);
        beadPath.lineTo(x + half, mid);
        beadPath.lineTo(x + flat, bottom);
        beadPath.lineTo(x - flat, bottom);
        beadPath.close();
        fill.setColor(tint == TINT_YELLOW ? COLOR_HELD_DARK : tint == TINT_RED ? COLOR_RED_DARK
                : tint == TINT_DIM ? dimmed(COLOR_BEAD_DARK) : COLOR_BEAD_DARK);
        canvas.drawPath(beadPath, fill);
    }

    // ===================== Toạ độ cho lớp chú thích (bài Hướng dẫn) =====================

    public float getRodX(int column) {
        return rodX(column);
    }

    public float getBeadWidth() {
        return beadW;
    }

    public float getBeadHeight() {
        return h;
    }

    public void getFrameRect(RectF out) {
        out.set(frameL, frameT, frameR, frameB);
    }

    public void getBeamRect(RectF out) {
        out.set(frameL, beamTop, frameR, beamBottom);
    }

    // Hạt trên (upper) hoặc hạt dưới thứ index (0 = sát thanh ngang) của cột, theo chỗ hạt đang nằm
    public void getBeadRect(int column, boolean upper, int index, RectF out) {
        float x = rodX(column);
        float top = upper ? upperTop[column] : lowerTop[column][index];
        out.set(x - beadW / 2f, top, x + beadW / 2f, top + h);
    }

    // Cột có chấm định vị trên thanh ngang (cột đơn vị và cứ 3 cột một)
    public boolean hasDot(int column) {
        return (columns - 1 - column) % 3 == 0;
    }

    // ===================== Chạm =====================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (displayOnly) return false;
        if (locked) return true;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int i = event.getActionIndex();
                startDrag(event.getPointerId(i), event.getX(i), event.getY(i));
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    Drag d = drags.get(event.getPointerId(i));
                    if (d != null) moveDrag(d, event.getX(i), event.getY(i));
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int id = event.getPointerId(event.getActionIndex());
                Drag d = drags.get(id);
                drags.remove(id);
                if (d != null) endDrag(d);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                for (int i = 0; i < drags.size(); i++) {
                    Drag d = drags.valueAt(i);
                    digits[d.column] = readColumn(d.column);
                    snapColumn(d.column, true);
                }
                drags.clear();
                invalidate();
                break;
        }
        return true;
    }

    private void startDrag(int pointerId, float x, float y) {
        if (spacing == 0) return;
        int c = Math.round((x - firstRodX) / spacing);
        // Chỉ bắt khi chạm trúng hạt: chạm vào cột, khung hay khoảng trống thì không làm gì, tránh gảy nhầm
        if (c < 0 || c >= columns || Math.abs(x - rodX(c)) > beadW / 2f) return;
        // Cột đang có ngón khác giữ thì bỏ qua, tránh hai ngón giành nhau một cột
        for (int i = 0; i < drags.size(); i++) {
            if (drags.valueAt(i).column == c) return;
        }

        Drag d = new Drag();
        d.column = c;
        d.downX = x;
        d.downY = y;
        // Nếu có khe giữa các hạt dưới (BEAD_GAP), chạm vào khe vẫn tính là chạm hạt gần hơn
        float slack = BEAD_GAP * h / 2f;
        if (y >= upperTop[c] && y <= upperTop[c] + h) {
            d.upper = true;
        } else {
            d.index = -1;
            for (int k = 0; k < 4 && d.index < 0; k++) {
                if (y >= lowerTop[c][k] - slack && y <= lowerTop[c][k] + h + slack) d.index = k;
            }
            if (d.index < 0) return;
        }
        if (beadFilter != null && !beadFilter.canTouch(c, d.upper, d.index)) return;
        d.offset = y - (d.upper ? upperTop[c] : lowerTop[c][d.index]);
        if (snaps[c] != null) snaps[c].cancel();
        drags.put(pointerId, d);
        // Đang giữ hạt: trang chứa bàn tính (cuộn dọc, lướt ngang như trong Hướng dẫn) không được giành lấy cú kéo
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        invalidate();
    }

    private void moveDrag(Drag d, float x, float y) {
        if (!d.moved && Math.hypot(x - d.downX, y - d.downY) < touchSlop) return;
        d.moved = true;
        int c = d.column;
        float top = y - d.offset;
        float min, max;
        if (d.upper) {
            min = innerTop;
            max = innerTop + upperTravel;
            top = Math.max(min, Math.min(max, top));
            upperTop[c] = top;
        } else {
            int k = d.index;
            min = lowerMin(k);
            max = min + lowerTravel;
            top = Math.max(min, Math.min(max, top));
            float[] col = lowerTop[c];
            col[k] = top;
            // Đẩy các hạt phía dưới xuống và phía trên lên theo hạt đang kéo
            for (int j = k + 1; j < 4; j++) col[j] = Math.max(col[j], col[j - 1] + pitch);
            for (int j = k - 1; j >= 0; j--) col[j] = Math.min(col[j], col[j + 1] - pitch);
        }
        // Hạt kêu lúc chạm điểm dừng, như hạt thật va vào thanh ngang hay khung
        boolean atStop = top == min || top == max;
        if (atStop && !d.atStop) AppSounds.playBead();
        d.atStop = atStop;
        invalidate();
    }

    private void endDrag(Drag d) {
        int c = d.column;
        int before = digits[c];
        if (!d.moved) {
            // Chạm nhẹ: gảy hạt đó (hạt dưới kéo theo các hạt cùng phía)
            int digit = digits[c];
            if (d.upper) {
                digit = digit >= 5 ? digit - 5 : digit + 5;
            } else {
                int lower = digit % 5;
                int newLower = d.index < lower ? d.index : d.index + 1;
                digit = digit - lower + newLower;
            }
            digits[c] = digit;
        } else {
            digits[c] = readColumn(c);
        }
        snapColumn(c, true);
        invalidate();
        if (digits[c] != before) notifyBoardChanged();
    }

    // ===================== Báo số đang hiện (màn Luyện tập chẩn đoán từng bước, Hướng dẫn kiểm tra số đích) =====================

    // Gọi mỗi khi người dùng gảy xong làm số trên bàn tính đổi (không gọi khi app tự reset())
    public interface OnBoardChangeListener {
        void onBoardChanged(String board);
    }

    private OnBoardChangeListener boardListener;

    public void setOnBoardChangeListener(OnBoardChangeListener listener) {
        boardListener = listener;
    }

    // Số đang hiện, đọc các cột từ trái sang phải, ví dụ "000000000146"
    public String boardDigits() {
        StringBuilder sb = new StringBuilder(columns);
        for (int c = 0; c < columns; c++) sb.append(digits[c]);
        return sb.toString();
    }

    private void notifyBoardChanged() {
        if (boardListener != null) boardListener.onBoardChanged(boardDigits());
    }

    // ===================== Giữ số khi xoay / app bị tắt nền =====================

    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("super", super.onSaveInstanceState());
        state.putIntArray("digits", digits);
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable saved) {
        if (saved instanceof Bundle) {
            Bundle state = (Bundle) saved;
            super.onRestoreInstanceState(state.getParcelable("super"));
            int[] restored = state.getIntArray("digits");
            if (restored != null) {
                digits = restored;
                columns = 0; // để relayout dồn lại số theo số cột hiện tại
                relayout();
            }
        } else {
            super.onRestoreInstanceState(saved);
        }
    }
}

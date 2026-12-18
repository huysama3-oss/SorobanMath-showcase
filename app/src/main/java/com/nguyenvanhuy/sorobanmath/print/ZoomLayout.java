package com.nguyenvanhuy.sorobanmath.print;

import android.content.Context;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.OverScroller;

// Khung chứa một view con cho phép chụm hai ngón để phóng to/thu nhỏ, kéo để di chuyển, vuốt để cuộn theo đà,
// chạm hai lần để phóng nhanh. Thay cho ScrollView ở màn xem trước phiếu bài tập.
// Con được đo rộng bằng khung, cao tùy nội dung; phóng to bằng scale + translation (gốc ở góc trên trái).
public class ZoomLayout extends FrameLayout {

    private static final float MIN_SCALE = 1f;
    private static final float MAX_SCALE = 4f;
    private static final float DOUBLE_TAP_SCALE = 2.5f;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private final OverScroller scroller;

    // Báo mỗi khi tỉ lệ phóng hoặc vị trí thay đổi (màn xem trước dùng để vẽ lại phần đang nhìn cho nét)
    public interface OnTransformListener {
        void onTransform();
    }

    private float scale = 1f;
    private float tx = 0f;
    private float ty = 0f;
    private float lastScale = 1f;
    private float lastTx = 0f;
    private float lastTy = 0f;
    private OnTransformListener transformListener;

    private final Runnable flingStep = new Runnable() {
        @Override
        public void run() {
            if (scroller.computeScrollOffset()) {
                tx = scroller.getCurrX();
                ty = scroller.getCurrY();
                applyTransform();
                postOnAnimation(this);
            }
        }
    };

    public ZoomLayout(Context context) {
        this(context, null);
    }

    public ZoomLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        scroller = new OverScroller(context);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                zoomTo(scale * detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                return true;
            }
        });
        // Tắt kiểu "chạm hai lần rồi kéo để phóng" vì chạm hai lần đã dùng để phóng nhanh
        scaleDetector.setQuickScaleEnabled(false);

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                scroller.forceFinished(true);
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                // Đang chụm hai ngón thì chỉ phóng, không kéo
                if (scaleDetector.isInProgress()) return false;
                tx -= distanceX;
                ty -= distanceY;
                applyTransform();
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                View child = getContent();
                if (child == null) return false;
                scroller.fling((int) tx, (int) ty, (int) velocityX, (int) velocityY,
                        (int) minTx(child), 0, (int) minTy(child), 0);
                postOnAnimation(flingStep);
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                zoomTo(scale > MIN_SCALE ? MIN_SCALE : DOUBLE_TAP_SCALE, e.getX(), e.getY());
                return true;
            }
        });
    }

    public void setOnTransformListener(OnTransformListener listener) {
        transformListener = listener;
    }

    public float getScale() {
        return scale;
    }

    // Vị trí góc trên trái của nội dung trên màn hình (đã gồm phóng to)
    public float getContentX() {
        return tx;
    }

    public float getContentY() {
        return ty;
    }

    // Về cỡ gốc, cuộn lên đầu (dùng khi nội dung thay đổi)
    public void reset() {
        scroller.forceFinished(true);
        scale = 1f;
        tx = 0f;
        ty = 0f;
        applyTransform();
    }

    // Phóng tới tỉ lệ mới mà điểm (focusX, focusY) trên màn hình vẫn đứng yên
    private void zoomTo(float newScale, float focusX, float focusY) {
        newScale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, newScale));
        float ratio = newScale / scale;
        tx = focusX - (focusX - tx) * ratio;
        ty = focusY - (focusY - ty) * ratio;
        scale = newScale;
        applyTransform();
    }

    private View getContent() {
        return getChildCount() > 0 ? getChildAt(0) : null;
    }

    private float minTx(View child) {
        return Math.min(0f, getWidth() - child.getWidth() * scale);
    }

    private float minTy(View child) {
        return Math.min(0f, getHeight() - child.getHeight() * scale);
    }

    // Giữ nội dung không bị kéo ra khỏi khung rồi áp dụng lên view con
    private void applyTransform() {
        View child = getContent();
        if (child == null) return;
        tx = Math.max(minTx(child), Math.min(0f, tx));
        ty = Math.max(minTy(child), Math.min(0f, ty));
        child.setPivotX(0f);
        child.setPivotY(0f);
        child.setScaleX(scale);
        child.setScaleY(scale);
        child.setTranslationX(tx);
        child.setTranslationY(ty);
        // Chỉ báo khi thật sự đổi (onLayout cũng gọi lại hàm này)
        if (scale != lastScale || tx != lastTx || ty != lastTy) {
            lastScale = scale;
            lastTx = tx;
            lastTy = ty;
            if (transformListener != null) transformListener.onTransform();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        View child = getContent();
        if (child != null) {
            child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        }
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        View child = getContent();
        if (child != null) {
            child.layout(0, 0, child.getMeasuredWidth(), child.getMeasuredHeight());
            applyTransform();
        }
    }

    // Mọi thao tác chạm đều do khung xử lý (các trang chỉ là ảnh, không cần nhận chạm)
    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        // Luôn đưa sự kiện cho gestureDetector để nó theo dõi đúng vị trí ngón tay (khỏi giật khi nhấc một ngón)
        gestureDetector.onTouchEvent(event);
        return true;
    }
}

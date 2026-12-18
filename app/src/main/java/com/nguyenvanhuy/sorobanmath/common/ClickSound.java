package com.nguyenvanhuy.sorobanmath.common;

import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.Checkable;

// Tiếng click cho mọi nút trong app: MainActivity và SoundDialog gửi mọi lần chạm vào đây, nên nút mới không cần thêm gì.
public final class ClickSound {

    private static final int MISS = 0, BLOCKED = 1, BUTTON = 2;
    private static final Rect rect = new Rect();
    private static float downX, downY;

    private ClickSound() {
    }

    // root: gốc của cửa sổ. Nhấc tay lên ngay chỗ vừa chạm mới tính là bấm, còn vuốt để cuộn thì không
    public static void onTouch(View root, MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
        } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            int slop = ViewConfiguration.get(root.getContext()).getScaledTouchSlop();
            if (Math.abs(event.getX() - downX) <= slop && Math.abs(event.getY() - downY) <= slop
                    && find(root, (int) event.getX(), (int) event.getY()) == BUTTON) {
                AppSounds.playClick();
            }
        }
    }

    // Tìm từ view trên cùng xuống. Lớp phủ chỉ để chặn bấm (clickable, không có listener) thì dừng lại, không bấm xuyên qua
    private static int find(View view, int x, int y) {
        if (view.getVisibility() != View.VISIBLE) return MISS;
        if (!view.getGlobalVisibleRect(rect) || !rect.contains(x, y)) return MISS;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                int found = find(group.getChildAt(i), x, y);
                if (found != MISS) return found;
            }
        }
        if (!view.isClickable()) return MISS;
        boolean button = view.isEnabled() && (view.hasOnClickListeners() || view instanceof Checkable);
        return button ? BUTTON : BLOCKED;
    }
}

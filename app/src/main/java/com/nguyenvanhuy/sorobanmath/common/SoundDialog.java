package com.nguyenvanhuy.sorobanmath.common;

import android.app.Dialog;
import android.content.Context;
import android.view.MotionEvent;
import android.view.Window;

// Hộp thoại có tiếng click: hộp thoại là cửa sổ riêng nên chạm vào không đi qua MainActivity
public class SoundDialog extends Dialog {

    public SoundDialog(Context context) {
        super(context);
    }

    public SoundDialog(Context context, int theme) {
        super(context, theme);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        Window window = getWindow();
        if (window != null) ClickSound.onTouch(window.getDecorView(), event);
        return super.dispatchTouchEvent(event);
    }
}

package com.nguyenvanhuy.sorobanmath.common;

import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

public class KeypadManager {

    // 1. CHẾ TẠO BỘ ĐÀM (Interface): Để Bàn phím gọi báo cáo về cho PlayFragment
    public interface KeypadListener {
        void onNumberPress(String number); // Báo cáo: "Sếp ơi, họ vừa bấm số..."
        void onDeletePress();              // Báo cáo: "Sếp ơi, họ bấm Xóa!"
        void onEnterPress();               // Báo cáo: "Sếp ơi, họ nộp bài (Enter)!"
    }

    // 2. HÀM KHỞI TẠO: Bắt đầu đi làm
    // Yêu cầu cấp phát cái Khung bàn phím (View) và một chiếc Bộ đàm (listener)
    public KeypadManager(View keypadLayout, KeypadListener listener) {

        // 3. Sổ tay dùng chung cho các nút bấm
        View.OnClickListener clickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Rung nhẹ khi bấm phím (bật/tắt trong Cài đặt)
                if (AppSettings.isKeypadVibrate(v.getContext())) {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                }

                int id = v.getId();

                if (id == R.id.btn_key_enter) {
                    listener.onEnterPress(); // Dùng bộ đàm gọi về!
                } else if (id == R.id.btn_key_del) {
                    listener.onDeletePress(); // Dùng bộ đàm gọi về!
                } else {
                    TextView btn = (TextView) v;
                    listener.onNumberPress(btn.getText().toString()); // Gửi con số qua bộ đàm!
                }
            }
        };

        // 4. Tìm các nút và phát sổ tay (Tìm BÊN TRONG khung keypadLayout)
        keypadLayout.findViewById(R.id.btn_key_0).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_1).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_2).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_3).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_4).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_5).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_6).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_7).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_8).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_9).setOnClickListener(clickListener);

        keypadLayout.findViewById(R.id.btn_key_del).setOnClickListener(clickListener);
        keypadLayout.findViewById(R.id.btn_key_enter).setOnClickListener(clickListener);
    }
}
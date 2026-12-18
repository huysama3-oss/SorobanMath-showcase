package com.nguyenvanhuy.sorobanmath.common;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.core.content.ContextCompat;

import com.nguyenvanhuy.sorobanmath.R;

// Hàm dùng chung cho các cửa sổ nổi (dialog) trong app
public final class Dialogs {

    private Dialogs() {
    }

    // Cửa sổ nền trong suốt, có tiếng bấm, rộng theo tỉ lệ màn hình, cao vừa nội dung
    // (dùng cho dialog In, Cài đặt…)
    public static Dialog create(Context context, int layoutId, float widthRatio) {
        Dialog dialog = new SoundDialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(layoutId);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout((int) (context.getResources().getDisplayMetrics().widthPixels * widthRatio),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dialog;
    }

    // Cửa sổ khung gỗ img_2_frame (giống dialog_custom_config):
    // nền trong suốt, rộng 85% màn hình, cao theo tỉ lệ ảnh khung để ảnh không bị kéo dãn
    public static Dialog createFramed(Context context, int layoutId) {
        Dialog dialog = create(context, layoutId, 0.85f);
        Window window = dialog.getWindow();
        if (window != null) {
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.85);
            Drawable frame = ContextCompat.getDrawable(context, R.drawable.img_2_frame);
            int height = width * frame.getIntrinsicHeight() / frame.getIntrinsicWidth();
            window.setLayout(width, height);
        }
        return dialog;
    }

    // Khung gỗ cao theo tỉ lệ ảnh; nếu nội dung cần nhiều chỗ hơn (màn hình hẹp, chữ to, thêm hàng)
    // thì kéo cao khung cho vừa, chấp nhận ảnh dãn một chút còn hơn cắt mất nút. Gọi sau khi đã
    // ẩn/hiện xong các hàng, trước dialog.show()
    public static void fitFramedHeight(Dialog dialog) {
        Window window = dialog.getWindow();
        ViewGroup content = dialog.findViewById(android.R.id.content);
        if (window == null || content == null || content.getChildCount() == 0) return;
        int width = window.getAttributes().width;
        int height = window.getAttributes().height;
        View root = content.getChildAt(0);
        // Đo tạm khi bỏ ảnh khung: ảnh nền làm chiều cao tối thiểu = chiều cao gốc của ảnh (775×715 px
        // nhân mật độ màn hình, ~1900 px trên máy 420dpi), khiến khung luôn bị kéo cao gần kín màn hình
        Drawable frame = root.getBackground();
        int left = root.getPaddingLeft(), top = root.getPaddingTop();
        int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        root.setBackground(null);
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        root.setBackground(frame);
        root.setPadding(left, top, right, bottom);
        if (root.getMeasuredHeight() > height) window.setLayout(width, root.getMeasuredHeight());
    }

    // Ô chọn trong dialog: danh sách thả xuống có vạch ngăn giữa các dòng, dòng cuối không có vạch
    public static ArrayAdapter<String> dividedAdapter(Context context, String[] labels) {
        return new ArrayAdapter<String>(context, R.layout.item_dialog_spinner, labels) {
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View row = convertView != null ? convertView
                        : LayoutInflater.from(parent.getContext()).inflate(R.layout.item_language_dropdown, parent, false);
                ((TextView) row.findViewById(android.R.id.text1)).setText(getItem(position));
                row.findViewById(R.id.view_language_divider)
                        .setVisibility(position == getCount() - 1 ? View.GONE : View.VISIBLE);
                return row;
            }
        };
    }

    // Vị trí của value trong mảng lựa chọn (để chọn sẵn trong ô chọn); không có thì lấy mục đầu
    public static int indexOf(int[] values, int value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) return i;
        }
        return 0;
    }
}

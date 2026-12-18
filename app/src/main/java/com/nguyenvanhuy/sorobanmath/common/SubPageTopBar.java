package com.nguyenvanhuy.sorobanmath.common;

import android.view.View;
import android.widget.TextView;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;

// Thanh trên của các trang mở từ trang chủ (layout_sub_top_bar): tên trang ở giữa, nút Đóng quay về trang trước.
// Trang mới: <include layout="@layout/layout_sub_top_bar" .../> trong layout rồi gọi setup ở onCreateView
public final class SubPageTopBar {

    private SubPageTopBar() {
    }

    public static void setup(Fragment page, View root, @StringRes int title) {
        ((TextView) root.findViewById(R.id.tv_top_title)).setText(title);
        root.findViewById(R.id.btn_top_close).setOnClickListener(v ->
                page.requireActivity().getSupportFragmentManager().popBackStack());
    }
}

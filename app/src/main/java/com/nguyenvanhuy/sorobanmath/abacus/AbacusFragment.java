package com.nguyenvanhuy.sorobanmath.abacus;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

// Bàn tính tự do (nút Bàn tính tự do ở trang chủ): gảy hạt thoải mái, không có câu hỏi hay tính giờ.
// Xoay ngang và ẩn thanh hệ thống để bàn tính to nhất có thể; rời trang thì trả lại màn dọc.
// Nút ⋮ mở Tuỳ chọn: số cột, hiện số dưới cột, xoá bàn tính
public class AbacusFragment extends Fragment {

    private static final int SIDEBAR_COLOR = 0xFF6A994E;
    private static final int SIDEBAR_LINE = 0xFF5E8A44;

    private AbacusView abacus;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Đổi hướng màn hình làm Activity tạo lại; trang này được khôi phục và gọi lại đây (đã ngang thì không đổi gì)
        requireActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_abacus, container, false);
        Context context = requireContext();
        float density = getResources().getDisplayMetrics().density;
        view.findViewById(R.id.abacus_sidebar)
                .setBackground(new WavePatternDrawable(SIDEBAR_COLOR, SIDEBAR_LINE, 14 * density));

        abacus = view.findViewById(R.id.abacus_view);
        int columns = AppSettings.getAbacusColumns(context);
        abacus.setColumns(columns > 0 ? columns : AbacusView.DEFAULT_COLUMNS);
        abacus.setShowDigits(AppSettings.isAbacusDigits(context));

        view.findViewById(R.id.btn_abacus_back).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
        view.findViewById(R.id.btn_abacus_reset).setOnClickListener(v -> abacus.clear());
        view.findViewById(R.id.btn_abacus_menu).setOnClickListener(v -> showMenu());
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        hideSystemBars(requireActivity().getWindow(), true);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        abacus = null;
        Activity activity = requireActivity();
        // Rời trang thật sự (không phải đang xoay màn hình): trả lại màn dọc và thanh hệ thống
        if (!activity.isChangingConfigurations()) {
            hideSystemBars(activity.getWindow(), false);
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
    }

    // Ẩn thanh trạng thái và thanh điều hướng; vuốt từ mép màn hình thì hiện tạm rồi tự ẩn
    private static void hideSystemBars(Window window, boolean hide) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
        if (hide) {
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }

    private void showMenu() {
        Context context = requireContext();
        Dialog dialog = Dialogs.create(context, R.layout.dialog_abacus_menu, 0.5f);
        // Cửa sổ nổi cũng ẩn thanh hệ thống, không thì mở Tuỳ chọn làm thanh hiện lại
        if (dialog.getWindow() != null) hideSystemBars(dialog.getWindow(), true);

        TextView tvColumns = dialog.findViewById(R.id.tv_abacus_columns);
        View btnMinus = dialog.findViewById(R.id.btn_abacus_columns_minus);
        View btnPlus = dialog.findViewById(R.id.btn_abacus_columns_plus);
        Runnable updateColumns = () -> {
            int n = abacus.getColumns();
            tvColumns.setText(String.valueOf(n));
            btnMinus.setEnabled(n > AbacusView.MIN_COLUMNS);
            btnMinus.setAlpha(n > AbacusView.MIN_COLUMNS ? 1f : 0.4f);
            btnPlus.setEnabled(n < abacus.getMaxColumns());
            btnPlus.setAlpha(n < abacus.getMaxColumns() ? 1f : 0.4f);
        };
        View.OnClickListener changeColumns = v -> {
            int n = abacus.getColumns() + (v == btnPlus ? 1 : -1);
            abacus.setColumns(n);
            AppSettings.setAbacusColumns(context, abacus.getColumns());
            updateColumns.run();
        };
        btnMinus.setOnClickListener(changeColumns);
        btnPlus.setOnClickListener(changeColumns);
        updateColumns.run();

        TextView btnDigits = dialog.findViewById(R.id.btn_abacus_show_digits);
        Runnable updateDigits = () -> {
            boolean on = AppSettings.isAbacusDigits(context);
            btnDigits.setSelected(on);
            btnDigits.setText(on ? R.string.on : R.string.off);
        };
        btnDigits.setOnClickListener(v -> {
            boolean on = !AppSettings.isAbacusDigits(context);
            AppSettings.setAbacusDigits(context, on);
            abacus.setShowDigits(on);
            updateDigits.run();
        });
        updateDigits.run();

        dialog.findViewById(R.id.btn_abacus_clear).setOnClickListener(v -> {
            abacus.clear();
            dialog.dismiss();
        });
        dialog.findViewById(R.id.btn_abacus_menu_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}

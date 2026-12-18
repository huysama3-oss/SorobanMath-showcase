package com.nguyenvanhuy.sorobanmath.home;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusFragment;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.games.GamesFragment;
import com.nguyenvanhuy.sorobanmath.guide.GuideFragment;
import com.nguyenvanhuy.sorobanmath.practice.ModeFragment;
import com.nguyenvanhuy.sorobanmath.print.PrintDialog;
import com.nguyenvanhuy.sorobanmath.settings.SettingsDialog;

// Trang chủ: nút Luyện tập; nút phụ Hướng dẫn, Mini game, Bàn tính tự do; nút tròn Thành tích, Cài đặt, In.
// Thêm chức năng mới: thêm nút trong fragment_home.xml rồi gán ở onCreateView.
// Chức năng là một trang: mở bằng openPage, trong trang gọi SubPageTopBar.setup để có nút Đóng quay về đây
public class HomeFragment extends Fragment {

    // Phải tạo khi khởi tạo Fragment (xem PrintDialog)
    private final PrintDialog printDialog = new PrintDialog(this);

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        view.findViewById(R.id.btn_home_practice).setOnClickListener(v -> openPage(new ModeFragment()));
        view.findViewById(R.id.btn_home_guide).setOnClickListener(v -> openPage(new GuideFragment()));
        view.findViewById(R.id.btn_home_games).setOnClickListener(v -> openPage(new GamesFragment()));
        view.findViewById(R.id.btn_home_abacus).setOnClickListener(v -> openPage(new AbacusFragment()));

        // Thành tích: chưa làm, giữ chỗ trên trang chủ
        view.findViewById(R.id.btn_home_achievements).setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.coming_soon, Toast.LENGTH_SHORT).show());
        view.findViewById(R.id.btn_home_settings).setOnClickListener(v -> SettingsDialog.show(requireContext()));
        view.findViewById(R.id.btn_home_print).setOnClickListener(v -> printDialog.show());

        // Vuốt từ cạnh màn hình (cử chỉ Quay lại) hoặc nút Back ở trang chủ: hỏi trước khi thoát app
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        showExitConfirmDialog();
                    }
                });
        return view;
    }

    // Mở trang con đè lên trang chủ; nút Đóng hoặc cử chỉ Quay lại sẽ về lại trang chủ
    private void openPage(Fragment page) {
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, page)
                .addToBackStack(null)
                .commit();
    }

    private void showExitConfirmDialog() {
        Dialog dialog = Dialogs.createFramed(requireContext(), R.layout.dialog_exit_confirm);
        dialog.findViewById(R.id.btn_exit_cancel).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btn_exit_confirm).setOnClickListener(v -> {
            dialog.dismiss();
            requireActivity().finishAffinity();
        });
        dialog.show();
    }
}

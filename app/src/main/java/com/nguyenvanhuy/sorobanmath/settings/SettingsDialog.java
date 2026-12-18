package com.nguyenvanhuy.sorobanmath.settings;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;

// Cài đặt: âm thanh, rung khi bấm phím, giữ màn hình sáng khi chơi,
// ngôn ngữ, kiểu hiển thị số / ngày giờ / dấu phép tính / dấu đúng sai. Chỉ lưu khi bấm Lưu
public final class SettingsDialog {

    private SettingsDialog() {
    }

    public static void show(Context context) {
        Dialog dialog = Dialogs.create(context, R.layout.dialog_settings, 0.9f);

        // Nút Bật/Tắt
        TextView btnGameSound = dialog.findViewById(R.id.btn_settings_game_sound);
        TextView btnTapSound = dialog.findViewById(R.id.btn_settings_tap_sound);
        TextView btnVibrate = dialog.findViewById(R.id.btn_settings_vibrate);
        TextView btnScreenOn = dialog.findViewById(R.id.btn_settings_screen_on);
        setupOnOffToggle(btnGameSound, AppSettings.isGameSound(context));
        setupOnOffToggle(btnTapSound, AppSettings.isTapSound(context));
        setupOnOffToggle(btnVibrate, AppSettings.isKeypadVibrate(context));
        setupOnOffToggle(btnScreenOn, AppSettings.isKeepScreenOn(context));

        Spinner spLanguage = dialog.findViewById(R.id.spinner_settings_language);
        spLanguage.setAdapter(Dialogs.dividedAdapter(context, AppSettings.LANGUAGE_NAMES));
        spLanguage.setSelection(AppSettings.getLanguageIndex());

        int[] formats = setupFormatGrid(dialog.findViewById(R.id.grid_settings_format));

        TextView tvVersion = dialog.findViewById(R.id.tv_settings_version);
        try {
            String version = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
            tvVersion.setText(context.getString(R.string.settings_version, version) + "\n"
                    + context.getString(R.string.app_copyright));
        } catch (PackageManager.NameNotFoundException e) {
            tvVersion.setText(R.string.app_copyright);
        }
        dialog.findViewById(R.id.btn_settings_contact).setOnClickListener(v -> emailAuthor(context));

        dialog.findViewById(R.id.btn_settings_cancel).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btn_settings_ok).setOnClickListener(v -> {
            AppSettings.setGameSound(context, btnGameSound.isSelected());
            AppSettings.setTapSound(context, btnTapSound.isSelected());
            AppSettings.setKeypadVibrate(context, btnVibrate.isSelected());
            AppSettings.setKeepScreenOn(context, btnScreenOn.isSelected());
            AppFormat.save(context, formats);
            Toast.makeText(context, R.string.settings_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            // Đổi ngôn ngữ sẽ tạo lại màn hình nên để sau cùng
            AppSettings.setLanguageIndex(spLanguage.getSelectedItemPosition());
        });

        dialog.show();
    }

    // Mục Format: mỗi mục một ô (3 ô một hàng), bấm vào thì chuyển sang kiểu kế tiếp.
    // Trả về mảng kiểu đang chọn trong dialog, chỉ lưu vào AppFormat khi bấm Lưu
    private static int[] setupFormatGrid(GridLayout grid) {
        int[] formats = new int[AppFormat.COUNT];
        String[] labels = grid.getResources().getStringArray(R.array.format_labels);
        LayoutInflater inflater = LayoutInflater.from(grid.getContext());
        for (int i = 0; i < AppFormat.COUNT; i++) {
            final int item = i;
            formats[item] = AppFormat.get(item);
            View cell = inflater.inflate(R.layout.item_format_option, grid, false);
            // Chia đều 3 cột
            GridLayout.LayoutParams params = (GridLayout.LayoutParams) cell.getLayoutParams();
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);

            TextView tvLabel = cell.findViewById(R.id.tv_format_label);
            TextView tvValue = cell.findViewById(R.id.tv_format_value);
            tvLabel.setText(labels[item]);
            tvValue.setText(AppFormat.sample(item, formats[item]));
            cell.setOnClickListener(v -> {
                formats[item] = AppFormat.next(item, formats[item]);
                tvValue.setText(AppFormat.sample(item, formats[item]));
            });
            grid.addView(cell);
        }
        return formats;
    }

    // Nút bật/tắt: xanh lá chữ "Bật" khi bật, nền kem chữ "Tắt" khi tắt
    private static void setupOnOffToggle(TextView toggle, boolean on) {
        toggle.setSelected(on);
        toggle.setText(on ? R.string.on : R.string.off);
        toggle.setOnClickListener(v -> {
            boolean now = !toggle.isSelected();
            toggle.setSelected(now);
            toggle.setText(now ? R.string.on : R.string.off);
        });
    }

    // Mở ứng dụng email với sẵn địa chỉ tác giả và tiêu đề góp ý
    private static void emailAuthor(Context context) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + context.getString(R.string.author_email)));
        intent.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_subject));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.no_email_app, Toast.LENGTH_SHORT).show();
        }
    }
}

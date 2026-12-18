package com.nguyenvanhuy.sorobanmath.print;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.CustomDigitPicker;
import com.nguyenvanhuy.sorobanmath.common.Dialogs;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// In phiếu bài tập: chọn phép toán (Tổng hợp: các phép được trộn), cấp độ (Tùy chỉnh: số chữ số, kỹ năng),
// giấy… rồi xuất PDF để in ra làm trên giấy.
// Tạo một lần khi khởi tạo Fragment (ô chọn nơi lưu file phải đăng ký trước khi Fragment chạy):
//     private final PrintDialog printDialog = new PrintDialog(this);
// rồi gọi printDialog.show() khi bấm nút
public class PrintDialog {

    // Lựa chọn in phiếu bài tập, giữ lại cho lần in sau
    private static final int[] PRINT_COUNT_OPTIONS = {10, 20, 30, 40, 50, 60, 80, 100};
    private static int printOperator = 1;
    private static int printLevel = 1;
    private static int printDigit1 = 1;
    private static int printDigit2 = 1;
    private static int printChainLength = QuestionMaker.CHAIN_LENGTH;
    // Tùy chỉnh: kỹ năng (QuestionMaker.SKILL_ALL = mọi kỹ năng); Tổng hợp: các phép được trộn (mỗi phép một bit)
    private static int printSkill = QuestionMaker.SKILL_ALL;
    private static int printMixedOps = QuestionMaker.ALL_MIXED_OPS;
    // Phép chia có dư (Chia, Tổng hợp)
    private static boolean printRemainder = false;
    private static boolean printVertical = false;
    private static boolean printLandscape = false;
    private static int printPaper = 1; // A4
    private static int printSize = 1; // Vừa
    private static int printCount = 30;
    private static boolean printWithAnswers = true;

    private final Fragment host;
    // Chọn nơi lưu file PDF (không cần quyền bộ nhớ), lưu xong thì ghi phiếu vào file đó
    private final ActivityResultLauncher<String> createPdfLauncher;
    // Phiếu chờ ghi vào file vừa chọn
    private WorksheetPdf pendingWorksheet;

    public PrintDialog(Fragment host) {
        this.host = host;
        createPdfLauncher = host.registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/pdf"), this::writeWorksheet);
    }

    public void show() {
        Context context = host.requireContext();
        Dialog dialog = Dialogs.create(context, R.layout.dialog_print, 0.9f);

        Spinner spOperator = dialog.findViewById(R.id.spinner_print_operator);
        Spinner spLevel = dialog.findViewById(R.id.spinner_print_level);
        Spinner spPaper = dialog.findViewById(R.id.spinner_print_paper);
        Spinner spSize = dialog.findViewById(R.id.spinner_print_size);
        Spinner spCount = dialog.findViewById(R.id.spinner_print_count);
        View layoutDigits = dialog.findViewById(R.id.layout_print_digits);
        CustomDigitPicker digitPicker = new CustomDigitPicker(context,
                dialog.findViewById(R.id.spinner_print_digit1), dialog.findViewById(R.id.spinner_print_digit2),
                dialog.findViewById(R.id.tv_print_digit1_label), dialog.findViewById(R.id.tv_print_digit2_label),
                printDigit1, printDigit2);
        digitPicker.attachSkill(dialog.findViewById(R.id.spinner_print_skill),
                dialog.findViewById(R.id.layout_print_skill), printSkill);
        digitPicker.setChainLength(printChainLength);
        digitPicker.setOperator(printOperator);

        // Tổng hợp: nút bật/tắt từng phép
        View layoutMixed = dialog.findViewById(R.id.layout_print_mixed);
        int[] mixIds = {R.id.btn_print_mix_add, R.id.btn_print_mix_sub, R.id.btn_print_mix_mul, R.id.btn_print_mix_div};
        View[] mixToggles = new View[mixIds.length];
        for (int i = 0; i < mixIds.length; i++) {
            mixToggles[i] = dialog.findViewById(mixIds[i]);
            mixToggles[i].setSelected((printMixedOps & QuestionMaker.bit(QuestionMaker.MIXABLE_OPS[i])) != 0);
            mixToggles[i].setOnClickListener(v -> v.setSelected(!v.isSelected()));
        }
        TextView btnRemainder = dialog.findViewById(R.id.btn_print_remainder);
        btnRemainder.setSelected(printRemainder);
        btnRemainder.setOnClickListener(v -> v.setSelected(!v.isSelected()));

        // Phép toán theo thứ tự nút trên màn hình, "Tổng hợp" (0) để cuối
        int[] operatorValues = {1, 2, 3, 4, 5, 0};
        String[] operatorNames = context.getResources().getStringArray(R.array.operator_names);
        String[] operatorLabels = new String[operatorValues.length];
        for (int i = 0; i < operatorLabels.length; i++) {
            operatorLabels[i] = operatorNames[operatorValues[i]];
        }
        String[] countLabels = new String[PRINT_COUNT_OPTIONS.length];
        for (int i = 0; i < countLabels.length; i++) {
            countLabels[i] = context.getResources().getQuantityString(R.plurals.questions, PRINT_COUNT_OPTIONS[i], PRINT_COUNT_OPTIONS[i]);
        }
        spOperator.setAdapter(adapter(context, operatorLabels));
        spLevel.setAdapter(adapter(context, context.getResources().getStringArray(R.array.level_names)));
        spPaper.setAdapter(adapter(context, WorksheetPdf.PAPER_NAMES));
        spSize.setAdapter(adapter(context, context.getResources().getStringArray(R.array.print_size_names)));
        spCount.setAdapter(adapter(context, countLabels));
        spOperator.setSelection(Dialogs.indexOf(operatorValues, printOperator));
        spLevel.setSelection(printLevel - 1);
        spPaper.setSelection(printPaper);
        spSize.setSelection(printSize);
        spCount.setSelection(Dialogs.indexOf(PRINT_COUNT_OPTIONS, printCount));

        TextView btnHorizontal = dialog.findViewById(R.id.btn_print_horizontal);
        TextView btnVertical = dialog.findViewById(R.id.btn_print_vertical);
        // Kiểu viết: hàng ngang hoặc đặt tính dọc (mọi câu đều đặt tính dọc được)
        boolean[] wantVertical = {printVertical};
        Runnable updateVertical = () -> {
            btnVertical.setSelected(wantVertical[0]);
            btnHorizontal.setSelected(!wantVertical[0]);
        };

        // Tùy chỉnh: hiện ô chọn số chữ số, nhãn theo ý nghĩa của từng phép toán
        AdapterView.OnItemSelectedListener digitsListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                boolean custom = spLevel.getSelectedItemPosition() + 1 == WorksheetPdf.LEVEL_CUSTOM;
                layoutDigits.setVisibility(custom ? View.VISIBLE : View.GONE);
                boolean mixed = operatorValues[spOperator.getSelectedItemPosition()] == QuestionMaker.OP_ALL;
                layoutMixed.setVisibility(mixed ? View.VISIBLE : View.GONE);
                boolean division = mixed || operatorValues[spOperator.getSelectedItemPosition()] == QuestionMaker.OP_DIV;
                btnRemainder.setVisibility(division ? View.VISIBLE : View.GONE);
                digitPicker.setOperator(operatorValues[spOperator.getSelectedItemPosition()]);
                updateVertical.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spOperator.setOnItemSelectedListener(digitsListener);
        spLevel.setOnItemSelectedListener(digitsListener);

        // Các nút bật/tắt. Mọi lựa chọn trong dialog chỉ lưu vào biến print* khi bấm Xem trước / Xuất PDF (saveSelection)
        TextView btnPortrait = dialog.findViewById(R.id.btn_print_portrait);
        TextView btnLandscape = dialog.findViewById(R.id.btn_print_landscape);
        TextView btnAnswers = dialog.findViewById(R.id.btn_print_answers);
        updateVertical.run();
        btnLandscape.setSelected(printLandscape);
        btnPortrait.setSelected(!printLandscape);
        btnAnswers.setSelected(printWithAnswers);
        btnHorizontal.setOnClickListener(v -> { wantVertical[0] = false; updateVertical.run(); });
        btnVertical.setOnClickListener(v -> { wantVertical[0] = true; updateVertical.run(); });
        btnPortrait.setOnClickListener(v -> { btnPortrait.setSelected(true); btnLandscape.setSelected(false); });
        btnLandscape.setOnClickListener(v -> { btnLandscape.setSelected(true); btnPortrait.setSelected(false); });
        btnAnswers.setOnClickListener(v -> btnAnswers.setSelected(!btnAnswers.isSelected()));

        Runnable saveSelection = () -> {
            printOperator = operatorValues[spOperator.getSelectedItemPosition()];
            printLevel = spLevel.getSelectedItemPosition() + 1;
            printDigit1 = digitPicker.digit1();
            printDigit2 = digitPicker.savedDigit2();
            printChainLength = digitPicker.chainLength();
            printSkill = digitPicker.skill();
            printMixedOps = mixedOps(mixToggles);
            printRemainder = btnRemainder.isSelected();
            printPaper = spPaper.getSelectedItemPosition();
            printSize = spSize.getSelectedItemPosition();
            printCount = PRINT_COUNT_OPTIONS[spCount.getSelectedItemPosition()];
            printVertical = btnVertical.isSelected();
            printLandscape = btnLandscape.isSelected();
            printWithAnswers = btnAnswers.isSelected();
        };

        dialog.findViewById(R.id.btn_print_close).setOnClickListener(v -> dialog.dismiss());

        // Xem trước: giữ dialog tùy chọn phía sau để đóng xem trước còn chỉnh tiếp được
        dialog.findViewById(R.id.btn_print_preview).setOnClickListener(v -> {
            if (!hasMixedOp(context, operatorValues[spOperator.getSelectedItemPosition()], mixToggles)) return;
            saveSelection.run();
            WorksheetPreview.show(context, this::newWorksheet, worksheet -> {
                dialog.dismiss();
                saveWorksheet(worksheet);
            });
        });

        dialog.findViewById(R.id.btn_print_ok).setOnClickListener(v -> {
            if (!hasMixedOp(context, operatorValues[spOperator.getSelectedItemPosition()], mixToggles)) return;
            saveSelection.run();
            dialog.dismiss();
            saveWorksheet(newWorksheet());
        });

        dialog.show();
    }

    // Các phép đang bật trong khối Tổng hợp, mỗi phép một bit (QuestionMaker.bit)
    private static int mixedOps(View[] toggles) {
        int ops = 0;
        for (int i = 0; i < toggles.length; i++) {
            if (toggles[i].isSelected()) ops |= QuestionMaker.bit(QuestionMaker.MIXABLE_OPS[i]);
        }
        return ops;
    }

    // Tổng hợp mà tắt hết các phép thì báo và không in
    private static boolean hasMixedOp(Context context, int operator, View[] toggles) {
        if (operator != QuestionMaker.OP_ALL || mixedOps(toggles) != 0) return true;
        Toast.makeText(context, R.string.mixed_ops_need_one, Toast.LENGTH_SHORT).show();
        return false;
    }

    private static ArrayAdapter<String> adapter(Context context, String[] labels) {
        return Dialogs.dividedAdapter(context, labels);
    }

    private WorksheetPdf newWorksheet() {
        return new WorksheetPdf(host.requireContext(), printOperator, printLevel, printDigit1, printDigit2,
                printSkill, printMixedOps, printChainLength,
                printRemainder && (printOperator == QuestionMaker.OP_DIV || printOperator == QuestionMaker.OP_ALL),
                printVertical, printLandscape, printPaper, printSize, printCount, printWithAnswers);
    }

    // Chọn nơi lưu rồi ghi đúng phiếu này (phiếu đã xem trước giữ nguyên bộ câu hỏi)
    private void saveWorksheet(WorksheetPdf worksheet) {
        pendingWorksheet = worksheet;
        String time = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        createPdfLauncher.launch(host.getString(R.string.print_file_name, time));
    }

    // Ghi phiếu bài tập vào file người dùng vừa chọn rồi mở bằng ứng dụng xem PDF để in
    private void writeWorksheet(Uri uri) {
        WorksheetPdf worksheet = pendingWorksheet;
        pendingWorksheet = null;
        if (uri == null || worksheet == null) return; // người dùng huỷ chọn nơi lưu
        Context context = host.requireContext();
        try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("Không mở được file");
            worksheet.writeTo(out);
        } catch (IOException e) {
            Toast.makeText(context, R.string.print_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(context, R.string.print_saved, Toast.LENGTH_SHORT).show();
        Intent view = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivity(view);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.print_no_viewer, Toast.LENGTH_SHORT).show();
        }
    }
}

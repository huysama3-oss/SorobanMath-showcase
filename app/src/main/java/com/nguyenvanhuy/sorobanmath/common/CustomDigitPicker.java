package com.nguyenvanhuy.sorobanmath.common;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;

import java.util.ArrayList;
import java.util.List;

// Các ô chọn của cấp độ Tùy chỉnh, dùng ở màn chọn cấp độ và hộp In phiếu.
// Nhãn theo ý nghĩa của từng phép toán. Phép chia chọn số chữ số của số bị chia (2–7) và số chia,
// ô số chia chỉ cho chọn ít chữ số hơn số bị chia; phép trừ: số trừ không dài hơn số bị trừ.
// Tính chuỗi: ô thứ nhất là số chữ số của mọi số trong dãy, ô thứ hai là số lượng số
// (QuestionMaker.MIN_CHAIN_LENGTH–MAX_CHAIN_LENGTH, giá trị ban đầu đặt bằng setChainLength).
// Ô Kỹ năng (attachSkill, không bắt buộc): "Tất cả kỹ năng" và các kỹ năng dùng được với số chữ số
// đang chọn (QuestionMaker.validSkills); đổi số chữ số thì danh sách tự cập nhật. Tổng hợp ẩn ô này.
public class CustomDigitPicker {

    private static final int MAX_DIGITS = 6;

    private final Context context;
    private final Spinner spinner1;
    private final Spinner spinner2;
    private final TextView label1;
    private final TextView label2;
    private int operator = -1;
    // Lựa chọn ban đầu, dùng khi danh sách chưa được nạp
    private final int initialDigit1;
    // Số chữ số của số thứ hai và số lượng số của Tính chuỗi dùng chung ô thứ hai,
    // nên giữ riêng cả hai để đổi qua lại giữa các phép không bị mất lựa chọn
    private int digit2;
    private int chainLength = QuestionMaker.CHAIN_LENGTH;
    // Ô thứ hai đang là danh sách số lượng số (Tính chuỗi) hay danh sách số chữ số
    private boolean spinner2IsChain;

    private Spinner skillSpinner;
    private View skillRow;
    private int wantedSkill = QuestionMaker.SKILL_ALL;
    // Giá trị của từng dòng trong ô Kỹ năng (dòng đầu là SKILL_ALL)
    private final List<Integer> skillValues = new ArrayList<>();
    private Runnable changeListener;

    public CustomDigitPicker(Context context, Spinner spinner1, Spinner spinner2, TextView label1, TextView label2,
                      int digit1, int digit2) {
        this.context = context;
        this.spinner1 = spinner1;
        this.spinner2 = spinner2;
        this.label1 = label1;
        this.label2 = label2;
        this.initialDigit1 = digit1;
        this.digit2 = digit2;

        // Phép chia, phép trừ: đổi số thứ nhất thì giới hạn lại danh sách số thứ hai.
        // Đổi số chữ số thì lọc lại danh sách kỹ năng
        spinner1.setOnItemSelectedListener(new SimpleListener(() -> {
            if (operator == QuestionMaker.OP_DIV || operator == QuestionMaker.OP_SUB) fillSpinner2(digit1());
            refreshSkills();
            notifyChange();
        }));
        spinner2.setOnItemSelectedListener(new SimpleListener(() -> {
            int pos = spinner2.getSelectedItemPosition();
            if (pos < 0) return;
            if (spinner2IsChain) this.chainLength = pos + QuestionMaker.MIN_CHAIN_LENGTH;
            else this.digit2 = pos + 1;
            refreshSkills();
            notifyChange();
        }));
    }

    // Gọi mỗi khi đổi lựa chọn số chữ số (ví dụ để báo bàn tính không đủ cột). Gọi trước setOperator
    public void setOnChangeListener(Runnable listener) {
        this.changeListener = listener;
    }

    private void notifyChange() {
        if (changeListener != null && operator != -1) changeListener.run();
    }

    // Số lượng số của Tính chuỗi đã lưu. Gọi trước setOperator
    public void setChainLength(int chainLength) {
        this.chainLength = QuestionMaker.chainLength(chainLength);
    }

    // Gắn ô Kỹ năng (row: cả hàng gồm nhãn và ô chọn, để ẩn với Tổng hợp). Gọi trước setOperator
    public void attachSkill(Spinner spinner, View row, int skill) {
        this.skillSpinner = spinner;
        this.skillRow = row;
        this.wantedSkill = skill;
        spinner.setOnItemSelectedListener(new SimpleListener(() -> wantedSkill = skill()));
    }

    // Nạp lại nhãn và danh sách theo phép toán, giữ lựa chọn hiện tại (đưa về cặp hợp lệ nếu cần)
    public void setOperator(int operator) {
        if (operator == this.operator) return;
        int digit1 = this.operator == -1 ? initialDigit1 : digit1();
        this.operator = operator;

        if (operator == QuestionMaker.OP_DIV) {
            label1.setText(R.string.dividend);
            label2.setText(R.string.divisor);
        } else if (operator == QuestionMaker.OP_CHAIN) {
            label1.setText(R.string.digit_count);
            label2.setText(R.string.chain_length);
        } else {
            label1.setText(R.string.first_number);
            label2.setText(R.string.second_number);
        }

        int first = firstDigit1();
        int last = operator == QuestionMaker.OP_DIV ? QuestionMaker.MAX_DIVIDEND_DIGITS : MAX_DIGITS;
        digit1 = Math.max(first, Math.min(last, digit1));
        spinner1.setAdapter(adapter(first, last));
        spinner1.setSelection(digit1 - first);
        fillSpinner2(digit1);
        refreshSkills();
        notifyChange();
    }

    public int digit1() {
        return spinner1.getSelectedItemPosition() + firstDigit1();
    }

    // Tính chuỗi: mọi số trong dãy cùng số chữ số
    public int digit2() {
        if (operator == QuestionMaker.OP_CHAIN) return digit1();
        return spinner2.getSelectedItemPosition() + 1;
    }

    // Số chữ số của số thứ hai đã chọn (kể cả khi đang ở Tính chuỗi), để lưu lại cho các phép khác
    public int savedDigit2() {
        return operator == QuestionMaker.OP_CHAIN ? digit2 : digit2();
    }

    // Số lượng số của một câu Tính chuỗi
    public int chainLength() {
        return chainLength;
    }

    // Kỹ năng đang chọn (QuestionMaker.SKILL_ALL nếu chưa gắn ô Kỹ năng hoặc là Tổng hợp)
    public int skill() {
        if (skillSpinner == null || skillValues.isEmpty()) return QuestionMaker.SKILL_ALL;
        int pos = skillSpinner.getSelectedItemPosition();
        return pos >= 0 && pos < skillValues.size() ? skillValues.get(pos) : QuestionMaker.SKILL_ALL;
    }

    private int firstDigit1() {
        return operator == QuestionMaker.OP_DIV ? QuestionMaker.MIN_DIVIDEND_DIGITS : 1;
    }

    private void fillSpinner2(int digit1) {
        if (operator == QuestionMaker.OP_CHAIN) {
            if (!spinner2IsChain || spinner2.getAdapter() == null) {
                spinner2.setAdapter(chainAdapter());
                spinner2IsChain = true;
            }
            spinner2.setSelection(chainLength - QuestionMaker.MIN_CHAIN_LENGTH);
            return;
        }
        int last;
        if (operator == QuestionMaker.OP_DIV) last = QuestionMaker.divisorDigits(digit1, MAX_DIGITS);
        else if (operator == QuestionMaker.OP_SUB) last = digit1;
        else last = MAX_DIGITS;
        if (spinner2IsChain || spinner2.getAdapter() == null || spinner2.getAdapter().getCount() != last) {
            spinner2.setAdapter(adapter(1, last));
            spinner2IsChain = false;
        }
        spinner2.setSelection(Math.max(1, Math.min(last, digit2)) - 1);
    }

    // Danh sách kỹ năng dùng được với số chữ số đang chọn; giữ kỹ năng người dùng muốn nếu còn dùng được
    private void refreshSkills() {
        if (skillSpinner == null || operator == -1) return;
        boolean show = QuestionMaker.skillCount(operator) > 0;
        skillRow.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;

        skillValues.clear();
        skillValues.add(QuestionMaker.SKILL_ALL);
        skillValues.addAll(QuestionMaker.validSkills(operator, digit1(), digit2()));
        String[] labels = new String[skillValues.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = QuestionTexts.skillName(context.getResources(), operator, skillValues.get(i));
        skillSpinner.setAdapter(Dialogs.dividedAdapter(context, labels));
        skillSpinner.setSelection(Math.max(0, skillValues.indexOf(wantedSkill)));
    }

    private ArrayAdapter<String> adapter(int first, int last) {
        String[] labels = new String[last - first + 1];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = context.getResources().getQuantityString(R.plurals.digits, first + i, first + i);
        }
        return Dialogs.dividedAdapter(context, labels);
    }

    // "3 số", "4 số"… "10 số"
    private ArrayAdapter<String> chainAdapter() {
        int first = QuestionMaker.MIN_CHAIN_LENGTH;
        String[] labels = new String[QuestionMaker.MAX_CHAIN_LENGTH - first + 1];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = context.getResources().getQuantityString(R.plurals.chain_numbers, first + i, first + i);
        }
        return Dialogs.dividedAdapter(context, labels);
    }

    // Chỉ cần biết "đã chọn dòng khác"
    private static final class SimpleListener implements AdapterView.OnItemSelectedListener {
        private final Runnable onSelected;

        SimpleListener(Runnable onSelected) {
            this.onSelected = onSelected;
        }

        @Override
        public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
            onSelected.run();
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }
}

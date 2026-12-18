package com.nguyenvanhuy.sorobanmath.practice;

import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.QuestionTexts;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;

// Danh sách phép tính co/mở ở trang cấp độ (fragment_level2, dùng trong LevelFragment2).
// Ba trạng thái:
//   - Danh sách: hiện đủ 6 phép, bảng kỷ lục ẩn.
//   - Đang mở một phép: chỉ còn dòng phép đó (nằm trên cùng), bên dưới là bảng 5 kỷ lục.
//   - Tổng hợp: danh sách giữ nguyên (trừ Tính chuỗi bị ẩn vì không trộn được), bấm Cộng/Trừ/Nhân/Chia
//     để bật/tắt từng phép được trộn (PracticeSettings.MIXED_OPS); không hiện kỷ lục.
// Bấm một phép ở trạng thái danh sách → mở phép đó; bấm lại phép đang mở → về danh sách.
// Bấm Tổng hợp → vào chế độ Tổng hợp; bấm lại Tổng hợp → về danh sách (vẫn chơi Tổng hợp).
// Phép đang chọn (ModeFragment.SELECTED_OPERATOR) luôn được tô sáng, kể cả khi về danh sách.
public class OperatorPicker {

    // Thứ tự các dòng trong danh sách, cùng ký hiệu và tên.
    // Ba mảng song song: phần tử thứ i của cả 3 mảng là cùng một dòng, nên đổi thứ tự phải đổi cả 3.
    private static final int[] OPERATORS = {
            QuestionMaker.OP_ADD, QuestionMaker.OP_SUB, QuestionMaker.OP_CHAIN,
            QuestionMaker.OP_MUL, QuestionMaker.OP_DIV, QuestionMaker.OP_ALL};
    private static final String[] SYMBOLS = {"+", "−","±" , "×", "÷","Σ" };
    private static final int[] NAMES = {
            R.string.op_add, R.string.op_sub, R.string.op_mitori,
            R.string.op_mul, R.string.op_div, R.string.op_all};

    private static final String ARROW_LIST = "›";   // đang là danh sách: bấm để mở
    private static final String ARROW_OPEN = "▴";   // đang mở: bấm để thu lại

    private final ScrollView scrollView;
    private final LinearLayout container;  // LinearLayout bên trong ScrollView, chứa các dòng + bảng kỷ lục
    private final View bestScores;         // bảng kỷ lục, nằm cuối container
    private final Runnable onOperatorOpened; // gọi khi mở một phép, để trang tải lại 5 kỷ lục

    private final View[] rows = new View[OPERATORS.length];
    private int openedIndex = -1;          // -1: không mở phép nào; còn lại: vị trí phép đang mở
    private boolean mixMode = false;       // true: đang ở chế độ Tổng hợp (chọn nhiều phép)

    public OperatorPicker(ScrollView scrollView, LinearLayout container, View bestScores,
                          Runnable onOperatorOpened) {
        this.scrollView = scrollView;
        this.container = container;
        this.bestScores = bestScores;
        this.onOperatorOpened = onOperatorOpened;
    }

    // Tạo 6 dòng từ item_operator_row và chèn vào container, trước bảng kỷ lục
    public void build(LayoutInflater inflater) {
        for (int i = 0; i < OPERATORS.length; i++) {
            // Truyền container làm "cha" để dòng giữ được layout_margin trong XML; false = chưa gắn vào ngay
            View row = inflater.inflate(R.layout.item_operator_row, container, false);
            ((TextView) row.findViewById(R.id.tv_op_symbol)).setText(SYMBOLS[i]);
            ((TextView) row.findViewById(R.id.tv_op_name)).setText(NAMES[i]);

            final int index = i; // lambda chỉ dùng được biến final
            row.setOnClickListener(v -> onRowClick(index));

            // Chèn vào trước bảng kỷ lục (bảng kỷ lục có sẵn trong XML và luôn ở cuối)
            container.addView(row, container.indexOfChild(bestScores));
            rows[i] = row;
        }
        showList();
    }

    // Đang mở một phép (bảng kỷ lục đang hiện) hay không
    public boolean isOpened() {
        return openedIndex >= 0;
    }

    // Đang ở chế độ Tổng hợp (chọn nhiều phép) hay không
    public boolean isMixMode() {
        return mixMode;
    }

    // Mở sẵn phép đang chọn (ModeFragment.SELECTED_OPERATOR), như khi người dùng bấm vào dòng đó:
    // Tổng hợp → chế độ chọn nhiều phép; phép khác → chỉ còn phép đó + bảng kỷ lục
    public void openSelected() {
        for (int i = 0; i < OPERATORS.length; i++) {
            if (OPERATORS[i] != ModeFragment.SELECTED_OPERATOR) continue;
            if (OPERATORS[i] == QuestionMaker.OP_ALL) enterMix();
            else open(i);
            return;
        }
    }

    private void onRowClick(int index) {
        int op = OPERATORS[index];
        if (op == QuestionMaker.OP_ALL) {
            if (mixMode) showList();   // bấm lại Tổng hợp → thoát chế độ Tổng hợp
            else enterMix();           // bấm Tổng hợp → vào chế độ chọn nhiều phép
        } else if (mixMode) {
            toggleMixed(op);           // đang Tổng hợp: bấm phép khác = bật/tắt phép đó
        } else if (openedIndex == index) {
            showList();                // bấm lại phép đang mở → về danh sách
        } else {
            open(index);               // bấm một phép trong danh sách → mở phép đó
        }
    }

    // Mở một phép: chọn phép đó, ẩn các dòng khác, hiện bảng kỷ lục, cuộn lên đầu
    private void open(int index) {
        ModeFragment.SELECTED_OPERATOR = OPERATORS[index];
        openedIndex = index;

        // Báo cho Android: "sắp đổi giao diện, hãy tự làm hiệu ứng chuyển cảnh" (trượt + mờ dần).
        // Phải gọi TRƯỚC khi đổi visibility.
        TransitionManager.beginDelayedTransition(container);
        for (int i = 0; i < rows.length; i++) {
            // GONE: ẩn và không chiếm chỗ → dòng đang mở tự dồn lên trên cùng
            rows[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        bestScores.setVisibility(View.VISIBLE);
        refreshHighlight();
        onOperatorOpened.run();   // trang tải 5 kỷ lục của phép vừa mở
        scrollView.smoothScrollTo(0, 0);
    }

    // Về danh sách: hiện đủ các dòng, ẩn bảng kỷ lục. Phép đang chọn vẫn tô sáng
    private void showList() {
        openedIndex = -1;
        mixMode = false;
        TransitionManager.beginDelayedTransition(container);
        for (View row : rows) row.setVisibility(View.VISIBLE);
        bestScores.setVisibility(View.GONE);
        refreshHighlight();
    }

    // Vào chế độ Tổng hợp: chọn Tổng hợp, giữ nguyên danh sách, chỉ ẩn Tính chuỗi (bộ sinh đề không trộn được)
    private void enterMix() {
        ModeFragment.SELECTED_OPERATOR = QuestionMaker.OP_ALL;
        mixMode = true;
        openedIndex = -1;
        TransitionManager.beginDelayedTransition(container);
        for (int i = 0; i < rows.length; i++) {
            rows[i].setVisibility(OPERATORS[i] == QuestionMaker.OP_CHAIN ? View.GONE : View.VISIBLE);
        }
        bestScores.setVisibility(View.GONE);
        refreshHighlight();
    }

    // Bật/tắt một phép trong Tổng hợp. MIXED_OPS là "bitmask": mỗi phép một bit (QuestionMaker.bit(op) = 1 << op).
    // Phép XOR (^) đảo đúng bit của phép đó: đang bật thành tắt, đang tắt thành bật. Phải còn ít nhất một phép.
    private void toggleMixed(int op) {
        int ops = PracticeSettings.MIXED_OPS ^ QuestionMaker.bit(op);
        if (ops == 0) {
            Toast.makeText(container.getContext(), R.string.mixed_ops_need_one, Toast.LENGTH_SHORT).show();
            return;
        }
        PracticeSettings.MIXED_OPS = ops;
        refreshHighlight();
    }

    // Tô sáng (nền bg_operator_row có trạng thái selected), đổi mũi tên, cập nhật tên dòng Tổng hợp
    private void refreshHighlight() {
        for (int i = 0; i < rows.length; i++) {
            int op = OPERATORS[i];
            boolean lit;
            if (mixMode) {
                // Tổng hợp: sáng dòng Tổng hợp và các phép đang bật (phép & bit của nó khác 0)
                lit = op == QuestionMaker.OP_ALL || (PracticeSettings.MIXED_OPS & QuestionMaker.bit(op)) != 0;
            } else {
                lit = op == ModeFragment.SELECTED_OPERATOR;
            }
            rows[i].setSelected(lit);

            boolean arrowOpen = i == openedIndex || (mixMode && op == QuestionMaker.OP_ALL);
            ((TextView) rows[i].findViewById(R.id.tv_op_arrow)).setText(arrowOpen ? ARROW_OPEN : ARROW_LIST);

            // Tên dòng Tổng hợp: đang ở chế độ Tổng hợp thì kèm dấu các phép đang bật, ví dụ "Tổng hợp (+) (−)"
            // (kể cả khi bật đủ 4 phép); còn lại chỉ ghi "Tổng hợp"
            if (op == QuestionMaker.OP_ALL) {
                TextView name = rows[i].findViewById(R.id.tv_op_name);
                if (mixMode) {
                    name.setText(mixedName());
                } else {
                    name.setText(R.string.op_all);
                }
            }
        }
    }
    private String mixedName() {
        StringBuilder signs = new StringBuilder();
        for (int i = 0; i < OPERATORS.length; i++) {
            int op = OPERATORS[i];
            if (op == QuestionMaker.OP_ALL || op == QuestionMaker.OP_CHAIN) continue; // không phải phép trộn
            if ((PracticeSettings.MIXED_OPS & QuestionMaker.bit(op)) == 0) continue;      // phép đang tắt
            if (signs.length() > 0) signs.append(") (");
            signs.append(SYMBOLS[i]);   // lấy dấu từ chính mảng SYMBOLS của danh sách
        }
        return container.getResources().getString(R.string.op_all) + " (" + signs + ")";
    }
}

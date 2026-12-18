package com.nguyenvanhuy.sorobanmath.practice;

import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;

import java.util.ArrayList;

// Trang kết quả riêng cho tính chuỗi: lưới 3 cột, mỗi ô là một câu (số thứ tự, dãy số xếp dọc, đáp án)
public class MitoriSummaryFragment extends Fragment {

    private static final int COLUMNS = 3;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mitori_summary, container, false);

        TextView tvTime = view.findViewById(R.id.tv_summary_time);
        TextView tvScore = view.findViewById(R.id.tv_summary_score);
        LinearLayout grid = view.findViewById(R.id.ll_mitori_grid);

        Bundle args = getArguments();
        if (args != null) {
            int correctCount = args.getInt("CORRECT", 0);
            double totalTimeSec = args.getDouble("TOTAL_TIME_SEC", 0.0);
            ArrayList<HistoryItem> historyList = (ArrayList<HistoryItem>) args.getSerializable("HISTORY");
            if (historyList == null) historyList = new ArrayList<>();

            int totalSec = (int) Math.round(totalTimeSec);
            tvTime.setText(AppFormat.timer(totalSec));
            tvScore.setText(correctCount + "/" + historyList.size());

            // Đầu lưới: tên phép và độ khó (số sao)
            grid.addView(ProgressCard.build(requireContext()));
            buildGrid(inflater, grid, historyList);
        }

        // Nút (X) và nút Back của máy: đóng về trang cấp độ
        view.findViewById(R.id.btn_summary_close).setOnClickListener(v ->
                PracticeSettings.backFromSummary(requireActivity()));

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        PracticeSettings.backFromSummary(requireActivity());
                    }
                });

        return view;
    }

    private void buildGrid(LayoutInflater inflater, LinearLayout grid, ArrayList<HistoryItem> historyList) {
        // Các ô là thẻ riêng, cách nhau một khoảng nhỏ (gap); chừa lề 3dp để bóng của thẻ không bị cắt
        int gap = dp(8);
        int edge = dp(3);
        float numberSize = numberTextSize(historyList);

        LinearLayout row = null;
        for (int i = 0; i < historyList.size(); i++) {
            int col = i % COLUMNS;
            if (col == 0) {
                row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = i > 0 ? gap : edge;
                rowParams.leftMargin = edge;
                rowParams.rightMargin = edge;
                grid.addView(row, rowParams);
            }

            View cell = inflater.inflate(R.layout.item_mitori_result, row, false);
            bindCell(cell, i + 1, historyList.get(i), numberSize);
            if (col > 0) ((LinearLayout.LayoutParams) cell.getLayoutParams()).setMarginStart(gap);
            row.addView(cell);
        }

        // Hàng cuối chưa đủ 3 ô: thêm khoảng trống để các ô giữ nguyên độ rộng cột
        int remainder = historyList.size() % COLUMNS;
        if (row != null && remainder != 0) {
            for (int c = remainder; c < COLUMNS; c++) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, 0, 1f);
                params.setMarginStart(gap);
                row.addView(new Space(requireContext()), params);
            }
        }
    }

    private void bindCell(View cell, int index, HistoryItem item, float numberSize) {
        TextView tvIndex = cell.findViewById(R.id.tv_cell_index);
        TextView tvNumbers = cell.findViewById(R.id.tv_cell_numbers);
        TextView tvAnswer = cell.findViewById(R.id.tv_cell_answer);
        TextView tvCorrect = cell.findViewById(R.id.tv_cell_correct);

        tvIndex.setText(String.valueOf(index));
        tvNumbers.setText(item.verticalQuestion != null ? item.verticalQuestion : item.questionStr);
        tvNumbers.setTextSize(TypedValue.COMPLEX_UNIT_SP, numberSize);

        tvAnswer.setText(item.userAnswer);
        if (item.isCorrect) {
            tvAnswer.setTextColor(Color.parseColor("#3A2410"));
            tvCorrect.setVisibility(View.GONE);
        } else if (item.timedOut) {
            // Hết giờ: chỉ hiện đáp án đúng (màu xanh), đầu ô đỏ nhạt như câu sai
            tvIndex.setBackgroundResource(R.drawable.bg_mitori_head_wrong);
            tvIndex.setTextColor(Color.parseColor("#C0392B"));
            tvAnswer.setText(String.valueOf(item.correctAnswer));
            tvAnswer.setTextColor(Color.parseColor("#4E7D32"));
            tvCorrect.setVisibility(View.GONE);
        } else {
            // Đầu ô đỏ nhạt để nhìn qua là biết câu sai
            tvIndex.setBackgroundResource(R.drawable.bg_mitori_head_wrong);
            tvIndex.setTextColor(Color.parseColor("#C0392B"));
            // Sai: đáp án người chơi màu đỏ gạch ngang, kèm đáp án đúng màu xanh
            tvAnswer.setTextColor(Color.parseColor("#C0392B"));
            tvAnswer.setPaintFlags(tvAnswer.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvCorrect.setVisibility(View.VISIBLE);
            tvCorrect.setText(getString(R.string.mitori_correct_answer, item.correctAnswer));
        }
    }

    // Cỡ chữ dãy số theo dòng dài nhất để số nhiều chữ số (cấp tùy chỉnh) vẫn vừa cột
    private float numberTextSize(ArrayList<HistoryItem> historyList) {
        int longest = 0;
        for (HistoryItem item : historyList) {
            if (item.verticalQuestion == null) continue;
            for (String line : item.verticalQuestion.split("\n")) {
                longest = Math.max(longest, line.length());
            }
        }
        if (longest <= 4) return 22;
        if (longest <= 6) return 17;
        return 14;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

package com.nguyenvanhuy.sorobanmath.practice;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;

import java.util.ArrayList;

public class SummaryFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_summary, container, false);

        TextView tvTime = view.findViewById(R.id.tv_summary_time);
        TextView tvScore = view.findViewById(R.id.tv_summary_score);
        ImageButton btnClose = view.findViewById(R.id.btn_summary_close);
        LinearLayout historyContainer = view.findViewById(R.id.ll_history_container);

        Bundle args = getArguments();
        if (args != null) {
            int correctCount = args.getInt("CORRECT", 0);
            double totalTimeSec = args.getDouble("TOTAL_TIME_SEC", 0.0);
            ArrayList<HistoryItem> historyList = (ArrayList<HistoryItem>) args.getSerializable("HISTORY");

            int totalQuestions = (historyList != null) ? historyList.size() : 0;

            // Hiển thị thời gian (Làm tròn 1 chữ số thập phân)
            tvTime.setText(AppFormat.decimal(totalTimeSec));
            
            // Hiển thị điểm số (Đúng / Tổng số)
            tvScore.setText(correctCount + "/" + totalQuestions);

            // Đầu danh sách: tên phép và độ khó (số sao)
            if (historyList != null) historyContainer.addView(ProgressCard.build(requireContext()));

            if (historyList != null) {
                for (int i = 0; i < historyList.size(); i++) {
                    HistoryItem item = historyList.get(i);
                    
                    // Nạp layout từng dòng
                    View itemView = inflater.inflate(R.layout.item_summary_history, historyContainer, false);
                    
                    TextView tvIndex = itemView.findViewById(R.id.tv_index);
                    TextView tvQuestion = itemView.findViewById(R.id.tv_question);
                    TextView tvUserAnswer = itemView.findViewById(R.id.tv_user_answer);
                    TextView tvCorrectAnswer = itemView.findViewById(R.id.tv_correct_answer);
                    TextView tvIcon = itemView.findViewById(R.id.tv_icon);
                    TextView tvTimeItem = itemView.findViewById(R.id.tv_time);

                    tvIndex.setText((i + 1) + ")");
                    tvQuestion.setText(item.questionStr);
                    tvUserAnswer.setText(item.userAnswer);
                    tvTimeItem.setText(AppFormat.decimal(item.timeTaken));

                    if (item.isCorrect) {
                        tvUserAnswer.setTextColor(Color.parseColor("#4E7D32")); // Xanh lá
                        tvIcon.setText(AppFormat.correctMark());
                        tvIcon.setTextColor(Color.parseColor("#4E7D32"));
                        tvCorrectAnswer.setVisibility(View.GONE);
                    } else if (item.timedOut) {
                        // Hết giờ: chỉ hiện đáp án đúng (màu xanh) ở chỗ đáp án, không ghi "Hết giờ"
                        tvUserAnswer.setText(String.valueOf(item.correctAnswer));
                        tvUserAnswer.setTextColor(Color.parseColor("#4E7D32"));
                        tvIcon.setText(AppFormat.wrongMark());
                        tvIcon.setTextColor(Color.parseColor("#C0392B"));
                        tvCorrectAnswer.setVisibility(View.GONE);
                    } else {
                        tvUserAnswer.setTextColor(Color.parseColor("#C0392B")); // Đỏ
                        tvIcon.setText(AppFormat.wrongMark());
                        tvIcon.setTextColor(Color.parseColor("#C0392B"));
                        
                        // Hiển thị đáp án đúng màu xanh
                        tvCorrectAnswer.setVisibility(View.VISIBLE);
                        tvCorrectAnswer.setText(getString(R.string.summary_correct_answer, item.correctAnswer));
                    }

                    historyContainer.addView(itemView);
                }
            }
        }

        // Nút (X) và nút Back của máy: đóng về trang cấp độ
        btnClose.setOnClickListener(v -> PracticeSettings.backFromSummary(requireActivity()));

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        PracticeSettings.backFromSummary(requireActivity());
                    }
                });

        return view;
    }
}
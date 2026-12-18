package com.nguyenvanhuy.sorobanmath.chart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;
import com.nguyenvanhuy.sorobanmath.scores.LocalScores;
import com.nguyenvanhuy.sorobanmath.practice.PracticeSettings;
import com.nguyenvanhuy.sorobanmath.practice.PlayFragment;

import java.util.List;

// Biểu đồ tiến bộ của người chơi với cài đặt đang chọn ở trang cấp độ: 20 ván gần nhất theo thời gian chơi.
//   Tốc độ:                     số giây làm xong 10 câu đúng (càng thấp càng tốt)
//   Thời gian, Chuỗi, Tùy chọn: số câu đúng (càng cao càng tốt)
public class ChartFragment extends Fragment {

    // Số ván gần nhất hiện trên biểu đồ (vẫn đủ chỗ để chạm chọn từng ván, không cần cuộn)
    private static final int RECENT_GAMES = 20;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chart, container, false);

        ((TextView) view.findViewById(R.id.tv_chart_operator))
                .setText(PracticeSettings.operatorText(requireContext()));
        int level = PracticeSettings.PLAY_LEVEL;
        ((TextView) view.findViewById(R.id.tv_chart_level)).setText(level == 5
                ? PracticeSettings.customLevelText(requireContext())
                : getResources().getStringArray(R.array.level_names)[level - 1]);

        SubPageTopBar.setup(this, view, R.string.chart);

        showChart(view.findViewById(R.id.chart_progress));
        return view;
    }

    private void showChart(ProgressChartView chart) {
        boolean speed = PlayFragment.isSpeedMode();
        String boardKey = PlayFragment.currentBoardKey();
        int minScore = PlayFragment.minCountedScore();

        // Kỷ lục riêng tính trên mọi ván (khớp ô kỷ lục ở trang cấp độ), biểu đồ chỉ vẽ RECENT_GAMES ván gần nhất
        List<LocalScores.Game> top = LocalScores.best(requireContext(), boardKey, speed, minScore, 1);
        float best = top.isEmpty() ? 0 : valueOf(top.get(0), speed);
        List<LocalScores.Game> recent = LocalScores.recent(requireContext(), boardKey, minScore, RECENT_GAMES);
        float[] values = new float[recent.size()];
        for (int i = 0; i < values.length; i++) values[i] = valueOf(recent.get(i), speed);
        chart.setData(values, best, speed, getString(speed ? R.string.time : R.string.correct_answers), speed);
    }

    private static float valueOf(LocalScores.Game game, boolean speed) {
        return speed ? game.timeMs / 1000f : game.score;
    }
}

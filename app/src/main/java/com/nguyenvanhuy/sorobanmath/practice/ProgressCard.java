package com.nguyenvanhuy.sorobanmath.practice;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;

// Dòng đầu danh sách ở trang kết quả (SummaryFragment, MitoriSummaryFragment): ván vừa chơi là phép gì, độ khó nào.
//   Level 1–4: tên phép + số sao như hàng Độ khó ở trang cấp độ, ví dụ "Cộng ★★", "Tổng hợp (+) (−) ★★★"
//   Tùy chỉnh: tên phép + "Tùy chỉnh 4×2" (kèm kỹ năng nếu đã chọn)
final class ProgressCard {

    private static final int COLOR_TEXT = 0xFF3A2410;
    private static final int COLOR_STAR = 0xFFF5A623; // cùng màu sao ở trang cấp độ

    private ProgressCard() {
    }

    static TextView build(Context context) {
        SpannableStringBuilder sb = new SpannableStringBuilder(PracticeSettings.operatorText(context));
        sb.append("  ");
        int level = PracticeSettings.PLAY_LEVEL;
        if (level >= 1 && level <= 4) {
            int start = sb.length();
            for (int i = 0; i < level; i++) sb.append("★");
            sb.setSpan(new ForegroundColorSpan(COLOR_STAR), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (level == QuestionMaker.LEVEL_CUSTOM) {
            sb.append(PracticeSettings.customLevelText(context));
        }

        TextView card = new TextView(context);
        card.setText(sb);
        card.setTextColor(COLOR_TEXT);
        card.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        card.setTypeface(Typeface.DEFAULT_BOLD);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(context, 14);
        card.setPadding(pad, dp(context, 6), pad, dp(context, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(context, 6);
        card.setLayoutParams(lp);
        return card;
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}

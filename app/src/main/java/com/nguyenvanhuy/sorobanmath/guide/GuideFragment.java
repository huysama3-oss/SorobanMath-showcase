package com.nguyenvanhuy.sorobanmath.guide;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;

import java.util.ArrayList;
import java.util.List;

// Trang Hướng dẫn (nút Hướng dẫn ở trang chủ): 5 thẻ Cơ bản, Cộng, Trừ, Nhân, Chia viết sẵn trong fragment_guide.
// Bài có từ 2 đoạn trở lên (Step.sec, cũng là mục lục ☰ trong bài): bấm thẻ thì xổ danh sách đoạn ngay dưới thẻ
// (chỉ một thẻ mở một lúc), bấm một đoạn thì mở bài ở bước đầu đoạn đó. Bài không chia đoạn: bấm là mở bài.
// Nhân, Chia đang viết lại: tạm khoá (thẻ mờ, ổ khoá thay mũi tên), bấm vào chỉ báo "Sắp ra mắt!"
public class GuideFragment extends Fragment {

    private final List<Card> cards = new ArrayList<>();
    private int expandedCard = 0; // id thẻ đang xổ ra, giữ lại khi quay về từ bài; 0 = không thẻ nào

    private static final class Card {
        final int id;
        final View card, arrow;
        final LinearLayout list;

        Card(int id, View card, View arrow, LinearLayout list) {
            this.id = id;
            this.card = card;
            this.arrow = arrow;
            this.list = list;
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_guide, container, false);
        SubPageTopBar.setup(this, view, R.string.menu_guide);

        cards.clear();
        bind(inflater, view, R.id.card_guide_basic, R.id.arrow_guide_basic, R.id.list_guide_basic, R.string.guide_basic_title);
        bind(inflater, view, R.id.card_guide_add, R.id.arrow_guide_add, R.id.list_guide_add, R.string.op_add);
        bind(inflater, view, R.id.card_guide_sub, R.id.arrow_guide_sub, R.id.list_guide_sub, R.string.op_sub);
        lock(view, R.id.card_guide_mul, R.id.arrow_guide_mul);
        lock(view, R.id.card_guide_div, R.id.arrow_guide_div);
        applyExpanded(false);
        return view;
    }

    private void lock(View view, int cardId, int arrowId) {
        View card = view.findViewById(cardId);
        card.setAlpha(0.55f);
        TextView arrow = view.findViewById(arrowId);
        arrow.setText("🔒");
        arrow.setTextSize(20);
        card.setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.coming_soon, Toast.LENGTH_SHORT).show());
    }

    private void bind(LayoutInflater inflater, View view, int cardId, int arrowId, int listId, int topicTitle) {
        int index = topicIndex(topicTitle);
        View card = view.findViewById(cardId);
        if (index < 0) {
            card.setVisibility(View.GONE);
            return;
        }
        GuideLessons.Topic topic = GuideLessons.TOPICS[index];
        int[] sections = topic.sections();
        if (sections.length < 2) {
            card.setOnClickListener(v -> openLesson(index, 0));
            return;
        }

        LinearLayout list = view.findViewById(listId);
        for (int i = 0; i < sections.length; i++) {
            View row = inflater.inflate(R.layout.item_guide_section, list, false);
            ((TextView) row.findViewById(R.id.tv_guide_section))
                    .setText((i + 1) + ". " + getString(topic.steps[sections[i]].section));
            int start = sections[i];
            row.setOnClickListener(v -> openLesson(index, start));
            list.addView(row);
        }
        cards.add(new Card(cardId, card, view.findViewById(arrowId), list));
        card.setOnClickListener(v -> {
            expandedCard = expandedCard == cardId ? 0 : cardId;
            applyExpanded(true);
        });
    }

    // Thẻ đang chọn xổ danh sách đoạn, mũi tên xoay xuống; các thẻ khác thu lại
    private void applyExpanded(boolean animate) {
        for (Card c : cards) {
            boolean open = c.id == expandedCard;
            c.list.setVisibility(open ? View.VISIBLE : View.GONE);
            float rotation = open ? 90f : 0f;
            if (animate) c.arrow.animate().rotation(rotation).setDuration(150).start();
            else c.arrow.setRotation(rotation);
            if (open && animate) {
                for (int i = 0; i < c.list.getChildCount(); i++) {
                    View row = c.list.getChildAt(i);
                    row.setAlpha(0f);
                    row.setTranslationY(-6 * getResources().getDisplayMetrics().density);
                    row.animate().alpha(1f).translationY(0f).setStartDelay(30L * i).setDuration(160).start();
                }
            }
        }
    }

    private void openLesson(int topic, int startStep) {
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, GuideLessonFragment.newInstance(topic, startStep))
                .addToBackStack(null)
                .commit();
    }

    // Vị trí bài trong GuideLessons.TOPICS theo chuỗi tiêu đề, -1 nếu không có
    private static int topicIndex(int title) {
        for (int i = 0; i < GuideLessons.TOPICS.length; i++) {
            if (GuideLessons.TOPICS[i].title == title) return i;
        }
        return -1;
    }
}

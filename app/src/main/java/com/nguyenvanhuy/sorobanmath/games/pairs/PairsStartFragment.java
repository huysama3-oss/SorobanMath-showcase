package com.nguyenvanhuy.sorobanmath.games.pairs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;
import com.nguyenvanhuy.sorobanmath.games.soi.SoiStartFragment;

// Mini game Cặp Bạn Thân, màn chọn (mở từ thẻ ở trang Game): bật Anh Bạn Nhỏ, Anh Bạn Lớn hoặc cả hai (chưa bật
// loại nào thì chưa bắt đầu được), xem kỷ lục của lựa chọn đó, bấm Bắt đầu thì mở PairsPlayFragment
public class PairsStartFragment extends Fragment {

    private boolean small = true; // giữ khi đi vào ván rồi quay lại; không lưu cho lần mở sau
    private boolean big;
    private View root;

    public static void open(Fragment host) {
        host.requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new PairsStartFragment())
                .addToBackStack(null)
                .commit();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_pairs_start, container, false);
        SubPageTopBar.setup(this, root, R.string.pairs_title);
        root.findViewById(R.id.card_pairs_small).setOnClickListener(v -> {
            small = !small;
            render();
        });
        root.findViewById(R.id.card_pairs_big).setOnClickListener(v -> {
            big = !big;
            render();
        });
        root.findViewById(R.id.btn_pairs_start).setOnClickListener(v -> PairsPlayFragment.open(this, small, big));
        render();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        render(); // quay lại từ ván vừa chơi: kỷ lục có thể đã đổi
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        root = null;
    }

    private void render() {
        if (root == null) return;
        renderCard(R.id.card_pairs_small, R.id.check_pairs_small, small);
        renderCard(R.id.card_pairs_big, R.id.check_pairs_big, big);
        boolean ready = small || big;
        View start = root.findViewById(R.id.btn_pairs_start);
        start.setEnabled(ready);
        start.setAlpha(ready ? 1f : 0.45f);
        ((TextView) root.findViewById(R.id.txt_pairs_range)).setText(ready
                ? getString(R.string.pairs_range, PairsMaker.QUESTIONS)
                : getString(R.string.pairs_pick_one));

        root.findViewById(R.id.layout_pairs_record).setVisibility(ready ? View.VISIBLE : View.INVISIBLE);
        if (!ready) return;
        ((TextView) root.findViewById(R.id.txt_pairs_record_label)).setText(getString(R.string.pairs_record_label,
                getString(small && big ? R.string.pairs_both : small ? R.string.pairs_small : R.string.pairs_big)));
        long[] best = PairsStore.best(requireContext(), small, big);
        ((TextView) root.findViewById(R.id.txt_pairs_record)).setText(best == null
                ? getString(R.string.soi_record_none)
                : getString(R.string.soi_record_value, (int) best[0], PairsMaker.QUESTIONS,
                        SoiStartFragment.formatTime(best[1])));
    }

    private void renderCard(int cardId, int checkId, boolean on) {
        View card = root.findViewById(cardId);
        card.setBackgroundResource(on ? R.drawable.bg_soi_option_selected : R.drawable.bg_soi_option);
        card.setSelected(on);
        ((ImageView) root.findViewById(checkId)).setImageResource(
                on ? R.drawable.ic_soi_check : R.drawable.ic_soi_uncheck);
    }
}

package com.nguyenvanhuy.sorobanmath.games;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.fragment.app.Fragment;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;
import com.nguyenvanhuy.sorobanmath.common.SubPageTopBar;
import com.nguyenvanhuy.sorobanmath.games.flash.FlashStartFragment;
import com.nguyenvanhuy.sorobanmath.games.pairs.PairsStartFragment;
import com.nguyenvanhuy.sorobanmath.games.soi.SoiStartFragment;

// Trang Game (nút Game ở trang chủ): danh sách mini game (Soi Bàn Tính, Cặp Bạn Thân, Flash Anzan).
// Thêm game mới: thêm một thẻ trong fragment_games.xml rồi gán nút mở game ở đây
public class GamesFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_games, container, false);
        SubPageTopBar.setup(this, view, R.string.home_games);

        // Soi Bàn Tính: hình đại diện là bàn tính 1 cột ghi 7
        AbacusView soiIcon = view.findViewById(R.id.abacus_game_soi);
        soiIcon.setDisplayOnly(true);
        soiIcon.setFitFrame(true);
        soiIcon.setColumnsExact(1);
        soiIcon.setNumberNow(7);
        view.findViewById(R.id.card_game_soi).setOnClickListener(v -> SoiStartFragment.open(this));

        view.findViewById(R.id.card_game_pairs).setOnClickListener(v -> PairsStartFragment.open(this));
        view.findViewById(R.id.card_game_flash).setOnClickListener(v -> FlashStartFragment.open(this));
        return view;
    }
}

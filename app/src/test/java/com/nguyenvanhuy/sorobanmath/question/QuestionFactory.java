package com.nguyenvanhuy.sorobanmath.question;

import com.nguyenvanhuy.sorobanmath.sinhde.BanTinhAo;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.Operation;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepNhan;

import java.util.ArrayList;
import java.util.List;

/** Dựng câu cộng/trừ/chuỗi cho sẵn trong test (lời giải bằng bàn tính ảo, như bộ sinh đề). */
public final class QuestionFactory {

    private QuestionFactory() {
    }

    /** soHang: số đầu, rồi các số sau (âm = trừ). Level 1. */
    public static Question of(int op, long... soHang) {
        BanTinhAo banTinh = new BanTinhAo(soHang[0]);
        List<BuocGay> loiGiai = new ArrayList<>();
        List<Long> so = new ArrayList<>();
        so.add(soHang[0]);
        long tong = soHang[0];
        for (int i = 1; i < soHang.length; i++) {
            loiGiai.addAll(soHang[i] >= 0 ? banTinh.cong(soHang[i]) : banTinh.tru(-soHang[i]));
            so.add(soHang[i]);
            tong += soHang[i];
        }
        return new Question(op, 1, new Operation.CauHoi("", tong, so, loiGiai));
    }

    /** Câu nhân cho sẵn: cộng dồn tích riêng và bẫy như PhepNhan. */
    public static Question multiplication(long a, long b) {
        return new Question(QuestionMaker.OP_MUL, 1, new Operation.CauHoi("", a * b, 0, List.of(a, b),
                PhepNhan.congDon(a, b), PhepNhan.giai(a, b)));
    }
}

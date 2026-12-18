package com.nguyenvanhuy.sorobanmath.question;

import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepChia;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepNhan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Lộ trình level 1–4 của cộng, trừ, Tính chuỗi (phép chia: division, phép nhân: multiplication): mỗi level chia giai đoạn theo số câu em đã làm đúng
 * trong ván. Mỗi giai đoạn cho số chữ số và kỹ năng của từng cột (vị trí các cột xáo ngẫu nhiên):
 *
 *   Level 1  – 7 câu đúng đầu: 2 chữ số, 2 cột trực tiếp.
 *              Từ câu đúng thứ 8: 3 chữ số, 2 cột trực tiếp, 1 cột bạn nhỏ.
 *   Level 2  – 3 câu đúng đầu: 3 chữ số, 1 hoặc 2 cột trực tiếp, còn lại bạn nhỏ.
 *              5 câu tiếp: 3 chữ số, 2 cột bạn nhỏ, 1 cột trực tiếp hoặc bạn nhỏ.
 *              Sau đó: 4 chữ số, 3 cột bạn nhỏ, 1 cột bạn lớn.
 *   Level 3  – 3 câu đúng đầu: 4 chữ số, 2 cột bạn nhỏ, 2 cột bạn lớn.
 *              5 câu tiếp: 4 chữ số, 3 cột bạn lớn, 1 cột bạn nhỏ.
 *              Sau đó: 5 chữ số, 1 cột bạn nhỏ, 3 cột bạn lớn, 1 cột kết hợp.
 *   Level 4  – 3 câu đúng đầu: 4 chữ số, 3 cột bạn lớn, 1 cột kết hợp.
 *              5 câu tiếp: 4 chữ số, 2 cột bạn lớn, 2 cột kết hợp.
 *              Sau đó: 5 chữ số, 2 cột bạn lớn, 3 cột kết hợp.
 *
 * Tính chuỗi (5 số gảy liên tiếp nên nặng hơn): mỗi giai đoạn bớt 1 chữ số, bỏ một cột của kỹ năng có
 * nhiều cột nhất (bằng nhau thì bỏ kỹ năng thấp hơn). Ví dụ level 3 cuối: 4 chữ số, bạn nhỏ, 2 bạn lớn,
 * kết hợp. Chuỗi vì vậy từ 1 đến 4 chữ số.
 *
 * Phép trừ: cột đầu không có cột bên trái để mượn nên không dùng được bạn lớn, kết hợp. Cột có kỹ năng
 * thấp nhất được đặt ở đầu; nếu mọi cột đều cần mượn (level 4) thì cột đầu đổi thành trực tiếp hoặc bạn nhỏ.
 *
 * Phiếu in, game không đếm câu đúng nên dùng số thứ tự câu thay cho số câu đúng.
 */
public final class LevelStages {

    /** Số câu đúng hết giai đoạn đầu của level 1. */
    static final int LEVEL1_FIRST = 7;
    /** Level 2–4: số câu đúng hết giai đoạn 1, và hết giai đoạn 2. */
    static final int STAGE1_END = 3;
    static final int STAGE2_END = 8;

    private LevelStages() {
    }

    /** Giai đoạn (0, 1, 2) của level khi em đã làm đúng correct câu. Level 1 chỉ có giai đoạn 0, 1. */
    public static int stage(int level, int correct) {
        if (level == 1) return correct < LEVEL1_FIRST ? 0 : 1;
        if (correct < STAGE1_END) return 0;
        return correct < STAGE2_END ? 1 : 2;
    }

    /** Level kỹ năng của từng cột (chưa xếp vị trí), theo level và số câu đã làm đúng. */
    static int[] columnLevels(int level, int correct, Random random) {
        int stage = stage(level, correct);
        switch (level) {
            case 1:
                return stage == 0 ? new int[]{1, 1} : new int[]{1, 1, 2};
            case 2:
                if (stage == 0) return random.nextBoolean() ? new int[]{1, 2, 2} : new int[]{1, 1, 2};
                if (stage == 1) return new int[]{2, 2, 1 + random.nextInt(2)};
                return new int[]{2, 2, 2, 3};
            case 3:
                if (stage == 0) return new int[]{2, 2, 3, 3};
                if (stage == 1) return new int[]{2, 3, 3, 3};
                return new int[]{2, 3, 3, 3, 4};
            case 4:
                if (stage == 0) return new int[]{3, 3, 3, 4};
                if (stage == 1) return new int[]{3, 3, 4, 4};
                return new int[]{3, 3, 4, 4, 4};
            default:
                throw new IllegalArgumentException("Level phải từ 1 đến 4: " + level);
        }
    }

    /** Một giai đoạn phép chia: loại câu (không phụ thuộc cách nhẩm), số chữ số số bị chia, số chia. */
    public record DivisionStage(PhepChia.LoaiCau type, int dividendDigits, int divisorDigits) {}

    /**
     * Phép chia, cùng cách đếm giai đoạn như cộng (stage). "Chắc chắn" = đúng với cả hai cách nhẩm thương
     * (chữ số đầu, làm tròn), xem PhepChia.LoaiCau. Giai đoạn cuối mỗi level cho làm quen kỹ năng level sau.
     *
     *   Level 1 – 7 câu đúng đầu: 3÷1, thương không có 0. Sau đó: 4÷1, thương có đúng một số 0.
     *   Level 2 – 3÷1 thương có 0; 4÷1 thương có 0; 4÷2 nhẩm đúng ngay, không có 0.
     *   Level 3 – 3÷2 nhẩm đúng ngay, không có 0; 4÷2 nhẩm đúng ngay; 4÷2 có đúng một bước sửa 1 đơn vị.
     *   Level 4 – 4÷2 sửa 1 đơn vị; 5÷2 sửa 1 đơn vị; 5÷2 sửa nhiều.
     *
     * (3÷2 thương có 0 chỉ có 9 đáp án nên không dùng.)
     */
    public static DivisionStage division(int level, int correct) {
        int stage = stage(level, correct);
        switch (level) {
            case 1:
                return stage == 0 ? new DivisionStage(PhepChia.LoaiCau.DUNG_NGAY_KHONG_0, 3, 1)
                        : new DivisionStage(PhepChia.LoaiCau.MOT_SO_0, 4, 1);
            case 2:
                if (stage == 0) return new DivisionStage(PhepChia.LoaiCau.CO_SO_0, 3, 1);
                if (stage == 1) return new DivisionStage(PhepChia.LoaiCau.CO_SO_0, 4, 1);
                return new DivisionStage(PhepChia.LoaiCau.DUNG_NGAY_KHONG_0, 4, 2);
            case 3:
                if (stage == 0) return new DivisionStage(PhepChia.LoaiCau.DUNG_NGAY_KHONG_0, 3, 2);
                if (stage == 1) return new DivisionStage(PhepChia.LoaiCau.DUNG_NGAY, 4, 2);
                return new DivisionStage(PhepChia.LoaiCau.MOT_BUOC_SUA_1, 4, 2);
            case 4:
                if (stage == 0) return new DivisionStage(PhepChia.LoaiCau.SUA_1, 4, 2);
                if (stage == 1) return new DivisionStage(PhepChia.LoaiCau.SUA_1, 5, 2);
                return new DivisionStage(PhepChia.LoaiCau.SUA_NHIEU, 5, 2);
            default:
                throw new IllegalArgumentException("Level phải từ 1 đến 4: " + level);
        }
    }

    /** Một giai đoạn phép nhân: loại câu, số chữ số thừa số 1, thừa số 2 (số nhân). */
    public record MultiplicationStage(PhepNhan.LoaiCau type, int digits1, int digits2) {}

    /**
     * Phép nhân, cùng cách đếm giai đoạn như cộng (stage). Mỗi level một cái khó mới: tích riêng đủ 2
     * chữ số, tích riêng 06, số nhân 2 chữ số, số 0 trong thừa số. Giai đoạn cuối làm quen level sau.
     *
     *   Level 1 – 7 câu đúng đầu: 2×1 tích riêng đủ 2 chữ số. Sau đó: 3×1 có đúng một 06.
     *   Level 2 – 3×1 có 06; 4×1 có 06; 2×2 tích riêng đủ 2 chữ số.
     *   Level 3 – 2×2 không có 0; 3×2 không có 0; 3×2 có đúng một số 0 ở cuối thừa số.
     *   Level 4 – 3×2 có đúng một số 0 ở giữa; 4×2 có đúng một số 0 ở giữa; 4×2 có số 0 ở giữa.
     */
    public static MultiplicationStage multiplication(int level, int correct) {
        int stage = stage(level, correct);
        switch (level) {
            case 1:
                return stage == 0 ? new MultiplicationStage(PhepNhan.LoaiCau.DU_2_CHU_SO, 2, 1)
                        : new MultiplicationStage(PhepNhan.LoaiCau.MOT_06, 3, 1);
            case 2:
                if (stage == 0) return new MultiplicationStage(PhepNhan.LoaiCau.CO_06, 3, 1);
                if (stage == 1) return new MultiplicationStage(PhepNhan.LoaiCau.CO_06, 4, 1);
                return new MultiplicationStage(PhepNhan.LoaiCau.DU_2_CHU_SO, 2, 2);
            case 3:
                if (stage == 0) return new MultiplicationStage(PhepNhan.LoaiCau.KHONG_0, 2, 2);
                if (stage == 1) return new MultiplicationStage(PhepNhan.LoaiCau.KHONG_0, 3, 2);
                return new MultiplicationStage(PhepNhan.LoaiCau.MOT_0_CUOI, 3, 2);
            case 4:
                if (stage == 0) return new MultiplicationStage(PhepNhan.LoaiCau.MOT_0_GIUA, 3, 2);
                if (stage == 1) return new MultiplicationStage(PhepNhan.LoaiCau.MOT_0_GIUA, 4, 2);
                return new MultiplicationStage(PhepNhan.LoaiCau.CO_0_GIUA, 4, 2);
            default:
                throw new IllegalArgumentException("Level phải từ 1 đến 4: " + level);
        }
    }

    /**
     * Tính chuỗi bớt một cột: cột của level có nhiều cột nhất (bằng nhau thì level thấp hơn), để giai
     * đoạn vẫn giữ đủ các loại kỹ năng.
     */
    static int chainDroppedLevel(List<Integer> levels) {
        int best = levels.get(0), bestCount = 0;
        for (int l : levels) {
            int count = Collections.frequency(levels, l);
            if (count > bestCount || (count == bestCount && l < best)) {
                best = l;
                bestCount = count;
            }
        }
        return best;
    }

    /**
     * Kỹ năng từng cột của câu tiếp theo, cot[0] = hàng đơn vị; số cột cũng là số chữ số của mọi số
     * trong câu. subtraction: phép trừ (cột đầu không dùng được bạn lớn, kết hợp).
     * chain: Tính chuỗi (5 số gảy liên tiếp) ít hơn cộng, trừ một chữ số, xem chainDroppedLevel.
     */
    public static KyNang[] columns(int level, int correct, boolean subtraction, boolean chain, Random random) {
        List<Integer> levels = new ArrayList<>();
        for (int l : columnLevels(level, correct, random)) levels.add(l);
        if (chain) levels.remove(Integer.valueOf(chainDroppedLevel(levels)));
        Collections.shuffle(levels, random);
        int lead = levels.size() - 1;
        if (subtraction && levels.get(lead) >= KyNang.BAN_LON.level()) {
            // Đưa cột kỹ năng thấp nhất lên đầu; vẫn cần mượn thì đổi thành trực tiếp hoặc bạn nhỏ
            int min = 0;
            for (int i = 1; i < levels.size(); i++) if (levels.get(i) < levels.get(min)) min = i;
            Collections.swap(levels, min, lead);
            if (levels.get(lead) >= KyNang.BAN_LON.level()) levels.set(lead, 1 + random.nextInt(KyNang.BAN_NHO.level()));
        }
        KyNang[] cot = new KyNang[levels.size()];
        for (int i = 0; i < cot.length; i++) cot[i] = KyNang.tuLevel(levels.get(i));
        return cot;
    }
}

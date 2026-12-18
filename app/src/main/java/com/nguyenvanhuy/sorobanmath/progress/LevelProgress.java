package com.nguyenvanhuy.sorobanmath.progress;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Tiến độ của một level (một phép, một cấp độ 1–4): WINDOW câu gần nhất, đúng/sai và thời gian.
 *
 * Đạt level khi đã làm đủ WINDOW câu, đúng ít nhất MIN_CORRECT câu, và tốc độ (trung vị của
 * thời gian mục tiêu / thời gian làm, trên các câu đúng) từ 100% trở lên. Thời gian mục tiêu
 * mỗi câu tính theo khối lượng thao tác của câu đó (Question.targetTimeMs), nên câu dài được
 * nhiều thời gian hơn.
 *
 * Lưu thành chuỗi "1:5200:6500,0:9100:6500,…" (đúng:thời gian:mục tiêu, mili giây), đọc lại bằng parse.
 */
public final class LevelProgress {

    public static final int WINDOW = 20;
    public static final int MIN_CORRECT = 18;
    public static final int MIN_SPEED_PERCENT = 100;

    private record Entry(boolean correct, long timeMs, long targetMs) {}

    private final Deque<Entry> entries = new ArrayDeque<>();

    public void add(boolean correct, long timeMs, long targetMs) {
        entries.addLast(new Entry(correct, Math.max(1, timeMs), Math.max(1, targetMs)));
        while (entries.size() > WINDOW) entries.removeFirst();
    }

    /** Số câu đã làm trong cửa sổ (tối đa WINDOW). */
    public int count() {
        return entries.size();
    }

    public int correctCount() {
        int n = 0;
        for (Entry e : entries) if (e.correct) n++;
        return n;
    }

    /** Tốc độ: trung vị của mục tiêu / thời gian (×100) trên các câu đúng; −1 nếu chưa có câu đúng. */
    public int speedPercent() {
        List<Double> ratios = new ArrayList<>();
        for (Entry e : entries) if (e.correct) ratios.add((double) e.targetMs / e.timeMs);
        if (ratios.isEmpty()) return -1;
        Collections.sort(ratios);
        int n = ratios.size();
        double median = n % 2 == 1 ? ratios.get(n / 2) : (ratios.get(n / 2 - 1) + ratios.get(n / 2)) / 2;
        return (int) Math.round(median * 100);
    }

    public boolean mastered() {
        return count() >= WINDOW && correctCount() >= MIN_CORRECT && speedPercent() >= MIN_SPEED_PERCENT;
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Entry e : entries) {
            if (sb.length() > 0) sb.append(',');
            sb.append(String.format(Locale.US, "%d:%d:%d", e.correct ? 1 : 0, e.timeMs, e.targetMs));
        }
        return sb.toString();
    }

    /** Đọc lại chuỗi của serialize(); phần hỏng thì bỏ qua. */
    public static LevelProgress parse(String text) {
        LevelProgress p = new LevelProgress();
        if (text == null || text.isEmpty()) return p;
        for (String part : text.split(",")) {
            String[] f = part.split(":");
            if (f.length != 3) continue;
            try {
                p.add(f[0].equals("1"), Long.parseLong(f[1]), Long.parseLong(f[2]));
            } catch (NumberFormatException ignored) {
                // dữ liệu hỏng: bỏ dòng này
            }
        }
        return p;
    }
}

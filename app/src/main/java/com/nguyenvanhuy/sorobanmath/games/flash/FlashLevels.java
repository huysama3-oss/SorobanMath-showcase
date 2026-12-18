package com.nguyenvanhuy.sorobanmath.games.flash;

import java.util.List;

// Thang bậc Flash Anzan theo bảng kiểm định của Hiệp hội Kiểm định Flash Anzan Nhật Bản (日本フラッシュ暗算検定協会),
// từ 20 kyu đến 8 dan. Dừng ở 8 dan (400 ms mỗi số, 2,5 lần/giây): từ 9 dan trở lên số chớp nhanh hơn 3 lần/giây,
// ngưỡng dễ gây động kinh do ánh sáng (WCAG 2.3.1), nên app không làm.
// Ba bậc 20–18 kyu bảng thi trực tuyến để trống thời gian; số giây lấy theo bảng dành cho trường học của Hiệp hội.
// Java thuần (test JUnit ở app/src/test)
public final class FlashLevels {

    // Cách ra đề của một bậc (xem FlashMaker)
    public enum Kind {
        ADD_DIRECT,   // chỉ cộng, chỉ gảy trực tiếp (không bạn nhỏ, không nhớ)
        ADD_SMALL,    // chỉ cộng, có bạn nhỏ, không nhớ
        MIX_SMALL,    // cộng–trừ, có bạn nhỏ, không nhớ / không mượn
        TENS,         // như MIX_SMALL nhưng là số tròn chục (10, 20 … 90)
        CARRY         // chỉ cộng, có nhớ (câu nào cũng có bước bạn lớn hoặc kết hợp)
    }

    // kyu > 0: bậc kyu; kyu == 0: dan (dan = 1 là Shodan)
    public record Level(int index, int kyu, int dan, int digits, int terms, int totalMs, Kind kind) {
        public int cycleMs() {
            return totalMs / terms;
        }
    }

    // Mỗi số không chớp nhanh hơn chừng này (8 dan); cũng là giới hạn của chế độ Tự chọn
    public static final int MIN_CYCLE_MS = 400;

    public static final List<Level> ALL = List.of(
            kyu(0, 20, 1, 3, 5000, Kind.ADD_DIRECT),
            kyu(1, 19, 1, 3, 5000, Kind.ADD_SMALL),
            kyu(2, 18, 1, 5, 7000, Kind.MIX_SMALL),
            kyu(3, 17, 1, 8, 10000, Kind.MIX_SMALL),
            kyu(4, 16, 1, 10, 12000, Kind.MIX_SMALL),
            kyu(5, 15, 1, 12, 15000, Kind.MIX_SMALL),
            kyu(6, 14, 1, 15, 15000, Kind.MIX_SMALL),
            kyu(7, 13, 1, 20, 15000, Kind.MIX_SMALL),
            kyu(8, 12, 2, 10, 10000, Kind.TENS),
            kyu(9, 11, 2, 15, 15000, Kind.MIX_SMALL),
            kyu(10, 10, 2, 2, 4000, Kind.CARRY),
            kyu(11, 9, 2, 3, 6000, Kind.CARRY),
            kyu(12, 8, 2, 4, 7000, Kind.CARRY),
            kyu(13, 7, 2, 5, 8000, Kind.CARRY),
            kyu(14, 6, 2, 6, 9000, Kind.CARRY),
            kyu(15, 5, 2, 7, 10000, Kind.CARRY),
            kyu(16, 4, 2, 8, 11000, Kind.CARRY),
            kyu(17, 3, 2, 10, 12000, Kind.CARRY),
            kyu(18, 2, 2, 12, 12000, Kind.CARRY),
            kyu(19, 1, 2, 15, 13000, Kind.CARRY),
            dan(20, 1, 2, 15, 10000),
            dan(21, 2, 3, 4, 4000),
            dan(22, 3, 3, 6, 5000),
            dan(23, 4, 3, 8, 6000),
            dan(24, 5, 3, 10, 7000),
            dan(25, 6, 3, 12, 8000),
            dan(26, 7, 3, 15, 8000),
            dan(27, 8, 3, 15, 6000));

    private FlashLevels() {
    }

    public static Level get(int index) {
        return ALL.get(Math.max(0, Math.min(ALL.size() - 1, index)));
    }

    private static Level kyu(int index, int kyu, int digits, int terms, int totalMs, Kind kind) {
        return new Level(index, kyu, 0, digits, terms, totalMs, kind);
    }

    private static Level dan(int index, int dan, int digits, int terms, int totalMs) {
        return new Level(index, 0, dan, digits, terms, totalMs, Kind.CARRY);
    }
}

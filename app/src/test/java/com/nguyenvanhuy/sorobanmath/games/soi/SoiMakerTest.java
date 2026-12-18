package com.nguyenvanhuy.sorobanmath.games.soi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// Kiểm thử bộ ra câu của mini game Soi Bàn Tính
public class SoiMakerTest {

    // Đáp án nhiễu của 37 trên 2 cột theo từng kiểu lỗi
    @Test
    public void candidatesFollowBeadMistakes() {
        Map<Integer, Integer> c = asMap(SoiMaker.candidates(37, 2));
        assertEquals(SoiMaker.MISTAKE_COUNT, (int) c.get(33)); // 7 = 1 hạt trên + 2 hạt dưới → đếm thành 3
        assertEquals(SoiMaker.MISTAKE_IDLE, (int) c.get(62));  // hạt nằm xa: 9 − 3 = 6, 9 − 7 = 2
        assertEquals(SoiMaker.MISTAKE_UPPER, (int) c.get(32)); // quên hạt trên ở cột đơn vị
        assertEquals(SoiMaker.MISTAKE_UPPER, (int) c.get(87)); // thừa hạt trên ở cột chục
        assertEquals(SoiMaker.MISTAKE_ONE, (int) c.get(38));
        assertEquals(SoiMaker.MISTAKE_ONE, (int) c.get(36));
        assertEquals(SoiMaker.MISTAKE_ONE, (int) c.get(47));
        assertEquals(SoiMaker.MISTAKE_ONE, (int) c.get(27));
        assertTrue(!c.containsKey(37));
    }

    // Lệch 1 hạt chỉ trong nhóm hạt dưới: 5 không thành 4 (đó là đổi cả hạt trên), 4 không thành 5
    @Test
    public void offByOneStaysInLowerBeads() {
        Map<Integer, Integer> five = asMap(SoiMaker.candidates(5, 1));
        assertTrue(five.containsKey(6));
        assertNotEquals(Integer.valueOf(SoiMaker.MISTAKE_ONE), five.get(4));
        Map<Integer, Integer> four = asMap(SoiMaker.candidates(4, 1));
        assertTrue(four.containsKey(3));
        assertNotEquals(Integer.valueOf(SoiMaker.MISTAKE_ONE), four.get(5));
    }

    // Đáp án nhiễu luôn đủ số chữ số của ván: không có số 0 đứng đầu, không tràn cột
    @Test
    public void candidatesKeepDigitCount() {
        for (int columns = 1; columns <= 4; columns++) {
            int step = columns == 4 ? 7 : 1;
            for (int v = SoiMaker.min(columns); v <= SoiMaker.max(columns); v += step) {
                for (int[] c : SoiMaker.candidates(v, columns)) {
                    assertTrue(v + " → " + c[0], c[0] >= SoiMaker.min(columns) && c[0] <= SoiMaker.max(columns));
                    assertNotEquals(v, c[0]);
                }
            }
        }
    }

    // Mỗi câu: 4 lựa chọn khác nhau, đúng một đáp án đúng ở vị trí answer, cùng số chữ số
    @Test
    public void questionsAreWellFormed() {
        Random random = new Random(7);
        for (int columns = 1; columns <= 4; columns++) {
            for (int game = 0; game < 200; game++) {
                SoiMaker maker = new SoiMaker(random, columns);
                Set<Integer> values = new HashSet<>();
                int previous = -1;
                for (int q = 0; q < SoiMaker.QUESTIONS; q++) {
                    SoiMaker.Question question = maker.next(q % 2);
                    // 1 cột chỉ có 9 số: dùng hết mới lặp, không bao giờ trùng câu ngay trước
                    if (q < SoiMaker.max(columns) - SoiMaker.min(columns) + 1) {
                        assertTrue("không lặp số trong ván", values.add(question.value));
                    }
                    assertNotEquals(previous, question.value);
                    previous = question.value;
                    Set<Integer> seen = new HashSet<>();
                    int answers = 0;
                    for (int i = 0; i < SoiMaker.CHOICES; i++) {
                        int n = question.choices[i];
                        assertTrue(seen.add(n));
                        assertTrue(n >= SoiMaker.min(columns) && n <= SoiMaker.max(columns));
                        if (question.mistakes[i] == SoiMaker.NO_MISTAKE) {
                            answers++;
                            assertEquals(question.value, n);
                            assertEquals(i, question.answer);
                        }
                    }
                    assertEquals(1, answers);
                }
            }
        }
    }

    // Đáp án nhiễu ưu tiên lỗi đọc hạt: với 2 cột trở lên hầu như không phải lấy số ngẫu nhiên
    @Test
    public void distractorsPreferRealMistakes() {
        Random random = new Random(11);
        int other = 0, total = 0;
        for (int game = 0; game < 300; game++) {
            SoiMaker maker = new SoiMaker(random, 2);
            for (int q = 0; q < SoiMaker.QUESTIONS; q++) {
                SoiMaker.Question question = maker.next(SoiMaker.KIND_READ);
                for (int m : question.mistakes) {
                    if (m == SoiMaker.NO_MISTAKE) continue;
                    total++;
                    if (m == SoiMaker.MISTAKE_OTHER) other++;
                }
            }
        }
        assertEquals(0, other);
        assertTrue(total > 0);
    }

    // Ván Trộn: 5 câu mỗi loại, không quá 3 câu cùng loại liền nhau
    @Test
    public void mixedKindsAreBalanced() {
        Random random = new Random(3);
        for (int t = 0; t < 500; t++) {
            int[] kinds = SoiMaker.mixedKinds(random, SoiMaker.QUESTIONS);
            int read = 0, run = 0;
            for (int i = 0; i < kinds.length; i++) {
                if (kinds[i] == SoiMaker.KIND_READ) read++;
                run = i > 0 && kinds[i] == kinds[i - 1] ? run + 1 : 1;
                assertTrue(run <= 3);
            }
            assertEquals(5, read);
        }
    }

    @Test
    public void starsByCorrectAnswers() {
        assertEquals(3, SoiMaker.stars(10, 10));
        assertEquals(2, SoiMaker.stars(9, 10));
        assertEquals(2, SoiMaker.stars(8, 10));
        assertEquals(1, SoiMaker.stars(7, 10));
        assertEquals(1, SoiMaker.stars(5, 10));
        assertEquals(0, SoiMaker.stars(4, 10));
    }

    @Test
    public void digitsOfValue() {
        assertArrayEquals(new int[]{0, 3, 7}, SoiMaker.digits(37, 3));
        assertArrayEquals(new int[]{5, 0, 6}, SoiMaker.digits(506, 3));
    }

    private static Map<Integer, Integer> asMap(List<int[]> candidates) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int[] c : candidates) map.put(c[0], c[1]);
        return map;
    }
}

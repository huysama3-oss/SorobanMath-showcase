package com.nguyenvanhuy.sorobanmath.games.flash;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.nguyenvanhuy.sorobanmath.sinhde.BanTinhAo;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;

import org.junit.Test;

import java.util.List;
import java.util.Random;

// Kiểm thử thang bậc và bộ ra câu của Flash Anzan
public class FlashMakerTest {

    private static final int PER_LEVEL = 300;

    @Test
    public void levelTable() {
        assertEquals(28, FlashLevels.ALL.size());
        for (int i = 0; i < FlashLevels.ALL.size(); i++) {
            FlashLevels.Level level = FlashLevels.ALL.get(i);
            assertEquals(i, level.index());
            assertTrue("chậm nhất 3 lần/giây: " + level, level.cycleMs() >= FlashLevels.MIN_CYCLE_MS);
            assertTrue((level.kyu() > 0) != (level.dan() > 0));
        }
        FlashLevels.Level first = FlashLevels.ALL.get(0), last = FlashLevels.ALL.get(27);
        assertEquals(20, first.kyu());
        assertEquals(8, last.dan());
        assertEquals(400, last.cycleMs());
        assertEquals(1, FlashLevels.ALL.get(20).dan()); // Shodan
        assertEquals(1, FlashLevels.ALL.get(19).kyu());
    }

    @Test
    public void everyLevel() {
        Random random = new Random(7);
        for (FlashLevels.Level level : FlashLevels.ALL) {
            int repeats = 0;
            for (int n = 0; n < PER_LEVEL; n++) {
                FlashMaker.Question q = FlashMaker.forLevel(level, random);
                List<Long> numbers = q.numbers();
                assertEquals(level.terms(), numbers.size());
                assertTrue(numbers.get(0) > 0);
                if (FlashMaker.hasRepeat(numbers)) repeats++;

                long sum = 0;
                for (long x : numbers) {
                    assertEquals("số chữ số: " + numbers, level.digits(), Long.toString(Math.abs(x)).length());
                    if (level.kind() == FlashLevels.Kind.TENS) assertEquals(0, x % 10);
                    if (level.kind() == FlashLevels.Kind.ADD_DIRECT || level.kind() == FlashLevels.Kind.ADD_SMALL
                            || level.kind() == FlashLevels.Kind.CARRY) {
                        assertTrue("chỉ cộng: " + numbers, x > 0);
                    }
                    sum += x;
                    assertTrue("tổng tạm âm: " + numbers, sum >= 0);
                    if (level.kind() != FlashLevels.Kind.CARRY) {
                        long max = level.kind() == FlashLevels.Kind.TENS ? 90 : level.digits() == 1 ? 9 : 99;
                        assertTrue("có nhớ ở bậc không nhớ: " + numbers, sum <= max);
                    }
                }
                assertEquals(sum, q.answer());
                if (level.kind() == FlashLevels.Kind.CARRY) assertTrue("không có bước nhớ: " + numbers, hasCarry(numbers));
                if (level.kind() == FlashLevels.Kind.ADD_DIRECT) assertFalse(hasSkill(numbers, KyNang.BAN_NHO));
            }
            assertTrue("quá nhiều số lặp ở " + level + ": " + repeats, repeats * 50 <= PER_LEVEL);
        }
    }

    @Test
    public void custom() {
        Random random = new Random(11);
        int[][] settings = {{1, 30, 0}, {1, 2, 0}, {4, 30, 1}, {4, 2, 1}, {2, 10, 1}, {3, 15, 0}};
        for (int[] s : settings) {
            for (int n = 0; n < 100; n++) {
                FlashMaker.Question q = FlashMaker.custom(s[0], s[1], s[2] == 1, random);
                assertEquals(s[1], q.numbers().size());
                long sum = 0;
                for (long x : q.numbers()) {
                    assertEquals(s[0], Long.toString(Math.abs(x)).length());
                    if (s[2] == 0) assertTrue(x > 0);
                    sum += x;
                    assertTrue(sum >= 0);
                }
                assertEquals(sum, q.answer());
            }
        }
    }

    @Test
    public void timing() {
        assertEquals(800, FlashMaker.clampTotalMs(100, 2));
        assertEquals(6000, FlashMaker.clampTotalMs(99000, 2));
        assertEquals(80, FlashMaker.blankMs(400));
        assertEquals(200, FlashMaker.blankMs(2000));
        assertEquals(2, FlashMaker.verdict(7));
        assertEquals(1, FlashMaker.verdict(5));
        assertEquals(0, FlashMaker.verdict(4));
    }

    private static boolean hasCarry(List<Long> numbers) {
        return hasSkill(numbers, KyNang.BAN_LON) || hasSkill(numbers, KyNang.KET_HOP);
    }

    private static boolean hasSkill(List<Long> numbers, KyNang skill) {
        BanTinhAo abacus = new BanTinhAo(numbers.get(0));
        for (int i = 1; i < numbers.size(); i++) {
            long x = numbers.get(i);
            List<BuocGay> steps = x >= 0 ? abacus.cong(x) : abacus.tru(-x);
            for (BuocGay b : steps) if (b.kyNang() == skill) return true;
        }
        return false;
    }
}

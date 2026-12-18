package com.nguyenvanhuy.sorobanmath.games.pairs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

// Kiểm thử bộ ra câu của mini game Cặp Bạn Thân
public class PairsMakerTest {

    @Test
    public void prompts() {
        check(5, PairsMaker.FORM_JOIN, 3, "5 = 3 + ", 2);
        check(5, PairsMaker.FORM_ADD, 3, "3 = 5 − ", 2);
        check(5, PairsMaker.FORM_SUB, 1, "−1 = −5 + ", 4);
        check(10, PairsMaker.FORM_JOIN, 9, "10 = 9 + ", 1);
        check(10, PairsMaker.FORM_ADD, 7, "7 = 10 − ", 3);
        check(10, PairsMaker.FORM_SUB, 4, "−4 = −10 + ", 6);
    }

    private static void check(int base, int form, int number, String prompt, int answer) {
        PairsMaker.Question q = new PairsMaker.Question(base, form, number);
        assertEquals(prompt, q.prompt());
        assertEquals(answer, q.answer());
    }

    @Test
    public void decks() {
        assertEquals(12, new HashSet<>(PairsMaker.all(PairsMaker.SMALL)).size());
        assertEquals(27, new HashSet<>(PairsMaker.all(PairsMaker.BIG)).size());
    }

    @Test
    public void kindsMatchChoice() {
        for (int seed = 0; seed < 500; seed++) {
            for (PairsMaker.Question q : play(seed, true, false, 0)) assertEquals(PairsMaker.SMALL, q.base);
            List<PairsMaker.Question> big = play(seed, false, true, 0);
            for (PairsMaker.Question q : big) assertEquals(PairsMaker.BIG, q.base);
            assertEquals("Anh Bạn Lớn không lặp câu", PairsMaker.QUESTIONS, new HashSet<>(big).size());
            int smalls = 0;
            for (PairsMaker.Question q : play(seed, true, true, 0)) if (q.base == PairsMaker.SMALL) smalls++;
            assertEquals(PairsMaker.QUESTIONS / 2, smalls);
        }
    }

    // Sai ngẫu nhiên hay sai hết vẫn ra đủ câu, không trùng đáp án liền nhau
    @Test
    public void survivesMistakes() {
        for (int seed = 0; seed < 500; seed++) {
            for (int percent : new int[]{30, 100}) {
                play(seed, true, false, percent);
                play(seed, false, true, percent);
                play(seed, true, true, percent);
            }
        }
    }

    @Test
    public void missedQuestionComesBack() {
        for (int seed = 0; seed < 500; seed++) {
            PairsMaker maker = new PairsMaker(new Random(seed), true, false);
            PairsMaker.Question first = maker.next();
            maker.missed(first);
            assertNotEquals(first, maker.next());
            assertNotEquals(first, maker.next());
            boolean back = false;
            for (int i = 0; i < 2; i++) back |= maker.next().equals(first); // trùng đáp án thì lùi thêm một câu
            assertTrue(back);
        }
    }

    @Test
    public void stars() {
        assertEquals(3, PairsMaker.stars(20, 20));
        assertEquals(2, PairsMaker.stars(16, 20));
        assertEquals(1, PairsMaker.stars(15, 20));
        assertEquals(0, PairsMaker.stars(9, 20));
    }

    private static List<PairsMaker.Question> play(int seed, boolean small, boolean big, int wrongPercent) {
        PairsMaker maker = new PairsMaker(new Random(seed), small, big);
        Random player = new Random(seed * 31L + 7);
        List<PairsMaker.Question> out = new ArrayList<>();
        for (int i = 0; i < PairsMaker.QUESTIONS; i++) {
            PairsMaker.Question q = maker.next();
            if (i > 0) assertNotEquals(out.get(i - 1).answer(), q.answer());
            out.add(q);
            if (player.nextInt(100) < wrongPercent) maker.missed(q);
        }
        return out;
    }
}

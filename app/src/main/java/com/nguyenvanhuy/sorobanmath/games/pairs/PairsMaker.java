package com.nguyenvanhuy.sorobanmath.games.pairs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// Ra câu cho mini game Cặp Bạn Thân (Java thuần, test JUnit ở app/src/test). Mỗi câu là một phép đổi của Anh Bạn Nhỏ
// (bù 5) hoặc Anh Bạn Lớn (bù 10), điền một chữ số, dấu đã in sẵn:
//   FORM_JOIN 5 = 3 + ?   FORM_ADD 3 = 5 − ?   FORM_SUB −1 = −5 + ?
// Xáo hết bộ câu của loại rồi mới lặp lại; câu liền nhau không cùng đáp án; câu trả lời sai được hỏi lại sau
// vài câu. Chọn cả hai loại thì mỗi loại một nửa ván (câu hỏi lại chiếm chỗ của một câu mới)
final class PairsMaker {

    static final int QUESTIONS = 20;

    static final int SMALL = 5;  // Anh Bạn Nhỏ
    static final int BIG = 10;   // Anh Bạn Lớn

    static final int FORM_JOIN = 0, FORM_ADD = 1, FORM_SUB = 2;
    private static final int FORMS = 3;

    private static final int RETRY_AFTER = 3;  // trả lời sai thì cách chừng ấy câu hỏi lại
    private static final int RECENT = 3;       // bộ câu vừa xáo lại không ra ngay câu mới hỏi

    static final class Question {
        final int base;   // SMALL hoặc BIG
        final int form;
        final int number; // số đã cho

        Question(int base, int form, int number) {
            this.base = base;
            this.form = form;
            this.number = number;
        }

        int answer() {
            return base - number;
        }

        // Phần trước ô trống
        String prompt() {
            switch (form) {
                case FORM_ADD:
                    return number + " = " + base + " − ";
                case FORM_SUB:
                    return "−" + number + " = −" + base + " + ";
                default:
                    return base + " = " + number + " + ";
            }
        }

        // Số nhỏ của cặp: 7 = 10 − 3 và 3 = 10 − 7 là cùng một cặp 3 – 7
        int pairLow() {
            return Math.min(number, answer());
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Question && ((Question) o).base == base && ((Question) o).form == form
                    && ((Question) o).number == number;
        }

        @Override
        public int hashCode() {
            return (base * FORMS + form) * 10 + number;
        }
    }

    private static final class Retry {
        final Question question;
        final int due; // hỏi lại từ câu thứ mấy

        Retry(Question question, int due) {
            this.question = question;
            this.due = due;
        }
    }

    private final Random random;
    private final List<Integer> bases = new ArrayList<>(); // loại của từng câu trong ván
    private final List<Question> smallBag = new ArrayList<>();
    private final List<Question> bigBag = new ArrayList<>();
    private final List<Retry> retries = new ArrayList<>();// liệt kê số câu trả lời sai
    private final List<Question> recent = new ArrayList<>();
    private int index = -1;

    PairsMaker(Random random, boolean small, boolean big) {
        if (!small && !big) throw new IllegalArgumentException("Phải chọn ít nhất một loại");
        this.random = random;
        for (int i = 0; i < QUESTIONS; i++) bases.add(small && (!big || i % 2 == 0) ? SMALL : BIG);
        Collections.shuffle(bases, random);
    }

    // Mọi câu của một loại: Anh Bạn Nhỏ 12 câu, Anh Bạn Lớn 27 câu
    static List<Question> all(int base) {
        List<Question> out = new ArrayList<>();
        for (int form = 0; form < FORMS; form++) {
            for (int number = 1; number < base; number++) out.add(new Question(base, form, number));
        }
        return out;
    }

    Question next() {
        index++;
        Question q = takeRetry();
        if (q == null) q = draw(bases.get(index));
        recent.add(q);
        if (recent.size() > RECENT) recent.remove(0);
        return q;
    }

    // Câu vừa hỏi bị trả lời sai: hỏi lại sau vài câu (hết ván trước đó thì thôi)
    void missed(Question question) {
        retries.add(new Retry(question, index + RETRY_AFTER));
    }

    private Question takeRetry() {
        for (int i = 0; i < retries.size(); i++) {
            Retry retry = retries.get(i);
            if (retry.due <= index && retry.question.answer() != lastAnswer()) {
                retries.remove(i);
                return retry.question;
            }
        }
        return null;
    }

    private Question draw(int base) {
        List<Question> bag = base == SMALL ? smallBag : bigBag;
        int found = find(bag);
        if (found < 0) {
            // Bộ đã hết (hoặc các câu còn lại chưa ra được): xáo bộ mới, xếp sau các câu còn lại
            List<Question> deck = all(base);
            Collections.shuffle(deck, random);
            bag.addAll(deck);
            found = find(bag);
        }
        return bag.remove(found);
    }

    // Câu đầu tiên trong bộ dùng được: khác đáp án câu trước, không vừa hỏi, không đang chờ hỏi lại
    private int find(List<Question> bag) {
        for (int i = 0; i < bag.size(); i++) {
            Question q = bag.get(i);
            if (q.answer() != lastAnswer() && !recent.contains(q) && !waiting(q)) return i;
        }
        // Cả bộ đầy mà vẫn không có (sai liên tục): chỉ cần khác đáp án câu trước
        if (bag.size() >= all(SMALL).size()) {
            for (int i = 0; i < bag.size(); i++) if (bag.get(i).answer() != lastAnswer()) return i;
        }
        return -1;
    }

    private boolean waiting(Question q) {
        for (Retry retry : retries) if (retry.question.equals(q)) return true;
        return false;
    }

    private int lastAnswer() {
        return recent.isEmpty() ? -1 : recent.get(recent.size() - 1).answer();
    }

    // Sao cuối ván: đúng hết 3 sao, đúng từ 80% 2 sao, từ một nửa 1 sao
    static int stars(int correct, int total) {
        if (correct >= total) return 3;
        if (correct * 5 >= total * 4) return 2;
        return correct * 2 >= total ? 1 : 0;
    }
}

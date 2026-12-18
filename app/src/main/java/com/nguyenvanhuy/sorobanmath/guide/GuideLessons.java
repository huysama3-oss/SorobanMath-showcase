package com.nguyenvanhuy.sorobanmath.guide;

import static com.nguyenvanhuy.sorobanmath.abacus.AbacusView.COLOR_ARROW_OUTPUT;
import static com.nguyenvanhuy.sorobanmath.abacus.AbacusView.COLOR_MARK;
import static com.nguyenvanhuy.sorobanmath.abacus.AbacusView.HIGHLIGHT_NONE;
import static com.nguyenvanhuy.sorobanmath.abacus.AbacusView.HIGHLIGHT_RODS;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.abacus.AbacusView;

import java.util.ArrayList;
import java.util.List;

// Nội dung các bài Hướng dẫn: mỗi bài là một chuỗi bước.
// Bước giải thích: bàn tính hiện sẵn một số, khung xanh chỉ vào phần đang nói tới, người dùng bấm › để đi tiếp.
// Bước gảy thử (target): người dùng phải tự gảy cho bàn tính hiện đúng số đích thì nút › mới sáng.
// Bàn tính có COLUMNS cột (bài Nhân: MUL_COLUMNS, Chia: DIV_COLUMNS), cột 0 bên trái, cột ONES là hàng đơn vị.
// Bài Chia, Chia 2 chữ số: kiểu Soroban, số bị chia sát bên phải, thương ở bên trái; thương lùi (số chữ số của số
// chia + 1) cột từ chữ số cuối của phần đang chia. Mũi tên đỏ chỉ cột ghi thương, mũi tên nâu chỉ cột đang bớt.
// Bài Nhân: số bị nhân không đổi nên không gảy lên bàn tính, chỉ gảy tích;
// tích bắt đầu ở cột thứ (tổng số chữ số hai số) tính từ phải, mũi tên đỏ chỉ cột nhận chữ số cuối của tích riêng.
// Màu: ước thương chữ đỏ (hạt số đang chia tô đỏ, ô +…), nhân lại để trừ chữ nâu (ô −…)
// Hội thoại: mỗi bước là một câu của Sóc (mặc định), Nhím hoặc Nhím thắc mắc (ask), chữ hiện dần trong khung giấy cuộn;
// cont(): câu nối tiếp câu trước, hiện tiếp sau chữ của bước trước. Chú thích trên bàn tính (GuideOverlayView):
// dim (làm tối, chừa chỗ khoanh sáng), ring (khoanh sáng), pulse (nháy hạt), push (mũi tên đẩy / gạt hạt),
// note (nhãn chữ có mũi tên cong), headers (tên hàng dưới cột). Chỗ được chỉ tới viết bằng Mark: beam(), upper(),
// lower(), cols(), dot(), order() (cột kế tiếp cần gảy theo số đích, từ trái sang phải).
// guided(): bước gảy thử có dẫn dắt: ở cột kế tiếp chỉ một hạt nhấp nháy và gảy được (hạt ngón tay chỉ vào, gảy nó
// là cả cụm hạt cùng phía đi theo); nút Quay lại khoá, không có Xem mẫu cho tới khi gảy đúng.
// via(n) + stages(): dẫn dắt hai chặng, gảy về n trước rồi mới tới số đích; mỗi chặng hiện thêm một dòng nhắc
// Thêm / sửa bước: sửa mảng của bài trong TOPICS, chữ để trong strings.xml (nhóm "Hướng dẫn")
final class GuideLessons {

    static final int COLUMNS = 4;
    private static final int MUL_COLUMNS = 5;   // bài Nhân: chỉ gảy tích, không có vạch xanh
    private static final int DIV_COLUMNS = 5;   // bài Chia kiểu Soroban: số bị chia sát bên phải, thương bên trái
    private static final int ONES = COLUMNS - 1;
    private static final int TENS = ONES - 1;
    private static final int HUNDREDS = TENS - 1;
    static final long KEEP = -1; // bước bắt đầu từ số mà bước trước để lại

    // Người nói
    static final int SOC = 0;
    static final int NHIM = 1;
    static final int NHIM_ASK = 2; // Nhím thắc mắc (ảnh nhim_thac_mac)
    // Vẻ mặt sau khi nói xong
    static final int MOOD_NORMAL = 0;
    static final int MOOD_HAPPY = 1;
    static final int MOOD_WINK = 2;

    // Chỗ trên bàn tính mà chú thích chỉ tới: {loại, cột từ, cột tới, hạt từ, hạt tới}
    static final int MARK_BEAM = 0;   // thanh ngang
    static final int MARK_UPPER = 1;  // hạt trên của cột
    static final int MARK_LOWER = 2;  // các hạt dưới k1..k2 của cột (0 = sát thanh ngang)
    static final int MARK_COLUMNS = 3; // từng cột from..to
    static final int MARK_DOTS = 4;   // chấm định vị của cột (cột -1 = mọi chấm)
    static final int MARK_ORDER = 5;  // cột kế tiếp cần gảy để ra số đích, từ trái sang phải
    static final int MARK_FRAME = 6;  // cả khung bàn tính

    static int[] frame() {
        return new int[]{MARK_FRAME, -1, -1, 0, 0};
    }

    static int[] beam() {
        return new int[]{MARK_BEAM, -1, -1, 0, 0};
    }

    static int[] upper(int column) {
        return new int[]{MARK_UPPER, column, column, 0, 0};
    }

    static int[] lower(int column, int from, int to) {
        return new int[]{MARK_LOWER, column, column, from, to};
    }

    static int[] cols(int from, int to) {
        return new int[]{MARK_COLUMNS, from, to, 0, 0};
    }

    static int[] dot(int column) {
        return new int[]{MARK_DOTS, column, column, 0, 0};
    }

    static int[] order() {
        return new int[]{MARK_ORDER, -1, -1, 0, 0};
    }

    // Hạt nên chạm để gảy một lần là xong (hạt trên trước, rồi hạt dưới): {1 = hạt trên / 0 = hạt dưới, hạt thứ,
    // 1 = đẩy lên / -1 = gạt xuống}; null nếu cột đã đúng. Hạt dưới: đẩy lên thì chạm hạt xa nhất cần lên,
    // gạt xuống thì chạm hạt gần thanh ngang nhất cần xuống (chạm hạt dưới kéo theo các hạt cùng phía)
    static int[] tapTarget(int digit, int target) {
        if ((digit >= 5) != (target >= 5)) return new int[]{1, 0, target >= 5 ? -1 : 1};
        int from = digit % 5, to = target % 5;
        if (from == to) return null;
        return to > from ? new int[]{0, to - 1, 1} : new int[]{0, to, -1};
    }

    // Cột kế tiếp cần gảy (từ trái sang phải) để bàn tính thành target; -1 = đã đúng. Xét cả các cột bên trái chữ số
    // đầu của số đích (ở đó số đích là 0): cột đang trống thì khớp sẵn nên bỏ qua, còn cột có hạt (bài Trừ: 15 → 5,
    // cột chục phải về 0) thì phải gảy
    static int nextColumn(AbacusView abacus, long target) {
        int columns = abacus.getColumns();
        String digits = String.valueOf(target);
        if (target < 0 || digits.length() > columns) return -1;
        for (int c = 0; c < columns; c++) {
            if (abacus.getDigit(c) != targetDigit(target, columns, c)) return c;
        }
        return -1;
    }

    // Chữ số của target ở cột c (bàn tính columns cột, cột cuối là hàng đơn vị)
    static int targetDigit(long target, int columns, int c) {
        long value = target;
        for (int i = columns - 1; i > c; i--) value /= 10;
        return (int) (value % 10);
    }

    private GuideLessons() {
    }

    static final class Step {
        final int text;
        String arg;               // != null: text là câu mẫu có %s (bước lặp lại ở phần tự làm), điền chuỗi này vào
        long start = KEEP;        // số bàn tính hiện khi vào bước
        long target = -1;         // >= 0: người dùng phải gảy ra số này
        String equation;          // dòng số lớn phía trên bàn tính (= 14, 4 + 3…)
        int[] paint = new int[0]; // tô màu chữ trong dòng số lớn: từng cặp (vị trí ký tự, màu)
        String calc;              // phép tính con hiện trong ô dưới bàn tính (bài Chia: 7 ÷ 3 = 2…)
        boolean calcLeft;         // ô phép tính con nằm bên trái (nâu: nhân rồi trừ), không thì bên phải (đỏ: ước thương)
        boolean calcCenter;       // bài Cộng, Trừ: ô ở giữa, các số +… tô đỏ, −… tô nâu
        boolean calcMirror;       // bài Chia: thương ở bên trái nên ô đỏ sang trái, ô nâu sang phải
        String finish;            // gảy đúng thì dòng số lớn đổi thành chuỗi này (21 + 13 = 34) và hạt tô vàng
        int input = -1;           // bài Chia: mũi tên nâu dưới cột đang chia (-1 = không vẽ)
        int output = -1;          // bài Chia: mũi tên đỏ dưới cột ghi thương
        String inputLabel;        // ô nhỏ trên mũi tên nâu (−6: bớt ở số bị chia)
        String outputLabel;       // ô nhỏ trên mũi tên đỏ (+2: thêm vào thương)
        int highlight = HIGHLIGHT_NONE;
        int column = -1;
        boolean mark;             // tô vàng hạt đang được tính
        int markFrom = -1;        // chỉ tô hạt các cột markFrom..markTo, -1 = mọi cột
        int markTo = -1;
        boolean markRed;          // tô đỏ thay vì vàng

        // Hội thoại
        int speaker = SOC;
        int mood = MOOD_NORMAL;
        boolean append;           // câu nối tiếp: hiện sau chữ của bước trước
        int columns = -1;         // > 0: số cột riêng của bước (bài Cơ bản mở đầu với 1 cột)
        boolean grow;             // vào bước thì bàn tính mọc dần từ 1 cột lên đủ số cột
        int hint;                 // != 0: bước gảy thử không nhắc ngay, người dùng đứng yên một lúc mới hiện gợi ý này
        boolean guided;           // bước gảy thử có dẫn dắt (xem guided())
        long via = -1;            // >= 0: bước dẫn dắt hai chặng: gảy về số này trước rồi mới tới số đích
        int viaText, targetText;  // dòng nhắc của từng chặng, hiện thêm dưới câu nói (ví dụ "(xóa về 0)", "(ghi số 8)")

        // Chú thích trên bàn tính
        boolean dim;
        final List<int[]> rings = new ArrayList<>();
        final List<int[]> pulses = new ArrayList<>();
        final List<int[]> pushes = new ArrayList<>(); // {cột, 1 = hạt trên / 0 = hạt dưới, hạt thứ, 1 = lên / -1 = xuống}
        int note;                 // != 0: nhãn chữ có mũi tên cong chỉ vào noteTarget
        int[] noteTarget;
        int headersFrom = -1;     // >= 0: ghi tên hàng (Đơn vị, Chục…) dưới các cột từ cột này tới cột cuối
        int section;              // != 0: bước mở đầu một đoạn của bài, tên đoạn hiện trong mục lục (nút ☰)

        // Bài Giới thiệu: hình minh hoạ thay chỗ bàn tính (GuideIllustrationView), bàn tính mờ (tính nhẩm),
        // bàn tính tự gảy lần lượt các số sau khi vào bước
        int picture = GuideIllustrationView.PICTURE_NONE;
        boolean pictureAnimate;   // vẽ dần hình khi vào bước
        boolean compareCounts;    // Suanpan – Soroban: ghi số hạt mỗi ngăn
        boolean compareShrink;    // Suanpan bớt hạt thừa thành 1 – 4
        String[] written;         // phép tính đặt dọc {số trên, dấu, số dưới, kết quả, chữ số nhớ}
        boolean writtenRead;      // thêm mũi tên đọc kết quả từ trái sang phải
        boolean writtenBlank;     // chỉ có đề, chưa tính
        boolean ghost;            // bàn tính mờ đi như bàn tính tưởng tượng trong đầu
        long[] play = new long[0];

        Step(int text) {
            this.text = text;
        }

        // Suanpan cạnh Soroban; counts: ghi số hạt; shrink: Suanpan bớt hạt thành Soroban (vẽ dần)
        Step compare(boolean counts, boolean shrink) {
            picture = GuideIllustrationView.PICTURE_COMPARE;
            compareCounts = counts;
            compareShrink = shrink;
            pictureAnimate = shrink;
            return this;
        }

        // Phép tính đặt dọc trên giấy, tính từ phải sang trái (animate: tính dần từng hàng)
        Step written(String top, String op, String bottom, String result, String carry, boolean animate) {
            picture = GuideIllustrationView.PICTURE_WRITTEN;
            written = new String[]{top, op, bottom, result, carry};
            pictureAnimate = animate;
            return this;
        }

        // Như written(), đã tính xong, thêm mũi tên đọc kết quả từ trái sang phải
        Step writtenRead(String top, String op, String bottom, String result, String carry) {
            written(top, op, bottom, result, carry, true);
            writtenRead = true;
            return this;
        }

        // Mũi tên xanh từ trái sang phải phía trên bàn tính
        Step leftToRight(boolean animate) {
            picture = GuideIllustrationView.PICTURE_LTR;
            pictureAnimate = animate;
            return this;
        }

        // Phép tính đặt dọc chưa tính: chưa có kết quả, chữ số nhớ, mũi tên
        Step noResult() {
            writtenBlank = true;
            pictureAnimate = false;
            return this;
        }

        Step ghost() {
            ghost = true;
            return this;
        }

        // Bài Cơ bản: hình hai ngón tay (ngón cái, ngón trỏ) và việc của từng ngón, thay chỗ bàn tính
        Step hands() {
            picture = GuideIllustrationView.PICTURE_HANDS;
            return this;
        }

        // Vào bước thì bàn tính tự gảy lần lượt các số này. Bước sau nên show() lại số muốn hiện
        Step play(long... values) {
            play = values;
            return this;
        }

        Step arg(String value) {
            arg = value;
            return this;
        }

        Step show(long value) {
            start = value;
            return this;
        }

        Step target(long value) {
            target = value;
            return this;
        }

        Step eq(String text) {
            equation = text;
            return this;
        }

        // Bài Chia, ước thương: phép tính chữ đỏ ở phía thương, ô "plus" (+2) trên mũi tên đỏ; tô đỏ hạt số đang chia
        // (cột fromColumn..toColumn, ví dụ 14 nằm ở hai cột) và các ký tự ở vị trí chars của dòng số lớn
        Step divide(String text, String plus, int fromColumn, int toColumn, int... chars) {
            calc = text;
            outputLabel = plus;
            calcLeft = false;
            mark = true;
            markFrom = fromColumn;
            markTo = toColumn;
            markRed = true;
            return paint(COLOR_ARROW_OUTPUT, chars);
        }

        // Bài Cộng, Trừ: cách tách số (+3 = +5 −2) ở ô giữa dưới bàn tính
        Step parts(String text) {
            calc = text;
            calcCenter = true;
            return this;
        }

        // Ô đỏ "+…" và mũi tên đỏ dưới cột đang thêm hạt
        Step plus(int column, String label) {
            output = column;
            outputLabel = label;
            return this;
        }

        // Ô nâu "−…" và mũi tên nâu dưới cột đang bớt hạt
        Step minus(int column, String label) {
            input = column;
            inputLabel = label;
            return this;
        }

        Step finish(String text) {
            finish = text;
            return this;
        }

        // Bài Nhân, tích riêng: chữ đỏ bên phải, ô "+08" trên mũi tên đỏ ở cột nhận chữ số cuối của tích riêng.
        // Số bị nhân không gảy lên bàn tính nên chỉ tô đỏ chữ số đang nhân ở dòng số lớn (vị trí chars)
        Step product(String text, String plus, int outputColumn, int... chars) {
            calc = text;
            calcLeft = false;
            output = outputColumn;
            outputLabel = plus;
            return paint(COLOR_ARROW_OUTPUT, chars);
        }

        // Tô vàng hạt các cột from..to (ví dụ kết quả ở bên phải vạch)
        Step markCols(int from, int to) {
            mark = true;
            markFrom = from;
            markTo = to;
            markRed = false;
            return this;
        }

        // Bài Chia, nhân lại để trừ: phép tính chữ nâu ở phía số bị chia, ô "minus" (−6) trên mũi tên nâu;
        // tô vàng hạt chữ số thương ở cột quotientColumn và các ký tự ở vị trí chars của dòng số lớn
        Step multiply(String text, String minus, int quotientColumn, int... chars) {
            calc = text;
            inputLabel = minus;
            calcLeft = true;
            mark = true;
            markFrom = quotientColumn;
            markTo = quotientColumn;
            markRed = false;
            return paint(COLOR_MARK, chars);
        }

        // Bài Chia (kiểu Soroban: số bị chia bên phải, thương bên trái): như divide() / multiply() nhưng ô đỏ
        // (ước thương) ở bên trái phía thương, ô nâu (nhân lại để bớt) ở bên phải phía số bị chia
        Step estimate(String text, String plus, int fromColumn, int toColumn, int... chars) {
            divide(text, plus, fromColumn, toColumn, chars);
            calcMirror = true;
            return this;
        }

        Step takeBack(String text, String minus, int quotientColumn, int... chars) {
            multiply(text, minus, quotientColumn, chars);
            calcMirror = true;
            return this;
        }

        private Step paint(int color, int... chars) {
            paint = new int[chars.length * 2];
            for (int i = 0; i < chars.length; i++) {
                paint[2 * i] = chars[i];
                paint[2 * i + 1] = color;
            }
            return this;
        }

        Step arrows(int input, int output) {
            this.input = input;
            this.output = output;
            return this;
        }

        Step hl(int kind, int column) {
            highlight = kind;
            this.column = column;
            return this;
        }

        Step mark() {
            mark = true;
            return this;
        }

        Step soc() {
            speaker = SOC;
            return this;
        }

        Step nhim() {
            speaker = NHIM;
            return this;
        }

        Step ask() {
            speaker = NHIM_ASK;
            return this;
        }

        Step happy() {
            mood = MOOD_HAPPY;
            return this;
        }

        Step wink() {
            mood = MOOD_WINK;
            return this;
        }

        Step cont() {
            append = true;
            return this;
        }

        Step cols(int count) {
            columns = count;
            return this;
        }

        Step grow() {
            grow = true;
            return this;
        }

        Step hint(int text) {
            hint = text;
            return this;
        }

        Step guided() {
            guided = true;
            return this;
        }

        Step via(long value) {
            via = value;
            return this;
        }

        Step stages(int viaLine, int targetLine) {
            viaText = viaLine;
            targetText = targetLine;
            return this;
        }

        Step dim() {
            dim = true;
            return this;
        }

        Step ring(int[] mark) {
            rings.add(mark);
            return this;
        }

        Step pulse(int[] mark) {
            pulses.add(mark);
            return this;
        }

        Step push(int column, boolean upper, int index, boolean up) {
            pushes.add(new int[]{column, upper ? 1 : 0, index, up ? 1 : -1});
            return this;
        }

        Step note(int text, int[] mark) {
            note = text;
            noteTarget = mark;
            return this;
        }

        // Bước mở đầu một đoạn trong mục lục (các bước sau thuộc đoạn này cho tới đoạn kế tiếp)
        Step sec(int title) {
            section = title;
            return this;
        }

        Step headers(int from) {
            headersFrom = from;
            return this;
        }

        boolean interactive() {
            return target >= 0;
        }
    }

    static final class Topic {
        final int title;
        final String symbol;
        final int description;
        final Step[] steps;
        int columns = COLUMNS;
        int divider = -1; // vạch nét đứt sau cột này (bài Chia), -1 = không có
        boolean dimIdle = true; // hạt không được tính vẽ mờ đi cho phép tính nổi bật (bài Cơ bản tắt: đang học hạt)
        boolean liveEquation;   // dòng số lớn luôn hiện "= số đang có trên bàn tính" (bài Cơ bản)

        Topic noDim() {
            dimIdle = false;
            return this;
        }

        Topic live() {
            liveEquation = true;
            return this;
        }

        Topic(int title, String symbol, int description, Step... steps) {
            this.title = title;
            this.symbol = symbol;
            this.description = description;
            this.steps = steps;
        }

        // Bàn tính không có vạch xanh, số cột tùy chọn (bài Nhân, Chia)
        Topic plain(int count) {
            columns = count;
            divider = -1;
            return this;
        }

        // Chỉ số các bước mở đầu đoạn (mục lục), theo thứ tự trong bài
        int[] sections() {
            int count = 0;
            for (Step step : steps) if (step.section != 0) count++;
            int[] out = new int[count];
            for (int i = 0, n = 0; i < steps.length; i++) if (steps[i].section != 0) out[n++] = i;
            return out;
        }

        // Có bước vẽ mũi tên thì cả bài chừa hàng mũi tên dưới bàn tính
        boolean hasArrows() {
            for (Step step : steps) {
                if (step.input >= 0 || step.output >= 0) return true;
            }
            return false;
        }

        // Có bước ghi phép tính con thì cả bài chừa chỗ cho ô phép tính dưới bàn tính
        boolean hasCalc() {
            for (Step step : steps) {
                if (step.calc != null) return true;
            }
            return false;
        }
    }

    private static Step s(int text) {
        return new Step(text);
    }

    static final Topic[] TOPICS = {
            // Kịch bản theo sheet "Kich_Ban_Gioi_Thieu" (Kich_Ban_Gioi_Thieu_Soroban_v2.xlsx): bài chỉ đọc, không gảy.
            // Hình minh hoạ thay chỗ bàn tính: Suanpan – Soroban, phép tính đặt dọc; mũi tên trái → phải trên bàn tính
            new Topic(R.string.guide_intro_title, "?", R.string.guide_intro_desc,
                    // Phần 1: mở đầu và nguồn gốc
                    s(R.string.guide_intro_1).sec(R.string.guide_sec_intro_origin).show(0).happy(),
                    s(R.string.guide_intro_2).ask(),
                    s(R.string.guide_intro_3).ask(),
                    s(R.string.guide_intro_4),
                    s(R.string.guide_intro_5).compare(false, false),
                    s(R.string.guide_intro_6).ask().compare(true, false),
                    s(R.string.guide_intro_7).ask().compare(true, false),
                    s(R.string.guide_intro_8).compare(true, true),
                    s(R.string.guide_intro_9),
                    s(R.string.guide_intro_10).ask(),
                    s(R.string.guide_intro_11).wink(),
                    s(R.string.guide_intro_12).nhim(),
                    s(R.string.guide_intro_13).nhim(),
                    s(R.string.guide_intro_14).nhim().wink(),
                    s(R.string.guide_intro_15).happy(),
                    // Mẹo đọc bàn tính trước khi so sánh: các bước sau đều đọc số trên bàn tính
                    s(R.string.guide_intro_key).show(38).eq("38").dim().ring(cols(TENS, ONES)),
                    // Phần 2: khác biệt 1 – chiều tính (ví dụ 38 + 25)
                    s(R.string.guide_intro_16).sec(R.string.guide_sec_intro_diff)
                            .written("38", "+", "25", "63", "1", true),
                    s(R.string.guide_intro_17).nhim().happy().written("38", "+", "25", "63", "1", false),
                    s(R.string.guide_intro_18).show(38).eq("38 + 25").leftToRight(true).play(58, 63),
                    s(R.string.guide_intro_19).ask().writtenRead("38", "+", "25", "63", "1"),
                    // Nghe đề từ hàng chục: vừa nghe vừa gảy
                    s(R.string.guide_intro_20).show(38).eq("38 + 25").leftToRight(true),
                    s(R.string.guide_intro_21).cont().show(38).eq("38 + 25").leftToRight(false).play(58),
                    s(R.string.guide_intro_22).nhim().happy().show(58).eq("38 + 25").leftToRight(false),
                    s(R.string.guide_intro_23).ask().show(58).eq("38 + 25").leftToRight(false).play(63),
                    s(R.string.guide_intro_24).happy().show(63).eq("38 + 25 = 63").leftToRight(false).mark(),
                    s(R.string.guide_intro_25).ask().show(63).eq("38 + 25 = 63"),
                    s(R.string.guide_intro_26).wink().show(63).eq("38 + 25 = 63"),
                    // Khác biệt 2 – cơ chế: nhớ số trung gian (lại 38 + 25 trên giấy); trên bàn tính hạt giữ số nhớ
                    s(R.string.guide_intro_27).written("38", "+", "25", "63", "1", false).noResult(),
                    s(R.string.guide_intro_28).nhim().written("38", "+", "25", "63", "1", true),
                    s(R.string.guide_intro_29).ask().written("38", "+", "25", "63", "1", false),
                    s(R.string.guide_intro_30).happy().written("38", "+", "25", "63", "1", false),
                    // Số nhớ đi đâu: gảy lại 38 + 25, khoanh cột chục; 58 + 5 = 58 + 10 − 5
                    s(R.string.guide_intro_31).ask().show(38).eq("38 + 25").play(58, 63)
                            .dim().ring(cols(TENS, TENS)),
                    s(R.string.guide_intro_32).happy().show(63).eq("38 + 25 = 63").parts("+5 = +10 −5")
                            .plus(TENS, "+10").minus(ONES, "−5"),
                    // Động tác tay cố định: 8 + 5 = 8 + 10 − 5
                    s(R.string.guide_intro_33).show(8).eq("8 + 5").parts("+5 = +10 −5")
                            .plus(TENS, "+10").minus(ONES, "−5").play(18, 13),
                    s(R.string.guide_intro_34).cont().show(13).eq("8 + 5 = 13").parts("+5 = +10 −5").mark(),
                    s(R.string.guide_intro_35).ask().show(13).eq("8 + 5 = 13").mark(),
                    s(R.string.guide_intro_36).nhim().happy().show(13).eq("8 + 5 = 13").mark(),
                    // Nhiều chữ số có khi dễ hơn: 13 + 31 gảy thẳng, 4 + 6 cột đơn vị hết hạt dưới
                    s(R.string.guide_intro_37).wink().show(13).eq("13 + 31").play(43, 44),
                    s(R.string.guide_intro_38).cont().show(4).eq("4 + 6").dim().ring(cols(ONES, ONES))
                            .pulse(lower(ONES, 0, 3)),
                    // Phần 3: Anzan và rèn não
                    s(R.string.guide_intro_39).sec(R.string.guide_sec_intro_anzan).ask().show(0),
                    s(R.string.guide_intro_40).ask(),
                    s(R.string.guide_intro_41).wink(),
                    s(R.string.guide_intro_42).happy().ghost(),
                    s(R.string.guide_intro_43).ghost().show(258).eq("258 + 1106 + 3426").play(1364, 4790),
                    s(R.string.guide_intro_44).show(0),
                    s(R.string.guide_intro_45).happy(),
                    s(R.string.guide_intro_46).nhim().wink(),
                    s(R.string.guide_intro_47).nhim().happy(),
                    s(R.string.guide_intro_48).happy()),
            // Bài Cơ bản viết lại có thuật ngữ (khung, thanh ngang, cột, hạt trên / dưới, gảy, xóa, ngón cái / trỏ,
            // cột và hàng, chấm đơn vị), Sóc dạy, Nhím hỏi. Phần đầu học trên 1 cột (cột 0), từ bước grow()
            // bàn tính mọc lên 4 cột (đơn vị là cột ONES)
            new Topic(R.string.guide_basic_title, "123", R.string.guide_basic_desc,
                    // Các bộ phận (bài này không chia đoạn nên không có nút mục lục ☰)
                    s(R.string.guide_basics_1).show(0).cols(1).happy(),
                    s(R.string.guide_basics_2).cols(1).ask(),
                    s(R.string.guide_basics_3).cols(1).ring(frame()),
                    s(R.string.guide_basics_4).cols(1).ring(beam()).note(R.string.guide_note_bar, beam()),
                    s(R.string.guide_basics_5).cols(1).ring(beam()).note(R.string.guide_note_bar, beam()),
                    s(R.string.guide_basics_6).cols(1).ask(),
                    s(R.string.guide_basics_7).cols(1).happy(),
                    s(R.string.guide_basics_8).cols(1).ring(cols(0, 0)),
                    // Hạt dưới: máy gảy mẫu ghi 3 rồi xóa về 0
                    s(R.string.guide_basics_9).cols(1).pulse(lower(0, 0, 3))
                            .note(R.string.guide_note_lower, lower(0, 0, 3)),
                    s(R.string.guide_basics_11).show(0).cols(1).pulse(lower(0, 0, 3)).play(3),
                    s(R.string.guide_basics_12).show(3).cols(1).play(0),
                    // Hạt trên: người dùng tự gảy 5, 7, rồi xóa và ghi 8
                    s(R.string.guide_basics_14).show(0).cols(1).pulse(upper(0))
                            .note(R.string.guide_note_upper, upper(0)),
                    s(R.string.guide_basics_15).cols(1).ask(),
                    s(R.string.guide_basics_16).cols(1),
                    s(R.string.guide_basics_17).cols(1).target(5).guided(),
                    s(R.string.guide_basics_18).cols(1).happy(),
                    s(R.string.guide_basics_19).cols(1).target(7).guided(),
                    s(R.string.guide_basics_20).cols(1).wink(),
                    s(R.string.guide_basics_21).cols(1).target(8).via(0).guided() // xoá về 0 rồi mới ghi 8
                            .stages(R.string.guide_basic_14_via, R.string.guide_basic_14_target),
                    s(R.string.guide_basics_22).cols(1).happy().mark(),
                    // Số lớn hơn: thêm cột; hàng; chấm đơn vị
                    s(R.string.guide_basics_30).cols(1).ask(),
                    s(R.string.guide_basics_31).show(0).grow(),
                    s(R.string.guide_basics_32).dim().ring(cols(ONES, ONES)).headers(ONES),
                    s(R.string.guide_basics_33).dim().ring(cols(TENS, ONES)).headers(TENS),
                    s(R.string.guide_basics_34).cont().dim().ring(cols(1, ONES)).headers(1),
                    s(R.string.guide_basics_35).cont().dim().ring(cols(0, ONES)).headers(0),
                    s(R.string.guide_basics_39).ask().dim().ring(dot(-1)),
                    s(R.string.guide_basics_40).happy().dim().ring(dot(-1)),
                    s(R.string.guide_basics_41).dim().ring(dot(-1)),
                    // Ghi số nhiều chữ số: máy gảy mẫu 14
                    s(R.string.guide_basics_42).show(0).headers(TENS),
                    s(R.string.guide_basics_43).cont().show(0).headers(TENS).dim().ring(cols(TENS, ONES)).play(10, 14),
                    // Thử thách cuối: tự gảy, không khoá hạt (chỉ khoanh cột kế tiếp)
                    s(R.string.guide_basics_44).show(0).headers(1),
                    s(R.string.guide_basics_45).cont().ring(order()).headers(1).target(258),
                    s(R.string.guide_basics_46).happy().mark(),
                    s(R.string.guide_basics_47).happy()).noDim().live(),
            new Topic(R.string.op_add, "+", R.string.guide_add_desc,
                    // Kịch bản theo sheet "2. Cộng": dòng trên giữ nguyên phép tính, gảy xong bước cuối của ví dụ
                    // mới hiện "= kết quả" (finish); cách tách số ở ô giữa dưới bàn tính, ô +… (đỏ) / −… (nâu)
                    // trên cột đang gảy. Các bước gảy ví dụ đều có dẫn dắt (chỉ hạt cần gảy nhấp nháy), câu 8 + 7 tự làm
                    s(R.string.guide_add_1).sec(R.string.guide_sec_add).show(0).happy(),
                    s(R.string.guide_add_2),
                    s(R.string.guide_add_3),
                    // Cộng trực tiếp 21 + 13
                    s(R.string.guide_add_4).eq("21 + 13"),
                    s(R.string.guide_add_5).cont().eq("21 + 13").ring(order()).play(20, 21),
                    s(R.string.guide_add_6).eq("21 + 13").parts("+13 = +10 +3"),
                    s(R.string.guide_add_7).cont().eq("21 + 13").parts("+13 = +10 +3").plus(TENS, "+10").play(31),
                    s(R.string.guide_add_8).eq("21 + 13").parts("+13 = +10 +3").plus(ONES, "+3")
                            .play(34).finish("21 + 13 = 34"),
                    s(R.string.guide_add_9).happy().mark().eq("21 + 13 = 34"),
                    s(R.string.guide_add_10).nhim().happy().mark().eq("21 + 13 = 34"),
                    // Người học tự làm 32 + 11 (có tay chỉ từng hạt)
                    s(R.string.guide_add_try_1).happy().show(0),
                    s(R.string.guide_add_try_2).eq("32 + 11"),
                    s(R.string.guide_add_try_3).cont().eq("32 + 11").ring(order()).target(32).guided(),
                    s(R.string.guide_add_try_4).eq("32 + 11").parts("+11 = +10 +1").plus(TENS, "+10")
                            .target(42).guided(),
                    s(R.string.guide_add_try_5).cont().eq("32 + 11").parts("+11 = +10 +1").plus(ONES, "+1")
                            .target(43).guided().finish("32 + 11 = 43"),
                    s(R.string.guide_add_try_6).happy().mark().eq("32 + 11 = 43"),
                    // Nhím: bàn tính về lại 21, khoanh cột chục và cột đơn vị (như bài Cơ bản), các hạt dưới còn
                    // trống nháy vàng. Không khoanh riêng từng nhóm hạt: hai cột sát nhau thì hai khung đè lên nhau
                    s(R.string.guide_add_11).sec(R.string.guide_sec_little).ask().show(21).eq("21 + 13").dim().ring(cols(TENS, ONES)).headers(TENS)
                            .pulse(lower(TENS, 2, 3)).pulse(lower(ONES, 1, 3)),
                    s(R.string.guide_add_12).ask().eq("21 + 13").dim().ring(cols(TENS, ONES)).headers(TENS)
                            .pulse(lower(TENS, 2, 3)).pulse(lower(ONES, 1, 3)),
                    // Bù 5 (Anh Bạn Nhỏ): 4 + 3 = 4 + 5 − 2
                    s(R.string.guide_add_13).wink().show(0).eq("4 + 3"),
                    s(R.string.guide_add_14).eq("4 + 3").target(4).guided(),
                    s(R.string.guide_add_15).eq("4 + 3").ring(lower(ONES, 0, 3)),
                    s(R.string.guide_add_16).eq("4 + 3"),
                    // Giải thích cặp bạn nhỏ, bàn tính vẫn đang 4
                    s(R.string.guide_add_little_1).eq("4 + 3"),
                    s(R.string.guide_add_little_2).eq("4 + 3"),
                    s(R.string.guide_add_little_3).eq("4 + 3"),
                    s(R.string.guide_add_little_4).eq("4 + 3"),
                    s(R.string.guide_add_little_5).eq("4 + 3"),
                    s(R.string.guide_add_little_6).eq("4 + 3").dim().ring(upper(ONES)),
                    s(R.string.guide_add_17).eq("4 + 3").parts("+3 = +5 −2").plus(ONES, "+5").play(9),
                    s(R.string.guide_add_18).cont().eq("4 + 3").parts("+3 = +5 −2").minus(ONES, "−2")
                            .play(7).finish("4 + 3 = 7"),
                    // Thêm một ví dụ bù 5: 3 + 4 = 3 + 5 − 1
                    s(R.string.guide_add_19).show(0).eq("3 + 4"),
                    s(R.string.guide_add_20).eq("3 + 4").target(3).guided(),
                    s(R.string.guide_add_21).eq("3 + 4").plus(ONES, "+5").target(8).guided(),
                    s(R.string.guide_add_22).happy().eq("3 + 4").parts("+4 = +5 −1"),
                    s(R.string.guide_add_23).cont().eq("3 + 4").parts("+4 = +5 −1").minus(ONES, "−1")
                            .target(7).guided().finish("3 + 4 = 7"),
                    s(R.string.guide_add_24).happy().mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_25).nhim().mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_26).sec(R.string.guide_sec_big).ask().mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_27).ask().mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_28).wink().mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_big_1).mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_big_2).mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_big_3).mark().eq("3 + 4 = 7"),
                    s(R.string.guide_add_big_4).mark().eq("3 + 4 = 7"),
                    // Bù 10 (Anh Bạn Lớn): 9 + 6 = 9 + 10 − 4
                    s(R.string.guide_add_29).show(9).eq("9 + 6"),
                    s(R.string.guide_add_30).cont().eq("9 + 6").plus(TENS, "+10").play(19),
                    s(R.string.guide_add_31).eq("9 + 6").parts("+6 = +10 −4"),
                    s(R.string.guide_add_33).eq("9 + 6").parts("+6 = +10 −4").minus(ONES, "−4")
                            .play(15).finish("9 + 6 = 15"),
                    s(R.string.guide_add_34).happy().mark().eq("9 + 6 = 15"),
                    // Tự làm: không khoá hạt
                    s(R.string.guide_add_35).show(8).target(15).eq("8 + 7").parts("+7 = +10 −3")
                            .plus(TENS, "+10").minus(ONES, "−3").finish("8 + 7 = 15"),
                    s(R.string.guide_add_36).happy().mark().eq("8 + 7 = 15")),
            new Topic(R.string.op_sub, "−", R.string.guide_sub_desc,
                    // Kịch bản theo sheet "3. Trừ", viết thành hội thoại Sóc – Nhím như bài Cộng: trừ là cộng làm
                    // ngược lại (gạt hạt ra xa thanh ngang). Ô −… (nâu) / +… (đỏ) trên cột đang gảy, cách tách số ở
                    // ô giữa; gảy xong bước cuối của ví dụ mới hiện "= kết quả" (finish). Hai câu tự làm (6 − 2,
                    // 12 − 4) không khoá hạt, không hiện cách tách số; đứng yên một lúc mới hiện gợi ý (hint)
                    s(R.string.guide_sub_1).sec(R.string.guide_sec_sub).show(0).happy(),
                    s(R.string.guide_sub_2),
                    s(R.string.guide_sub_3).ask(),
                    s(R.string.guide_sub_4).happy(),
                    // Trừ trực tiếp 36 − 15: máy gảy mẫu
                    s(R.string.guide_sub_5).eq("36 − 15"),
                    s(R.string.guide_sub_6).cont().eq("36 − 15").ring(order()).play(30, 36),
                    s(R.string.guide_sub_7).eq("36 − 15").parts("−15 = −10 −5"),
                    s(R.string.guide_sub_8).cont().eq("36 − 15").parts("−15 = −10 −5").minus(TENS, "−10").play(26),
                    s(R.string.guide_sub_9).eq("36 − 15").parts("−15 = −10 −5").minus(ONES, "−5")
                            .play(21).finish("36 − 15 = 21"),
                    s(R.string.guide_sub_10).happy().mark().eq("36 − 15 = 21"),
                    s(R.string.guide_sub_11).nhim().happy().mark().eq("36 − 15 = 21"),
                    s(R.string.guide_sub_12).sec(R.string.guide_sec_little).ask().mark().eq("36 − 15 = 21"),
                    // Bù 5 (Anh Bạn Nhỏ): 7 − 3 = 7 − 5 + 2
                    s(R.string.guide_sub_13).wink().show(0).eq("7 − 3"),
                    s(R.string.guide_sub_14).eq("7 − 3").target(7).guided(),
                    s(R.string.guide_sub_15).eq("7 − 3").dim().ring(lower(ONES, 0, 1)),
                    s(R.string.guide_sub_16).eq("7 − 3"),
                    // Nhắc lại cặp bạn nhỏ, bàn tính vẫn đang 7
                    s(R.string.guide_sub_little_1).eq("7 − 3"),
                    s(R.string.guide_sub_little_2).eq("7 − 3"),
                    s(R.string.guide_sub_little_3).eq("7 − 3"),
                    s(R.string.guide_sub_little_4).eq("7 − 3"),
                    s(R.string.guide_sub_little_5).eq("7 − 3"),
                    s(R.string.guide_sub_little_6).eq("7 − 3"),
                    s(R.string.guide_sub_little_7).eq("7 − 3").dim().ring(upper(ONES)),
                    s(R.string.guide_sub_17).eq("7 − 3").parts("−3 = −5 +2").minus(ONES, "−5").play(2),
                    s(R.string.guide_sub_18).cont().eq("7 − 3").parts("−3 = −5 +2").plus(ONES, "+2")
                            .play(4).finish("7 − 3 = 4"),
                    s(R.string.guide_sub_19).happy().mark().eq("7 − 3 = 4"),
                    s(R.string.guide_sub_20).nhim().happy().mark().eq("7 − 3 = 4"),
                    // Tự làm bù 5: 6 − 2 = 6 − 5 + 3
                    s(R.string.guide_sub_21).show(6).target(4).eq("6 − 2").hint(R.string.guide_sub_hint_5)
                            .finish("6 − 2 = 4"),
                    s(R.string.guide_sub_22).happy().mark().eq("6 − 2 = 4"),
                    // Bù 10 (Anh Bạn Lớn): 157 − 71; cột chục 5 − 7 = 5 − 10 + 3 (−70 = −100 + 30), cột đơn vị bớt thẳng
                    s(R.string.guide_sub_23).sec(R.string.guide_sec_big).ask().show(157).eq("157 − 71").dim().ring(cols(TENS, TENS)),
                    s(R.string.guide_sub_24).wink().eq("157 − 71").dim().ring(cols(HUNDREDS, HUNDREDS)),
                    s(R.string.guide_sub_big_1).eq("157 − 71"),
                    s(R.string.guide_sub_big_2).eq("157 − 71"),
                    s(R.string.guide_sub_big_3).eq("157 − 71"),
                    s(R.string.guide_sub_big_4).eq("157 − 71"),
                    s(R.string.guide_sub_big_5).eq("157 − 71"),
                    s(R.string.guide_sub_big_6).eq("157 − 71"),
                    s(R.string.guide_sub_big_7).eq("157 − 71"),
                    s(R.string.guide_sub_big_8).eq("157 − 71").dim().ring(cols(HUNDREDS, HUNDREDS)),
                    s(R.string.guide_sub_big_9).eq("157 − 71").parts("−71 = −70 −1").dim().ring(cols(TENS, TENS)),
                    s(R.string.guide_sub_25).eq("157 − 71").parts("−70 = −100 +30").minus(HUNDREDS, "−100").play(57),
                    s(R.string.guide_sub_26).cont().eq("157 − 71").parts("−70 = −100 +30").plus(TENS, "+30").play(87),
                    s(R.string.guide_sub_27).eq("157 − 71").parts("−71 = −70 −1").minus(ONES, "−1")
                            .play(86).finish("157 − 71 = 86"),
                    s(R.string.guide_sub_28).happy().mark().eq("157 − 71 = 86"),
                    s(R.string.guide_sub_more).happy().show(12).eq("12 − 4"),
                    // Tự làm bù 10: 12 − 4 = 12 − 10 + 6
                    s(R.string.guide_sub_29).show(12).target(8).eq("12 − 4").hint(R.string.guide_sub_hint_10)
                            .finish("12 − 4 = 8"),
                    s(R.string.guide_sub_30).nhim().happy().mark().eq("12 − 4 = 8"),
                    s(R.string.guide_sub_yes).happy().mark().eq("12 − 4 = 8"),
                    s(R.string.guide_sub_31).happy().mark().eq("12 − 4 = 8")),
            new Topic(R.string.op_mul, "×", R.string.guide_mul_desc,
                    // Kịch bản theo sheet "4. Nhân", hội thoại Sóc – Nhím như bài Cộng, Trừ. Bàn tính 5 cột (0..4),
                    // chỉ gảy tích. Tổng 3 chữ số nên tích bắt đầu ở cột thứ 3 từ phải (cột 2). "Khung 2 ô" = khoanh
                    // sáng hai cột liền nhau: ô trái nhận chữ số hàng chục, ô phải chữ số hàng đơn vị của tích riêng;
                    // lượt đầu ở cột 2–3, lượt sau khung trượt sang cột 3–4. Mũi tên đỏ (+12…) dưới ô phải.
                    // Vị trí ký tự trong "34 × 4", "23 × 4": chữ số đầu = 0, chữ số sau = 1, số nhân = 5.
                    // Câu tự làm 42 × 3 không khoá hạt, không hiện phép tính con; đứng yên mới hiện gợi ý (hint)
                    s(R.string.guide_mul_1).sec(R.string.guide_sec_mul).show(0).happy(),
                    s(R.string.guide_mul_2).nhim().happy(),
                    s(R.string.guide_mul_3).wink(),
                    s(R.string.guide_mul_4).ask(),
                    // 34 × 4 = 136: 3 × 4 = 12 ở cột 2–3 (120), 4 × 4 = 16 ở cột 3–4 (136)
                    s(R.string.guide_mul_5).eq("34 × 4"),
                    s(R.string.guide_mul_6).cont().eq("34 × 4").dim().ring(cols(2, 2)),
                    s(R.string.guide_mul_7).eq("34 × 4").dim().ring(cols(2, 3)),
                    s(R.string.guide_mul_8).eq("34 × 4").dim().ring(cols(2, 3))
                            .product("3 × 4 = 12", "+12", 3, 0, 5).target(120).guided(),
                    s(R.string.guide_mul_9).eq("34 × 4").dim().ring(cols(3, 4)),
                    s(R.string.guide_mul_10).cont().eq("34 × 4").dim().ring(cols(3, 4))
                            .product("4 × 4 = 16", "+16", 4, 1, 5).target(136).guided().finish("34 × 4 = 136"),
                    s(R.string.guide_mul_11).happy().markCols(2, 4).eq("34 × 4 = 136"),
                    s(R.string.guide_mul_12).nhim().happy().markCols(2, 4).eq("34 × 4 = 136"),
                    s(R.string.guide_mul_13).sec(R.string.guide_sec_mul_zero).ask().markCols(2, 4).eq("34 × 4 = 136"),
                    // 23 × 4 = 92: tích nhỏ hơn 10 thêm số 0 đứng trước (08 ở cột 2–3), rồi 12 ở cột 3–4
                    s(R.string.guide_mul_14).wink().show(0).eq("23 × 4"),
                    s(R.string.guide_mul_15).eq("23 × 4").dim().ring(cols(2, 3)).product("2 × 4 = 08", null, -1, 0, 5),
                    s(R.string.guide_mul_16).cont().eq("23 × 4").dim().ring(cols(2, 3))
                            .product("2 × 4 = 08", "+08", 3, 0, 5).target(80).guided(),
                    s(R.string.guide_mul_17).eq("23 × 4").dim().ring(cols(3, 4))
                            .product("3 × 4 = 12", "+12", 4, 1, 5).target(92).guided().finish("23 × 4 = 92"),
                    s(R.string.guide_mul_18).happy().markCols(2, 4).eq("23 × 4 = 92"),
                    s(R.string.guide_mul_19).nhim().happy().markCols(2, 4).eq("23 × 4 = 92"),
                    // Tự làm 42 × 3 = 126: 12 ở cột 2–3 (120), 06 ở cột 3–4 (126)
                    s(R.string.guide_mul_20).show(0).eq("42 × 3").dim().ring(cols(2, 3)).target(120)
                            .hint(R.string.guide_mul_hint_1),
                    s(R.string.guide_mul_21).eq("42 × 3").dim().ring(cols(3, 4)).target(126)
                            .hint(R.string.guide_mul_hint_2).finish("42 × 3 = 126"),
                    s(R.string.guide_mul_22).nhim().happy().markCols(2, 4).eq("42 × 3 = 126"),
                    s(R.string.guide_mul_23).happy().markCols(2, 4).eq("42 × 3 = 126"))
                    .plain(MUL_COLUMNS),
            new Topic(R.string.guide_mul2_title, "×12", R.string.guide_mul2_desc,
                    // Hội thoại Sóc – Nhím như bài Nhân: bàn tính 5 cột (0..4), chỉ gảy tích, khung 2 ô (khoanh sáng
                    // hai cột liền nhau) nhận từng tích nhỏ. Tổng 4 chữ số nên tích bắt đầu ở cột thứ 4 từ phải (cột 1).
                    // Lượt 1 (chữ số đầu của số thứ nhất): khung ở cột 1–2 rồi 2–3; lượt 2 lùi sang phải 1 cột: 2–3 rồi 3–4.
                    // 23 × 12: 02 (200), 04 (240), 03 (270, 4 + 3 nhờ bù 5), 06 (276).
                    // Vị trí ký tự trong "23 × 12": 2 = 0, 3 = 1, 1 = 5, 2 = 6.
                    // Tự làm 32 × 13 = 416: không khoá hạt, không hiện phép tính con; đứng yên mới hiện gợi ý (hint)
                    s(R.string.guide_mul2_1).show(0).happy(),
                    s(R.string.guide_mul2_2).ask(),
                    s(R.string.guide_mul2_3).wink(),
                    s(R.string.guide_mul2_4).eq("23 × 12"),
                    s(R.string.guide_mul2_5).cont().eq("23 × 12").dim().ring(cols(1, 1)),
                    s(R.string.guide_mul2_6).eq("23 × 12").dim().ring(cols(1, 2)),
                    s(R.string.guide_mul2_7).eq("23 × 12").dim().ring(cols(1, 2))
                            .product("2 × 1 = 02", "+02", 2, 0, 5).target(200).guided(),
                    s(R.string.guide_mul2_8).eq("23 × 12").dim().ring(cols(2, 3))
                            .product("2 × 2 = 04", "+04", 3, 0, 6).target(240).guided(),
                    s(R.string.guide_mul2_9).ask().eq("23 × 12").dim().ring(cols(1, 2)),
                    s(R.string.guide_mul2_10).wink().eq("23 × 12").dim().ring(cols(2, 3)),
                    s(R.string.guide_mul2_11).eq("23 × 12").dim().ring(cols(2, 3))
                            .product("3 × 1 = 03", "+03", 3, 1, 5).target(270).guided(),
                    s(R.string.guide_mul2_12).eq("23 × 12").dim().ring(cols(3, 4))
                            .product("3 × 2 = 06", "+06", 4, 1, 6).target(276).guided().finish("23 × 12 = 276"),
                    s(R.string.guide_mul2_13).happy().markCols(1, 4).eq("23 × 12 = 276"),
                    s(R.string.guide_mul2_14).nhim().happy().markCols(1, 4).eq("23 × 12 = 276"),
                    // Tự làm 32 × 13 = 416: 03 (300), 09 (390), 02 (410, 9 + 2 nhờ bù 10), 06 (416)
                    s(R.string.guide_mul2_15).show(0).eq("32 × 13").dim().ring(cols(1, 1)),
                    s(R.string.guide_mul2_add).arg("3 × 1").eq("32 × 13").dim().ring(cols(1, 2))
                            .target(300).hint(R.string.guide_mul2_hint_1),
                    s(R.string.guide_mul2_add).arg("3 × 3").eq("32 × 13").dim().ring(cols(2, 3))
                            .target(390).hint(R.string.guide_mul2_hint_2),
                    s(R.string.guide_mul2_add).arg("2 × 1").eq("32 × 13").dim().ring(cols(2, 3))
                            .target(410).hint(R.string.guide_mul2_hint_3),
                    s(R.string.guide_mul2_add).arg("2 × 3").eq("32 × 13").dim().ring(cols(3, 4))
                            .target(416).hint(R.string.guide_mul2_hint_4).finish("32 × 13 = 416"),
                    s(R.string.guide_mul2_16).nhim().happy().markCols(1, 4).eq("32 × 13 = 416"),
                    s(R.string.guide_mul2_17).happy().markCols(1, 4).eq("32 × 13 = 416"))
                    .plain(MUL_COLUMNS),
            new Topic(R.string.op_div, "÷", R.string.guide_div_desc,
                    // Chia kiểu Soroban kể bằng chuyện chia kẹo, hội thoại Sóc – Nhím. Bàn tính DIV_COLUMNS cột (0..4),
                    // không có vạch xanh: số bị chia gảy sát bên phải, thương ghi ở các cột bên trái.
                    // Một luật duy nhất: thương đặt lùi 2 cột về bên trái tính từ chữ số cuối của phần đang chia
                    // (phần đang chia = 1 chữ số nếu đủ chia, không thì lấy thêm chữ số sau) — mũi tên đỏ luôn cách
                    // mũi tên nâu đúng 2 cột. Thần chú mỗi lượt: Chia – Ghi (ô đỏ bên trái) rồi Nhân – Bớt (ô nâu
                    // bên phải). Đi từ dễ tới khó: 8 ÷ 4 (1 lượt), 84 ÷ 4 (2 lượt giống nhau), 156 ÷ 3 (lấy 2 chữ số).
                    // Vị trí ký tự: "8 ÷ 4": 8 = 0, 4 = 4; "84 ÷ 4": 8 = 0, 4 = 1, số chia = 5;
                    // "156 ÷ 3": 1 = 0, 5 = 1, 6 = 2, số chia = 6.
                    // Tự làm 741 ÷ 3 = 247 (thương cột 0–2): không khoá hạt, không mũi tên; đứng yên mới hiện gợi ý
                    s(R.string.guide_div_1).sec(R.string.guide_sec_div).show(0).happy().eq("8 ÷ 4"),
                    s(R.string.guide_div_2).nhim().happy().eq("8 ÷ 4"),
                    s(R.string.guide_div_3).wink().eq("8 ÷ 4"),
                    s(R.string.guide_div_4).eq("8 ÷ 4"),
                    // 8 ÷ 4 = 2: 8 ở cột 4, thương ở cột 2
                    s(R.string.guide_div_5).eq("8 ÷ 4").target(8).guided(),
                    s(R.string.guide_div_6).ask().eq("8 ÷ 4"),
                    s(R.string.guide_div_7).eq("8 ÷ 4").arrows(4, 2).dim().ring(cols(4, 4)).ring(cols(2, 2)),
                    s(R.string.guide_div_8).eq("8 ÷ 4").arrows(4, 2).target(208).guided()
                            .estimate("8 ÷ 4 = 2", "+2", 4, 4, 0, 4),
                    s(R.string.guide_div_9).eq("8 ÷ 4").arrows(4, 2).target(200).guided()
                            .takeBack("2 × 4 = 8", "−8", 2, 4).finish("8 ÷ 4 = 2"),
                    s(R.string.guide_div_10).happy().markCols(2, 2).eq("8 ÷ 4 = 2"),
                    s(R.string.guide_div_11).nhim().happy().markCols(2, 2).eq("8 ÷ 4 = 2"),
                    // 84 ÷ 4 = 21: 84 ở cột 3–4, thương cột 1–2
                    s(R.string.guide_div_12).show(0).eq("84 ÷ 4").target(84).guided(),
                    s(R.string.guide_div_13).eq("84 ÷ 4").arrows(3, 1).dim().ring(cols(3, 3)).ring(cols(1, 1)),
                    s(R.string.guide_div_8).eq("84 ÷ 4").arrows(3, 1).target(2_084).guided()
                            .estimate("8 ÷ 4 = 2", "+2", 3, 3, 0, 5),
                    s(R.string.guide_div_15).eq("84 ÷ 4").arrows(3, 1).target(2_004).guided()
                            .takeBack("2 × 4 = 8", "−8", 1, 5),
                    s(R.string.guide_div_16).ask().eq("84 ÷ 4").arrows(4, 2),
                    s(R.string.guide_div_17).happy().eq("84 ÷ 4").arrows(4, 2).dim().ring(cols(4, 4)).ring(cols(2, 2)),
                    s(R.string.guide_div_18).eq("84 ÷ 4").arrows(4, 2).target(2_104).guided()
                            .estimate("4 ÷ 4 = 1", "+1", 4, 4, 1, 5),
                    s(R.string.guide_div_19).eq("84 ÷ 4").arrows(4, 2).target(2_100).guided()
                            .takeBack("1 × 4 = 4", "−4", 2, 5).finish("84 ÷ 4 = 21"),
                    s(R.string.guide_div_20).happy().markCols(1, 2).eq("84 ÷ 4 = 21"),
                    // 156 ÷ 3 = 52: 156 ở cột 2–4; 1 < 3 nên lấy 15 (chữ số cuối ở cột 3), rồi 6 ở cột 4
                    s(R.string.guide_div_21).sec(R.string.guide_sec_div_more).ask().show(0).eq("156 ÷ 3"),
                    s(R.string.guide_div_22).wink().eq("156 ÷ 3").target(156).guided(),
                    s(R.string.guide_div_23).eq("156 ÷ 3").arrows(3, 1).dim().ring(cols(2, 3)).ring(cols(1, 1)),
                    s(R.string.guide_div_24).eq("156 ÷ 3").arrows(3, 1).target(5_156).guided()
                            .estimate("15 ÷ 3 = 5", "+5", 2, 3, 0, 1, 6),
                    s(R.string.guide_div_25).eq("156 ÷ 3").arrows(3, 1).target(5_006).guided()
                            .takeBack("5 × 3 = 15", "−15", 1, 6),
                    s(R.string.guide_div_26).nhim().happy().eq("156 ÷ 3").arrows(4, 2).dim()
                            .ring(cols(4, 4)).ring(cols(2, 2)),
                    s(R.string.guide_div_27).happy().eq("156 ÷ 3").arrows(4, 2).target(5_206).guided()
                            .estimate("6 ÷ 3 = 2", "+2", 4, 4, 2, 6),
                    s(R.string.guide_div_28).eq("156 ÷ 3").arrows(4, 2).target(5_200).guided()
                            .takeBack("2 × 3 = 6", "−6", 2, 6).finish("156 ÷ 3 = 52"),
                    s(R.string.guide_div_29).happy().markCols(1, 2).eq("156 ÷ 3 = 52"),
                    s(R.string.guide_div_30).wink().markCols(1, 2).eq("156 ÷ 3 = 52"),
                    // Tự làm 741 ÷ 3: 741 → 20741 → 20141 → 24141 → 24021 → 24721 → 24700
                    s(R.string.guide_div_31).show(0).eq("741 ÷ 3").target(741),
                    s(R.string.guide_div_est).arg("7 ÷ 3").eq("741 ÷ 3").target(20_741)
                            .hint(R.string.guide_div_hint_1),
                    s(R.string.guide_div_back).arg("2 × 3").eq("741 ÷ 3").target(20_141)
                            .hint(R.string.guide_div_hint_2),
                    s(R.string.guide_div_est).arg("14 ÷ 3").eq("741 ÷ 3").target(24_141)
                            .hint(R.string.guide_div_hint_3),
                    s(R.string.guide_div_back).arg("4 × 3").eq("741 ÷ 3").target(24_021)
                            .hint(R.string.guide_div_hint_4),
                    s(R.string.guide_div_est).arg("21 ÷ 3").eq("741 ÷ 3").target(24_721)
                            .hint(R.string.guide_div_hint_5),
                    s(R.string.guide_div_back).arg("7 × 3").eq("741 ÷ 3").target(24_700)
                            .hint(R.string.guide_div_hint_6).finish("741 ÷ 3 = 247"),
                    s(R.string.guide_div_32).nhim().happy().markCols(0, 2).eq("741 ÷ 3 = 247"),
                    s(R.string.guide_div_33).happy().markCols(0, 2).eq("741 ÷ 3 = 247"))
                    .plain(DIV_COLUMNS),
            new Topic(R.string.guide_div2_title, "÷23", R.string.guide_div2_desc,
                    // Chia 2 chữ số kiểu Soroban như bài Chia (DIV_COLUMNS cột, số bị chia sát bên phải, thương bên trái),
                    // kể bằng chuyện đóng hộp kẹo. Khác bài Chia 3 chỗ:
                    // 1) thương lùi 3 cột từ chữ số cuối của phần đang chia (phần đang chia = phần đầu nhỏ nhất ≥ số chia);
                    //    lý do để Nhím tự thấy sau lượt Nhân – Bớt đầu: khung đi 2 lượt là chạm chữ số cuối đó;
                    // 2) ước thương chỉ nhìn chữ số đầu của số chia (76 ÷ 32 → 7 ÷ 3) nên chỉ có thể ước dư;
                    // 3) Nhân – Bớt với từng chữ số của số chia bằng khung 2 ô (khoanh 2 cột): tích với chữ số đầu ở
                    //    2 cột ngay sát bên phải thương, tích với chữ số sau dịch sang phải 1 cột. Mũi tên nâu ở ô phải khung.
                    //    Không đủ để bớt thì trả thương: thương bớt 1, cộng trả chữ số đầu của số chia vào ô phải khung đầu.
                    // Vị trí ký tự trong "768 ÷ 32", "116 ÷ 29": 3 chữ số đầu = 0..2, số chia = 6, 7.
                    // 768 ÷ 32 = 24: 768 → 20768 → 20168 → 20128 → 24128 → 24008 → 24000
                    s(R.string.guide_div2_1).sec(R.string.guide_sec_div2).show(0).happy().eq("768 ÷ 32"),
                    s(R.string.guide_div2_2).ask().eq("768 ÷ 32"),
                    s(R.string.guide_div2_3).wink().eq("768 ÷ 32"),
                    s(R.string.guide_div2_4).eq("768 ÷ 32").target(768).guided(),
                    s(R.string.guide_div2_5).ask().eq("768 ÷ 32").dim().ring(cols(2, 2)),
                    s(R.string.guide_div2_6).eq("768 ÷ 32").dim().ring(cols(2, 3)),
                    s(R.string.guide_div2_7).eq("768 ÷ 32").arrows(3, 0).dim().ring(cols(3, 3)).ring(cols(0, 0)),
                    s(R.string.guide_div2_8).ask().eq("768 ÷ 32").arrows(3, 0),
                    s(R.string.guide_div2_9).eq("768 ÷ 32").arrows(3, 0)
                            .estimate("7 ÷ 3 = 2", null, 2, 2, 0, 6),
                    s(R.string.guide_div2_10).eq("768 ÷ 32").arrows(3, 0).target(20_768).guided()
                            .estimate("7 ÷ 3 = 2", "+2", 2, 2, 0, 6),
                    s(R.string.guide_div2_11).ask().eq("768 ÷ 32"),
                    s(R.string.guide_div2_12).eq("768 ÷ 32").dim().ring(cols(1, 2)),
                    s(R.string.guide_div2_13).eq("768 ÷ 32").arrows(2, -1).dim().ring(cols(1, 2)).target(20_168)
                            .guided().takeBack("2 × 3 = 06", "−06", 0, 6),
                    s(R.string.guide_div2_14).eq("768 ÷ 32").arrows(3, -1).dim().ring(cols(2, 3)).target(20_128)
                            .guided().takeBack("2 × 2 = 04", "−04", 0, 7),
                    // Nhím tự thấy lý do lùi 3 cột: khoanh từ cột thương tới chữ số 6
                    s(R.string.guide_div2_15).nhim().happy().eq("768 ÷ 32").dim().ring(cols(0, 3)),
                    s(R.string.guide_div2_16).happy().eq("768 ÷ 32").dim().ring(cols(0, 3)),
                    s(R.string.guide_div2_17).happy().eq("768 ÷ 32").dim().ring(cols(2, 3)),
                    s(R.string.guide_div2_18).nhim().happy().eq("768 ÷ 32").arrows(4, 1).dim()
                            .ring(cols(2, 4)).ring(cols(1, 1)),
                    s(R.string.guide_div2_19).happy().eq("768 ÷ 32").arrows(4, 1).target(24_128).guided()
                            .estimate("12 ÷ 3 = 4", "+4", 2, 3, 6),
                    s(R.string.guide_div2_20).eq("768 ÷ 32").arrows(3, -1).dim().ring(cols(2, 3)).target(24_008)
                            .guided().takeBack("4 × 3 = 12", "−12", 1, 6),
                    s(R.string.guide_div2_21).eq("768 ÷ 32").arrows(4, -1).dim().ring(cols(3, 4)).target(24_000)
                            .guided().takeBack("4 × 2 = 08", "−08", 1, 7).finish("768 ÷ 32 = 24"),
                    s(R.string.guide_div2_22).happy().markCols(0, 1).eq("768 ÷ 32 = 24"),
                    // 116 ÷ 29 = 4, trả thương: 116 → 5116 → 5016 → (không đủ bớt 45) → 4016 → 4036 → 4000
                    s(R.string.guide_div2_23).sec(R.string.guide_sec_div2_back).ask().markCols(0, 1).eq("768 ÷ 32 = 24"),
                    s(R.string.guide_div2_24).wink().show(0).eq("116 ÷ 29").target(116).guided(),
                    s(R.string.guide_div2_25).eq("116 ÷ 29").arrows(4, 1).dim().ring(cols(2, 4)).ring(cols(1, 1))
                            .estimate("11 ÷ 2 = 5", null, 2, 3, 0, 1, 6),
                    s(R.string.guide_div2_26).eq("116 ÷ 29").arrows(4, 1).target(5_116).guided()
                            .estimate("11 ÷ 2 = 5", "+5", 2, 3, 0, 1, 6),
                    s(R.string.guide_div2_27).eq("116 ÷ 29").arrows(3, -1).dim().ring(cols(2, 3)).target(5_016)
                            .guided().takeBack("5 × 2 = 10", "−10", 1, 6),
                    s(R.string.guide_div2_28).eq("116 ÷ 29").arrows(4, -1).dim().ring(cols(3, 4))
                            .takeBack("5 × 9 = 45", "−45", 1, 7),
                    s(R.string.guide_div2_29).ask().eq("116 ÷ 29").arrows(4, -1).dim().ring(cols(3, 4))
                            .takeBack("16 < 45", null, 1, 7),
                    s(R.string.guide_div2_30).eq("116 ÷ 29").arrows(-1, 1).dim().ring(cols(1, 1)).target(4_016)
                            .guided().estimate("5 → 4", "−1", 1, 1),
                    s(R.string.guide_div2_31).cont().eq("116 ÷ 29").arrows(3, -1).dim().ring(cols(2, 3))
                            .target(4_036).guided().takeBack("1 × 2 = 02", "+02", 1, 6),
                    s(R.string.guide_div2_32).eq("116 ÷ 29").arrows(4, -1).dim().ring(cols(3, 4)).target(4_000)
                            .guided().takeBack("4 × 9 = 36", "−36", 1, 7).finish("116 ÷ 29 = 4"),
                    s(R.string.guide_div2_33).happy().markCols(1, 1).eq("116 ÷ 29 = 4"),
                    s(R.string.guide_div2_34).wink().markCols(1, 1).eq("116 ÷ 29 = 4"),
                    // Tự làm 672 ÷ 21 = 32: 672 → 30672 → 30072 → 30042 → 32042 → 32002 → 32000.
                    // Không khoá hạt, không mũi tên, không khung; đứng yên mới hiện gợi ý
                    s(R.string.guide_div2_35).show(0).eq("672 ÷ 21").target(672),
                    s(R.string.guide_div_est).arg("67 ÷ 21").eq("672 ÷ 21").target(30_672)
                            .hint(R.string.guide_div2_hint_1),
                    s(R.string.guide_div_back).arg("3 × 2").eq("672 ÷ 21").target(30_072)
                            .hint(R.string.guide_div2_hint_2),
                    s(R.string.guide_div_back).arg("3 × 1").eq("672 ÷ 21").target(30_042)
                            .hint(R.string.guide_div2_hint_3),
                    s(R.string.guide_div_est).arg("42 ÷ 21").eq("672 ÷ 21").target(32_042)
                            .hint(R.string.guide_div2_hint_4),
                    s(R.string.guide_div_back).arg("2 × 2").eq("672 ÷ 21").target(32_002)
                            .hint(R.string.guide_div2_hint_5),
                    s(R.string.guide_div_back).arg("2 × 1").eq("672 ÷ 21").target(32_000)
                            .hint(R.string.guide_div2_hint_6).finish("672 ÷ 21 = 32"),
                    s(R.string.guide_div2_36).nhim().happy().markCols(0, 1).eq("672 ÷ 21 = 32"),
                    s(R.string.guide_div2_37).happy().markCols(0, 1).eq("672 ÷ 21 = 32"))
                    .plain(DIV_COLUMNS),
    };

    // Số bàn tính hiện khi vào từng bước: số ghi sẵn, hoặc số bước trước để lại (số đích nếu là bước gảy thử)
    static long[] startValues(Step[] steps) {
        long[] values = new long[steps.length];
        long previous = 0;
        for (int i = 0; i < steps.length; i++) {
            values[i] = steps[i].start != KEEP ? steps[i].start : previous;
            // bước máy gảy mẫu: bước sau bắt đầu từ số cuối máy gảy
            previous = steps[i].interactive() ? steps[i].target
                    : steps[i].play.length > 0 ? steps[i].play[steps[i].play.length - 1] : values[i];
        }
        return values;
    }
}

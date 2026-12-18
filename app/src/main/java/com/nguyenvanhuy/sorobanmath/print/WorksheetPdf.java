package com.nguyenvanhuy.sorobanmath.print;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.QuestionTexts;
import com.nguyenvanhuy.sorobanmath.question.LevelRamp;
import com.nguyenvanhuy.sorobanmath.question.Question;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.question.QuestionSetup;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

// Phiếu bài tập in ra giấy (PDF): sinh câu hỏi bằng các lớp trong question/ rồi vẽ lên PdfDocument.
// Kiểu viết hàng ngang: "12 + 34 = ____"; hàng dọc: đặt tính xếp chồng, gạch ngang, chừa chỗ ghi kết quả.
public class WorksheetPdf {

    // Tên phép toán, cấp độ, cỡ chữ: R.array.operator_names, R.array.level_names, R.array.print_size_names
    // Cấp độ 5: tùy chỉnh số chữ số
    public static final int LEVEL_CUSTOM = 5;
    public static final String[] PAPER_NAMES = {"A3", "A4", "A5", "B4", "B5", "Letter", "Legal"};
    // Kích thước khổ giấy đặt dọc, đơn vị point (1/72 inch)
    private static final int[][] PAPER_SIZES = {
            {842, 1191}, {595, 842}, {420, 595}, {709, 1001}, {499, 709}, {612, 792}, {612, 1008}};
    // Cỡ chữ câu hỏi (R.array.print_size_names): hệ số phóng to chữ và khoảng cách giữa các câu
    private static final float[] SIZE_SCALES = {0.85f, 1f, 1.25f, 1.5f};

    // Mỗi hàng nhiều nhất 5 câu cho thoáng; trang đáp án chữ nhỏ nên cho tới 10 cột
    private static final int MAX_PROBLEM_COLUMNS = 5;
    private static final int MAX_ANSWER_COLUMNS = 10;
    private static final float MARGIN = 36f;

    // Chữ in trên phiếu lấy theo ngôn ngữ của app
    private final Resources res;
    private final int operator;
    private final int level;
    private final int digit1;
    private final int digit2;
    // Tùy chỉnh Tính chuỗi: số lượng số của một câu
    private final int chainLength;
    // Tùy chỉnh: kỹ năng (QuestionMaker.SKILL_ALL = mọi kỹ năng); Tổng hợp: các phép được trộn
    private final int skill;
    private final int mixedOps;
    // Phép chia có dư: đáp án ghi "thương dư số dư"
    private final boolean withRemainder;
    // Đặt tính dọc
    private final boolean vertical;
    private final int count;
    private final boolean withAnswers;
    private final int pageW;
    private final int pageH;
    private final float scale;

    private final Paint titlePaint = paint(20f, true, Color.rgb(34, 34, 34));
    private final Paint textPaint = paint(11f, false, Color.rgb(34, 34, 34));
    private final Paint mutedPaint = paint(9f, false, Color.rgb(120, 120, 120));
    private final Paint answerPaint = paint(12f, true, Color.BLACK);
    // Chữ trong ô câu hỏi, phóng theo cỡ chữ đã chọn
    private final Paint labelPaint;
    private final Paint problemPaint;
    private final Paint numberPaint;
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<Problem> problems = new ArrayList<>();

    // Kích thước một ô câu hỏi (đã gồm khoảng cách giữa các ô), tính trong measure*()
    private float cellW;
    private float cellH;
    // Đặt tính hàng dọc: chiều cao mỗi dòng số, phần ghi số thứ tự, chỗ ghi kết quả, khoảng cách giữa các ô
    private final float rowH;
    private final float labelH;
    private final float answerSpace;
    private final float cellGap;

    public WorksheetPdf(Context context, int operator, int level, int digit1, int digit2, int skill, int mixedOps,
                        int chainLength, boolean withRemainder,
                        boolean vertical, boolean landscape,
                        int paper, int sizeIndex, int count, boolean withAnswers) {
        this.res = context.getResources();
        this.operator = operator;
        this.level = level;
        this.digit1 = digit1;
        this.digit2 = digit2;
        this.chainLength = QuestionMaker.chainLength(chainLength);
        this.skill = skill;
        this.mixedOps = mixedOps;
        this.withRemainder = withRemainder;
        this.vertical = vertical;
        this.count = count;
        this.withAnswers = withAnswers;
        int[] size = PAPER_SIZES[paper];
        this.pageW = landscape ? size[1] : size[0];
        this.pageH = landscape ? size[0] : size[1];

        scale = SIZE_SCALES[sizeIndex];
        labelPaint = paint(10f * scale, false, Color.rgb(120, 120, 120));
        problemPaint = paint(15f * scale, false, Color.BLACK);
        numberPaint = paint(17f * scale, false, Color.BLACK);
        rowH = 25f * scale;
        labelH = 16f * scale;
        answerSpace = 40f * scale;
        cellGap = 14f * scale;

        linePaint.setColor(Color.BLACK);
        linePaint.setStrokeWidth(1.2f);
        thinPaint.setColor(Color.BLACK);
        thinPaint.setStrokeWidth(0.7f);
        borderPaint.setColor(Color.rgb(190, 190, 190));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(0.8f);

        generateProblems();
    }

    public void writeTo(OutputStream out) throws IOException {
        PdfDocument doc = new PdfDocument();
        try {
            if (vertical) measureVertical(); else measureHorizontal();
            int problemCols = columns(cellW, MAX_PROBLEM_COLUMNS);
            float firstTop = MARGIN + headerHeight();

            int problemPages = pagesFor(count, problemCols, cellH, firstTop, MARGIN);
            float answerCellW = answerCellWidth();
            float answerCellH = 26f;
            int answerCols = columns(answerCellW, MAX_ANSWER_COLUMNS);
            float answerTop = MARGIN + 30f;
            int answerPages = withAnswers ? pagesFor(count, answerCols, answerCellH, answerTop, answerTop) : 0;
            int totalPages = problemPages + answerPages;

            int pageNo = 0;
            int index = 0;
            while (index < count) {
                PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(pageW, pageH, ++pageNo).create());
                Canvas c = page.getCanvas();
                float top = pageNo == 1 ? drawHeader(c) : MARGIN;
                int capacity = problemCols * rowsFit(top, cellH);
                float colW = contentWidth() / problemCols;
                for (int k = 0; k < capacity && index < count; k++, index++) {
                    float x = MARGIN + (k % problemCols) * colW;
                    float y = top + (k / problemCols) * cellH;
                    if (vertical) drawVerticalCell(c, index, x, y, colW);
                    else drawHorizontalCell(c, index, x, y, colW);
                }
                drawFooter(c, pageNo, totalPages);
                doc.finishPage(page);
            }

            if (withAnswers) {
                index = 0;
                while (index < count) {
                    PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(pageW, pageH, ++pageNo).create());
                    Canvas c = page.getCanvas();
                    titlePaint.setTextAlign(Paint.Align.CENTER);
                    titlePaint.setTextSize(16f);
                    c.drawText(res.getString(R.string.worksheet_answers), pageW / 2f, MARGIN + 16f, titlePaint);
                    int capacity = answerCols * rowsFit(answerTop, answerCellH);
                    int onPage = Math.min(capacity, count - index);
                    drawAnswerTable(c, index, onPage, answerCols, answerTop, answerCellH);
                    index += onPage;
                    drawFooter(c, pageNo, totalPages);
                    doc.finishPage(page);
                }
            }

            doc.writeTo(out);
        } finally {
            doc.close();
        }
    }

    // ---- Sinh câu hỏi ----

    private void generateProblems() {
        QuestionSetup setup = new QuestionSetup(operator, level, digit1, digit2, skill, mixedOps, chainLength);
        QuestionMaker maker = new QuestionMaker(new Random(), withRemainder);
        Set<String> usedQuestions = new HashSet<>();
        Set<String> usedAnswers = new HashSet<>();
        for (int i = 0; i < count; i++) {
            // Độ khó tăng dần như màn chơi (LevelRamp, LevelStages theo số thứ tự câu).
            // Không lặp câu, cố không trùng đáp án trong phiếu; cấu hình quá ít câu thì đành trùng
            Question q = maker.nextForSheet(setup, LevelRamp.progress(i, count), i, usedQuestions, usedAnswers);
            String[] signs = q.signs();
            for (int j = 1; j < signs.length; j++) signs[j] = symbol(signs[j]);
            String answer = q.remainder() > 0
                    ? res.getString(R.string.worksheet_answer_remainder, String.valueOf(q.answer()), String.valueOf(q.remainder()))
                    : String.valueOf(q.answer());
            problems.add(new Problem(q.numbers(), signs, answer));
        }
    }

    private static String symbol(String op) {
        switch (op) {
            case "-": return "−";
            case "x": return "×";
            case ":": return "÷";
            default: return op;
        }
    }

    // ---- Đo kích thước ô ----

    private void measureHorizontal() {
        float maxExpr = 0f;
        for (Problem p : problems) maxExpr = Math.max(maxExpr, problemPaint.measureText(p.inline()));
        cellW = Math.max(labelWidth() + maxExpr + 10f * scale + answerBlankWidth(), 120f * scale) + 36f * scale;
        cellH = 52f * scale;
    }

    private void measureVertical() {
        float maxNum = 0f;
        int rows = 0;
        for (Problem p : problems) {
            rows = Math.max(rows, p.numbers.length);
            for (String num : p.numbers) maxNum = Math.max(maxNum, numberPaint.measureText(num));
        }
        float blockW = signWidth() + maxNum;
        cellW = Math.max(blockW + 40f * scale, 90f * scale) + cellGap;
        cellH = 6f * scale + labelH + rows * rowH + 6f * scale + answerSpace + cellGap;
    }

    private float labelWidth() {
        return labelPaint.measureText("100.") + 8f * scale;
    }

    private float signWidth() {
        return numberPaint.measureText("×") + 8f * scale;
    }

    private int maxAnswerDigits() {
        int maxDigits = 1;
        for (Problem p : problems) maxDigits = Math.max(maxDigits, p.answer.length());
        return maxDigits;
    }

    private float answerBlankWidth() {
        return Math.max(56f * scale, maxAnswerDigits() * problemPaint.measureText("0") + 30f * scale);
    }

    private float answerCellWidth() {
        return mutedPaint.measureText("100)") + 6f + maxAnswerDigits() * answerPaint.measureText("0") + 24f;
    }

    // ---- Phân trang ----

    private float contentWidth() {
        return pageW - 2 * MARGIN;
    }

    private float contentBottom() {
        return pageH - MARGIN - 6f;
    }

    private int columns(float itemW, int maxCols) {
        return Math.max(1, Math.min(maxCols, (int) (contentWidth() / itemW)));
    }

    private int rowsFit(float top, float itemH) {
        return Math.max(1, (int) ((contentBottom() - top) / itemH));
    }

    private int pagesFor(int items, int cols, float itemH, float firstTop, float otherTop) {
        int first = cols * rowsFit(firstTop, itemH);
        if (items <= first) return 1;
        int other = cols * rowsFit(otherTop, itemH);
        return 1 + (items - first + other - 1) / other;
    }

    // ---- Vẽ ----

    private float headerHeight() {
        return 30f + 22f + 26f + 14f;
    }

    // "Sơ cấp (Bạn nhỏ)", "Tùy chỉnh (3 & 2 chữ số) · Bạn lớn": giáo viên nhìn phiếu là biết luyện kỹ năng gì
    private String levelText() {
        if (level != LEVEL_CUSTOM) {
            String name = res.getStringArray(R.array.level_names)[level - 1];
            String desc = QuestionTexts.levelDescription(res, operator, level);
            return desc == null ? name : name + " (" + desc + ")";
        }
        String text;
        if (operator == QuestionMaker.OP_CHAIN) {
            text = res.getString(R.string.worksheet_level_custom_chain, digit1) + " · "
                    + res.getQuantityString(R.plurals.chain_numbers, chainLength, chainLength);
        } else {
            text = res.getString(operator == QuestionMaker.OP_DIV ? R.string.worksheet_level_custom_div
                    : R.string.worksheet_level_custom, digit1, digit2);
        }
        // Kỹ năng không dùng được với số chữ số này thì QuestionMaker trộn mọi kỹ năng, nên không ghi
        if (operator != QuestionMaker.OP_ALL && QuestionMaker.skillValid(operator, skill, digit1, digit2)) {
            text += " · " + QuestionTexts.skillName(res, operator, skill);
        }
        return text;
    }

    // Tiêu đề trang đầu: tên phiếu, thông tin bài, các ô Họ tên / Ngày / Thời gian / Điểm. Trả về y bắt đầu lưới câu hỏi
    private float drawHeader(Canvas c) {
        float y = MARGIN;
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(20f);
        c.drawText(res.getString(R.string.worksheet_title), pageW / 2f, y + 20f, titlePaint);
        y += 30f;

        textPaint.setTextAlign(Paint.Align.CENTER);
        String info = res.getString(R.string.worksheet_info, QuestionTexts.operatorText(res, operator, mixedOps),
                levelText() + (withRemainder ? " · " + res.getString(R.string.print_remainder) : ""),
                res.getQuantityString(R.plurals.questions, count, count));
        // Dòng thông tin có thể dài (kỹ năng, Tùy chỉnh): giấy nhỏ thì thu chữ cho vừa trong lề
        float baseSize = textPaint.getTextSize();
        float maxWidth = pageW - 2 * MARGIN;
        float width = textPaint.measureText(info);
        if (width > maxWidth) textPaint.setTextSize(baseSize * maxWidth / width);
        c.drawText(info, pageW / 2f, y + 12f, textPaint);
        textPaint.setTextSize(baseSize);
        textPaint.setTextAlign(Paint.Align.LEFT);
        y += 22f;

        String[] fields = {res.getString(R.string.worksheet_name), res.getString(R.string.worksheet_date),
                res.getString(R.string.worksheet_time), res.getString(R.string.worksheet_score)};
        float[] widths = {0.4f, 0.2f, 0.2f, 0.2f};
        float x = MARGIN;
        float baseline = y + 14f;
        for (int i = 0; i < fields.length; i++) {
            float segW = contentWidth() * widths[i];
            c.drawText(fields[i], x, baseline, textPaint);
            float lineStart = x + textPaint.measureText(fields[i]) + 4f;
            c.drawLine(lineStart, baseline + 2f, x + segW - 10f, baseline + 2f, thinPaint);
            x += segW;
        }
        y += 26f;

        c.drawLine(MARGIN, y, pageW - MARGIN, y, thinPaint);
        return y + 14f;
    }

    // Hàng ngang: số thứ tự, phép tính, gạch ghi kết quả; cả cụm căn giữa trong cột
    private void drawHorizontalCell(Canvas c, int index, float x, float y, float colW) {
        Problem p = problems.get(index);
        String expr = p.inline();
        float exprW = problemPaint.measureText(expr);
        float usedW = labelWidth() + exprW + 10f * scale + answerBlankWidth();
        float left = x + Math.max(0f, (colW - usedW) / 2f);
        float baseline = y + cellH * 0.6f;

        c.drawText((index + 1) + ".", left, baseline, labelPaint);
        float exprX = left + labelWidth();
        c.drawText(expr, exprX, baseline, problemPaint);
        float blankX = exprX + exprW + 10f * scale;
        c.drawLine(blankX, baseline + 4f * scale, blankX + answerBlankWidth(), baseline + 4f * scale, thinPaint);
    }

    private void drawVerticalCell(Canvas c, int index, float x, float y, float colW) {
        Problem p = problems.get(index);
        RectF box = new RectF(x, y, x + colW - cellGap, y + cellH - cellGap);
        c.drawRoundRect(box, 6f, 6f, borderPaint);
        c.drawText((index + 1) + ".", box.left + 6f * scale, box.top + 13f * scale, labelPaint);

        float maxNum = 0f;
        for (String num : p.numbers) maxNum = Math.max(maxNum, numberPaint.measureText(num));
        float blockW = signWidth() + maxNum;
        float blockLeft = box.centerX() - blockW / 2f;
        float blockRight = blockLeft + blockW;

        float rowsTop = box.top + 6f * scale + labelH;
        for (int r = 0; r < p.numbers.length; r++) {
            float baseline = rowsTop + (r + 1) * rowH - 6f * scale;
            numberPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(p.signs[r], blockLeft, baseline, numberPaint);
            numberPaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(p.numbers[r], blockRight, baseline, numberPaint);
        }
        numberPaint.setTextAlign(Paint.Align.LEFT);
        float lineY = rowsTop + p.numbers.length * rowH + 2f * scale;
        c.drawLine(blockLeft, lineY, blockRight, lineY, linePaint);
    }

    // Trang đáp án dạng bảng: mỗi đáp án một ô có khung (số thứ tự nhỏ bên trái, đáp án đậm ở giữa),
    // ô trống ở hàng cuối vẫn kẻ khung cho bảng liền mạch, viền ngoài đậm hơn
    private void drawAnswerTable(Canvas c, int firstIndex, int items, int cols, float top, float rowH) {
        int rows = (items + cols - 1) / cols;
        float colW = contentWidth() / cols;
        float labelW = mutedPaint.measureText("100.") + 8f;
        answerPaint.setTextAlign(Paint.Align.CENTER);
        for (int k = 0; k < rows * cols; k++) {
            float x = MARGIN + (k % cols) * colW;
            float y = top + (k / cols) * rowH;
            c.drawRect(x, y, x + colW, y + rowH, borderPaint);
            if (k >= items) continue;
            int index = firstIndex + k;
            float baseline = y + rowH * 0.66f;
            c.drawText((index + 1) + ".", x + 5f, baseline, mutedPaint);
            c.drawText(problems.get(index).answer, x + labelW + (colW - labelW) / 2f, baseline, answerPaint);
        }
        answerPaint.setTextAlign(Paint.Align.LEFT);
        Paint frame = new Paint(linePaint);
        frame.setStyle(Paint.Style.STROKE);
        c.drawRect(MARGIN, top, MARGIN + cols * colW, top + rows * rowH, frame);
    }

    private void drawFooter(Canvas c, int pageNo, int totalPages) {
        mutedPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText(res.getString(R.string.worksheet_page, pageNo, totalPages), pageW / 2f, pageH - MARGIN / 2f, mutedPaint);
        mutedPaint.setTextAlign(Paint.Align.LEFT);
    }

    private static Paint paint(float size, boolean bold, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        return p;
    }

    private static class Problem {
        final String[] numbers;
        // signs[0] luôn rỗng; signs[i] là dấu đứng trước numbers[i]
        final String[] signs;
        // Đáp án như in ra: "126" hoặc "40 dư 3"
        final String answer;

        Problem(String[] numbers, String[] signs, String answer) {
            this.numbers = numbers;
            this.signs = signs;
            this.answer = answer;
        }

        String inline() {
            StringBuilder sb = new StringBuilder(numbers[0]);
            for (int i = 1; i < numbers.length; i++) {
                sb.append(' ').append(signs[i]).append(' ').append(numbers[i]);
            }
            return sb.append(" =").toString();
        }
    }
}

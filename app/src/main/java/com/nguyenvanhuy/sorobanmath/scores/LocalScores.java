package com.nguyenvanhuy.sorobanmath.scores;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.question.QuestionSetup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

// Mọi ván đã chơi của người chơi trên máy này, dùng cho ô "Kỷ lục của bạn" và biểu đồ.
// Chỉ lưu trên máy (không gửi lên mạng); xoá app thì mất.
public final class LocalScores extends SQLiteOpenHelper {

    private static final String DB_NAME = "local_scores.db";
    // 2: bỏ "_a1" / "_a2" (bàn tính / bàn phím số) ở cuối mã bảng, hai kiểu trả lời chung một bảng kỷ lục
    private static final int DB_VERSION = 2;

    private static final String TABLE = "games";
    private static final String BOARD_KEY = "board_key";
    private static final String SCORE = "score";
    private static final String TIME_MS = "time_ms";
    private static final String PLAYED_AT = "played_at";

    private static LocalScores instance;

    // Mã bảng kỷ lục: mỗi tổ hợp cài đặt (chế độ, phép, level, Tùy chỉnh) là một bảng riêng.
    // v2_m{playMode}[q{số câu}|t{số phút}]_op{operator}[k{các phép}]_lv{level}[_d{digit1}x{digit2}[_s{kỹ năng}][_n{số số hạng}]]
    //   n: Tính chuỗi Tùy chỉnh không phải 5 số
    //   k: Tổng hợp không đủ 4 phép, ví dụ "_op0k12" = chỉ cộng, trừ
    //   s: kỹ năng Tùy chỉnh (0 = tất cả); Tổng hợp luôn trộn mọi kỹ năng nên không có
    // "v2": level là kỹ năng soroban (bộ sinh đề sinhde). Bảng "m1_op1_lv1_a1" cũ (level theo số chữ số) đổi tên
    // để điểm cũ không lẫn với điểm theo luật mới.
    public static String boardKey(int playMode, Integer customType, QuestionSetup setup,
                                  Integer questionsTarget, Integer timeLimitSec) {
        int operator = setup.operator();
        int level = setup.level();
        StringBuilder sb = new StringBuilder("v2_m").append(playMode);
        if (playMode == 4) {
            if (customType != null && customType == 2 && timeLimitSec != null) {
                sb.append('t').append(timeLimitSec / 60);
            } else if (questionsTarget != null) {
                sb.append('q').append(questionsTarget);
            }
        }
        sb.append("_op").append(operator);
        if (operator == QuestionMaker.OP_ALL && setup.mixedOps() != QuestionMaker.ALL_MIXED_OPS) {
            sb.append('k');
            for (int op : QuestionMaker.MIXABLE_OPS) {
                if ((setup.mixedOps() & QuestionMaker.bit(op)) != 0) sb.append(op);
            }
        }
        sb.append("_lv").append(level);
        if (level == QuestionMaker.LEVEL_CUSTOM) {
            int[] digits = QuestionMaker.customDigits(setup);
            sb.append("_d").append(digits[0]).append('x').append(digits[1]);
            if (operator != QuestionMaker.OP_ALL) sb.append("_s").append(setup.skill());
            // Tính chuỗi dài khác 5 số là bảng riêng (bảng 5 số giữ tên cũ)
            int chainLength = QuestionMaker.chainLength(setup.chainLength());
            if (operator == QuestionMaker.OP_CHAIN && chainLength != QuestionMaker.CHAIN_LENGTH) {
                sb.append("_n").append(chainLength);
            }
        }
        return sb.toString();
    }

    public static final class Game {
        public final long score;
        public final long timeMs;
        public final Date playedAt;

        Game(long score, long timeMs, Date playedAt) {
            this.score = score;
            this.timeMs = timeMs;
            this.playedAt = playedAt;
        }
    }

    private LocalScores(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    private static synchronized LocalScores get(Context context) {
        if (instance == null) instance = new LocalScores(context.getApplicationContext());
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + BOARD_KEY + " TEXT NOT NULL, "
                + SCORE + " INTEGER NOT NULL, "
                + TIME_MS + " INTEGER NOT NULL, "
                + PLAYED_AT + " INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_games_board ON " + TABLE + " (" + BOARD_KEY + ", " + PLAYED_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Gộp kỷ lục bàn tính và bàn phím số: "v2_m1_op2_lv1_a1" và "..._a2" cùng thành "v2_m1_op2_lv1".
            // GLOB: * là chuỗi bất kỳ, [12] là chữ số 1 hoặc 2; substr bỏ 3 ký tự cuối "_a1" / "_a2"
            db.execSQL("UPDATE " + TABLE + " SET " + BOARD_KEY + " = substr(" + BOARD_KEY + ", 1, length("
                    + BOARD_KEY + ") - 3) WHERE " + BOARD_KEY + " GLOB '*_a[12]'");
        }
    }

    public static void add(Context context, String boardKey, int score, long timeMs) {
        ContentValues values = new ContentValues();
        values.put(BOARD_KEY, boardKey);
        values.put(SCORE, score);
        values.put(TIME_MS, timeMs);
        values.put(PLAYED_AT, System.currentTimeMillis());
        get(context).getWritableDatabase().insert(TABLE, null, values);
    }

    // Các ván tốt nhất, tốt nhất đứng đầu. minScore: bỏ qua ván thấp hơn (Tốc độ: ván chưa đủ số câu đúng).
    // speed: Tốc độ xếp theo thời gian; chế độ khác theo điểm, bằng điểm thì nhanh hơn đứng trên
    public static List<Game> best(Context context, String boardKey, boolean speed, int minScore, int limit) {
        String order = speed ? TIME_MS + " ASC" : SCORE + " DESC, " + TIME_MS + " ASC";
        return query(context, boardKey, minScore, order + ", " + PLAYED_AT + " ASC", limit);
    }

    // Các ván gần nhất, xếp từ cũ đến mới để vẽ biểu đồ
    public static List<Game> recent(Context context, String boardKey, int minScore, int limit) {
        List<Game> games = query(context, boardKey, minScore, PLAYED_AT + " DESC", limit);
        Collections.reverse(games);
        return games;
    }

    private static List<Game> query(Context context, String boardKey, int minScore, String orderBy, int limit) {
        List<Game> games = new ArrayList<>();
        try (Cursor c = get(context).getReadableDatabase().query(TABLE,
                new String[]{SCORE, TIME_MS, PLAYED_AT},
                BOARD_KEY + " = ? AND " + SCORE + " >= ?",
                new String[]{boardKey, String.valueOf(minScore)},
                null, null, orderBy, String.valueOf(limit))) {
            while (c.moveToNext()) {
                games.add(new Game(c.getLong(0), c.getLong(1), new Date(c.getLong(2))));
            }
        }
        return games;
    }
}

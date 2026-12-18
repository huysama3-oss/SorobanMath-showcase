package com.nguyenvanhuy.sorobanmath.common;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.settings.AppSettings;

// Âm thanh của app. Nạp sẵn một lần khi mở app (SoundPool nạp chậm, phát ngay thì mất tiếng) và giữ suốt đời app.
public final class AppSounds {

    private static Context app;
    private static SoundPool pool;
    private static int correct, wrong, click, bead, victory;
    // Tiếng đang phát, để tiếng mới cắt tiếng cũ cùng loại thay vì chồng lên nhau
    private static int answerStream, clickStream;

    private AppSounds() {
    }

    public static void init(Context context) {
        if (pool != null) return;
        pool = new SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        app = context.getApplicationContext();
        correct = pool.load(app, R.raw.sfx_correct, 1);
        wrong = pool.load(app, R.raw.sfx_wrong, 1);
        click = pool.load(app, R.raw.sfx_click, 1);
        bead = pool.load(app, R.raw.sfx_gay_hat, 1);
        victory = pool.load(app, R.raw.sfx_victory, 1);
    }

    // Nộp đáp án bằng phím Enter: tắt luôn tiếng click của chính phím đó để nghe rõ đúng/sai
    public static void playAnswer(boolean isCorrect) {
        if (!gameSoundOn()) return;
        pool.stop(clickStream);
        pool.stop(answerStream);
        answerStream = play(isCorrect ? correct : wrong);
    }

    public static void playClick() {
        if (!tapSoundOn()) return;
        pool.stop(clickStream);
        clickStream = play(click);
    }

    public static void playBead() {
        if (tapSoundOn()) play(bead);
    }

    // Flash Anzan: một tiếng gảy hạt mỗi lần một số hiện ra, giữ nhịp cho người nhẩm (theo cài đặt tiếng trong game)
    public static void playFlashTick() {
        if (gameSoundOn()) play(bead);
    }

    // Câu cuối vừa đúng thì tiếng đúng còn đang kêu: nhường cho tiếng hoàn thành
    public static void playVictory() {
        if (!gameSoundOn()) return;
        pool.stop(answerStream);
        play(victory);
    }

    private static boolean gameSoundOn() {
        return pool != null && AppSettings.isGameSound(app);
    }

    private static boolean tapSoundOn() {
        return pool != null && AppSettings.isTapSound(app);
    }

    private static int play(int sound) {
        return pool.play(sound, 1f, 1f, 1, 0, 1f);
    }
}

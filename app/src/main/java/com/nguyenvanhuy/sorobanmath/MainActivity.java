package com.nguyenvanhuy.sorobanmath;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.nguyenvanhuy.sorobanmath.common.AppSounds;
import com.nguyenvanhuy.sorobanmath.common.ClickSound;
import com.nguyenvanhuy.sorobanmath.home.HomeFragment;
import com.nguyenvanhuy.sorobanmath.settings.AppFormat;


public class MainActivity extends AppCompatActivity {

    private static final long SPLASH_MS = 1200, SPLASH_FADE_MS = 250;

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        ClickSound.onTouch(getWindow().getDecorView(), event);
        return super.dispatchTouchEvent(event);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Đọc kiểu format đã chọn trước khi các màn hình hiển thị
        AppFormat.load(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        AppSounds.init(this);
        keepScreensClearOfSystemBars();

        // Nếu app vừa mới mở lên (chưa có dữ liệu cũ)
        if (savedInstanceState == null) {
            // Màn hình chính là trang chủ (HomeFragment)
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
            showSplash();
        }
    }

    // Ảnh chào phủ kín màn hình một lúc rồi mờ dần; màn chính đã dựng sẵn phía dưới. Chạm vào ảnh để bỏ qua
    private void showSplash() {
        ImageView splash = new ImageView(this);
        splash.setImageResource(R.drawable.splash);
        splash.setScaleType(ImageView.ScaleType.CENTER_CROP);
        splash.setContentDescription(getString(R.string.app_name));
        Runnable hide = () -> {
            splash.setOnClickListener(null);
            splash.setClickable(false);
            splash.animate().alpha(0f).setDuration(SPLASH_FADE_MS)
                    .withEndAction(() -> ((ViewGroup) splash.getParent()).removeView(splash))
                    .start();
        };
        splash.setOnClickListener(v -> {
            splash.removeCallbacks(hide);
            hide.run();
        });
        addContentView(splash, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        // Tính giờ từ lúc ảnh sắp được vẽ: máy chậm mất nhiều thời gian dựng màn hình mà ảnh vẫn hiện đủ lâu
        splash.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                splash.getViewTreeObserver().removeOnPreDrawListener(this);
                splash.postDelayed(hide, SPLASH_MS);
                return true;
            }
        });
    }

    // Android 15+ luôn vẽ app tràn dưới thanh trạng thái (camera) và thanh điều hướng. Mỗi màn hình được đệm thêm
    // đúng bằng phần bị che: nền vẫn phủ kín, còn nút và nội dung lùi vào trong, không vướng camera hay vạch vuốt
    private void keepScreensClearOfSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f, @NonNull View v,
                                              @Nullable Bundle savedInstanceState) {
                if (f.getId() == R.id.fragment_container) applySystemBarPadding(v);
            }

            @Override
            public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                if (f.getId() == R.id.fragment_container && f.getView() != null) matchStatusBarIcons(f.getView());
            }
        }, false);
    }

    private static void applySystemBarPadding(View root) {
        int left = root.getPaddingLeft(), top = root.getPaddingTop();
        int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    // Biểu tượng trên thanh trạng thái (giờ, pin) màu tối trên nền sáng, màu sáng trên nền tối
    private void matchStatusBarIcons(View root) {
        Drawable background = root.getBackground();
        int color = background instanceof ColorDrawable ? ((ColorDrawable) background).getColor() : Color.WHITE;
        boolean light = ColorUtils.calculateLuminance(color) > 0.5;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), root);
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
    }
}

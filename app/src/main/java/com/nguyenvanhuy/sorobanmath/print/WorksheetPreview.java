package com.nguyenvanhuy.sorobanmath.print;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.pdf.PdfRenderer;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.common.SoundDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Màn xem trước phiếu bài tập: ghi PDF ra file tạm, dùng PdfRenderer vẽ từng trang thành ảnh để xem.
// "Tải xuống" trả về đúng phiếu đang xem (cùng bộ câu hỏi), "Đề khác" sinh lại bộ câu hỏi mới.
// Khi phóng to và dừng tay: vẽ lại riêng phần trang đang nhìn thấy từ PDF đúng độ phóng hiện tại
// rồi đè lên ảnh thường, nên chữ luôn nét mà chỉ tốn bộ nhớ cỡ một màn hình.
public class WorksheetPreview {

    // Giới hạn chiều rộng ảnh mỗi trang để nhiều trang không tốn quá nhiều bộ nhớ
    private static final int MAX_PAGE_WIDTH_PX = 1000;
    // Gần như chưa phóng thì ảnh thường đã đủ nét
    private static final float SHARPEN_MIN_SCALE = 1.05f;
    // Chờ ngón tay dừng một chút mới vẽ lại, tránh vẽ liên tục khi đang kéo/phóng
    private static final long SHARPEN_DELAY_MS = 150;

    private final Context context;
    private final Supplier<WorksheetPdf> factory;
    private final Dialog dialog;
    private final TextView tvTitle;
    private final ZoomLayout zoom;
    private final LinearLayout pagesLayout;
    private final FrameLayout sharpOverlay;
    private final View progress;
    private final View btnRegenerate;
    private final View btnDownload;
    private final float density;
    private final int pageWidth;
    private final File file;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    // Mọi thao tác với file tạm và PdfRenderer chạy tuần tự trên luồng này (PdfRenderer không dùng chung luồng được)
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    // Chỉ dùng trên luồng worker
    private ParcelFileDescriptor fd;
    private PdfRenderer renderer;

    // Phiếu đang hiện
    private WorksheetPdf current;
    // Kết quả vẽ về muộn mang số cũ thì bỏ qua. generation: tăng mỗi lần đổi đề (ảnh thường);
    // sharpenToken: tăng mỗi lần phóng / kéo / đổi đề / đóng (ảnh nét)
    private int generation = 0;
    private volatile int sharpenToken = 0;

    private final Runnable sharpenVisible = this::sharpenVisible;

    // Cửa sổ toàn màn hình vẽ cả dưới thanh trạng thái và thanh điều hướng (edge-to-edge, targetSdk 35+):
    // đẩy chữ tiêu đề xuống dưới thanh trạng thái, hàng nút lên trên thanh điều hướng; nền vẫn kéo ra sau hai thanh
    private void avoidSystemBars(View buttons) {
        int titleTop = tvTitle.getPaddingTop();
        int buttonsBottom = buttons.getPaddingBottom();
        // Gắn vào gốc của layout (cha của tiêu đề), không gắn vào DecorView để cửa sổ vẫn tự xử lý phần còn lại
        View root = (View) tvTitle.getParent();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            tvTitle.setPadding(tvTitle.getPaddingLeft(), titleTop + bars.top, tvTitle.getPaddingRight(), tvTitle.getPaddingBottom());
            buttons.setPadding(buttons.getPaddingLeft(), buttons.getPaddingTop(), buttons.getPaddingRight(),
                    buttonsBottom + bars.bottom);
            return insets;
        });
    }

    public static void show(Context context, Supplier<WorksheetPdf> factory, Consumer<WorksheetPdf> onDownload) {
        new WorksheetPreview(context, factory, onDownload);
    }

    private WorksheetPreview(Context context, Supplier<WorksheetPdf> factory, Consumer<WorksheetPdf> onDownload) {
        this.context = context;
        this.factory = factory;
        dialog = new SoundDialog(context, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        dialog.setContentView(R.layout.dialog_print_preview);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }

        tvTitle = dialog.findViewById(R.id.tv_preview_title);
        zoom = dialog.findViewById(R.id.zoom_preview);
        pagesLayout = dialog.findViewById(R.id.layout_preview_pages);
        sharpOverlay = dialog.findViewById(R.id.overlay_preview_sharp);
        progress = dialog.findViewById(R.id.progress_preview);
        btnRegenerate = dialog.findViewById(R.id.btn_preview_regenerate);
        btnDownload = dialog.findViewById(R.id.btn_preview_download);
        avoidSystemBars(dialog.findViewById(R.id.layout_preview_buttons));

        density = context.getResources().getDisplayMetrics().density;
        pageWidth = Math.min(context.getResources().getDisplayMetrics().widthPixels - (int) (24 * density),
                MAX_PAGE_WIDTH_PX);
        file = new File(context.getCacheDir(), "worksheet_preview.pdf");

        zoom.setOnTransformListener(this::onZoomChanged);
        dialog.findViewById(R.id.btn_preview_close).setOnClickListener(v -> dialog.dismiss());
        btnRegenerate.setOnClickListener(v -> render());
        btnDownload.setOnClickListener(v -> {
            dialog.dismiss();
            onDownload.accept(current);
        });
        dialog.setOnDismissListener(d -> {
            mainHandler.removeCallbacks(sharpenVisible);
            sharpenToken++;
            worker.execute(() -> {
                closeRenderer();
                file.delete();
            });
            worker.shutdown();
        });

        dialog.show();
        render();
    }

    // Sinh phiếu mới rồi vẽ toàn bộ các trang ở độ phân giải thường
    private void render() {
        int gen = ++generation;
        WorksheetPdf worksheet = factory.get();
        current = worksheet;
        clearSharp();
        pagesLayout.removeAllViews();
        progress.setVisibility(View.VISIBLE);
        // Đang vẽ thì chưa cho tải/đổi đề để không ghi cùng một phiếu ở hai luồng
        setEnabled(btnDownload, false);
        setEnabled(btnRegenerate, false);

        worker.execute(() -> {
            List<Bitmap> pages = openAndRenderPages(worksheet);
            mainHandler.post(() -> {
                if (gen != generation || !dialog.isShowing()) return;
                progress.setVisibility(View.GONE);
                setEnabled(btnRegenerate, true);
                if (pages == null) {
                    Toast.makeText(context, R.string.preview_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                setEnabled(btnDownload, true);
                tvTitle.setText(context.getResources().getQuantityString(
                        R.plurals.preview_title_pages, pages.size(), pages.size()));
                for (Bitmap page : pages) {
                    ImageView image = new ImageView(context);
                    image.setAdjustViewBounds(true);
                    image.setBackgroundColor(Color.WHITE);
                    image.setElevation(4 * density);
                    image.setImageBitmap(page);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = (int) (12 * density);
                    pagesLayout.addView(image, lp);
                }
                zoom.reset();
            });
        });
    }

    // Đang phóng/kéo: bỏ ảnh nét cũ (đã lệch chỗ), hẹn vẽ lại khi ngón tay dừng
    private void onZoomChanged() {
        clearSharp();
        if (zoom.getScale() > SHARPEN_MIN_SCALE) {
            mainHandler.postDelayed(sharpenVisible, SHARPEN_DELAY_MS);
        }
    }

    private void clearSharp() {
        sharpenToken++;
        mainHandler.removeCallbacks(sharpenVisible);
        sharpOverlay.removeAllViews();
    }

    // Phần một trang đang nằm trong khung nhìn: vị trí trên màn hình và cách đặt trang PDF vào đó
    private static class SharpJob {
        int pageIndex;
        Rect visible;     // vùng trên màn hình cần vẽ
        float pageLeft;   // góc trên trái của cả trang trên màn hình
        float pageTop;
        float pageScreenW;// chiều rộng cả trang trên màn hình (đã phóng)
        Bitmap result;
    }

    private void sharpenVisible() {
        if (!dialog.isShowing() || worker.isShutdown()) return;
        int token = sharpenToken;
        float scale = zoom.getScale();
        float ox = zoom.getContentX();
        float oy = zoom.getContentY();
        Rect viewport = new Rect(0, 0, zoom.getWidth(), zoom.getHeight());

        List<SharpJob> jobs = new ArrayList<>();
        for (int i = 0; i < pagesLayout.getChildCount(); i++) {
            View page = pagesLayout.getChildAt(i);
            float left = ox + page.getLeft() * scale;
            float top = oy + page.getTop() * scale;
            Rect onScreen = new Rect((int) Math.floor(left), (int) Math.floor(top),
                    (int) Math.ceil(left + page.getWidth() * scale), (int) Math.ceil(top + page.getHeight() * scale));
            if (!onScreen.intersect(viewport)) continue;
            SharpJob job = new SharpJob();
            job.pageIndex = i;
            job.visible = onScreen;
            job.pageLeft = left;
            job.pageTop = top;
            job.pageScreenW = page.getWidth() * scale;
            jobs.add(job);
        }
        if (jobs.isEmpty()) return;

        worker.execute(() -> {
            if (token != sharpenToken || renderer == null) return;
            try {
                for (SharpJob job : jobs) {
                    PdfRenderer.Page page = renderer.openPage(job.pageIndex);
                    float k = job.pageScreenW / page.getWidth();
                    Matrix matrix = new Matrix();
                    matrix.setScale(k, k);
                    matrix.postTranslate(job.pageLeft - job.visible.left, job.pageTop - job.visible.top);
                    Bitmap bitmap = Bitmap.createBitmap(job.visible.width(), job.visible.height(), Bitmap.Config.ARGB_8888);
                    bitmap.eraseColor(Color.WHITE);
                    page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    page.close();
                    job.result = bitmap;
                }
            } catch (RuntimeException e) {
                return; // không vẽ được thì vẫn còn ảnh thường
            }
            mainHandler.post(() -> {
                if (token != sharpenToken || !dialog.isShowing()) return;
                for (SharpJob job : jobs) {
                    ImageView image = new ImageView(context);
                    image.setImageBitmap(job.result);
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                            job.visible.width(), job.visible.height());
                    lp.leftMargin = job.visible.left;
                    lp.topMargin = job.visible.top;
                    sharpOverlay.addView(image, lp);
                }
            });
        });
    }

    private static void setEnabled(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.4f);
    }

    // (Luồng worker) Ghi phiếu ra file tạm, mở bằng PdfRenderer (giữ mở để vẽ nét khi phóng) và vẽ từng trang;
    // trả về null nếu lỗi
    private List<Bitmap> openAndRenderPages(WorksheetPdf worksheet) {
        closeRenderer();
        try {
            try (FileOutputStream out = new FileOutputStream(file)) {
                worksheet.writeTo(out);
            }
            fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(fd);
            List<Bitmap> pages = new ArrayList<>();
            for (int i = 0; i < renderer.getPageCount(); i++) {
                PdfRenderer.Page page = renderer.openPage(i);
                int height = pageWidth * page.getHeight() / page.getWidth();
                Bitmap bitmap = Bitmap.createBitmap(pageWidth, height, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                page.close();
                // PdfRenderer chỉ vẽ được vào ARGB_8888; chuyển sang RGB_565 cho nhẹ một nửa bộ nhớ
                Bitmap light = bitmap.copy(Bitmap.Config.RGB_565, false);
                bitmap.recycle();
                pages.add(light);
            }
            return pages;
        } catch (IOException | RuntimeException e) {
            closeRenderer();
            return null;
        }
    }

    // (Luồng worker)
    private void closeRenderer() {
        if (renderer != null) {
            renderer.close();
            renderer = null;
        }
        if (fd != null) {
            try {
                fd.close();
            } catch (IOException ignored) {
            }
            fd = null;
        }
    }
}

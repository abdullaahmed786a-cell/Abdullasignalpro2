package com.abdullah.signalpro;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.nio.ByteBuffer;

public class CaptureService extends Service {
    private MediaProjection projection;
    private ImageReader reader;
    private VirtualDisplay display;
    private WindowManager wm;
    private View panel;
    private TextView signalText;
    private Handler handler = new Handler(Looper.getMainLooper());
    private int lastSignal = 0;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(7, new Notification.Builder(this, "signal")
            .setContentTitle("Abdullah Signal Pro")
            .setContentText("Screen analysis চলছে")
            .setSmallIcon(android.R.drawable.ic_menu_view).build());
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        int resultCode = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED);
        Intent data = intent.getParcelableExtra("data");
        MediaProjectionManager mgr = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mgr.getMediaProjection(resultCode, data);
        if (projection == null) { stopSelf(); return START_NOT_STICKY; }
        showPanel();
        startCapture();
        return START_NOT_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel("signal", "Signal service", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    private void showPanel() {
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(18, 12, 18, 12);
        box.setBackgroundColor(0xEE202A38);
        TextView title = new TextView(this);
        title.setText("ABDULLAH SIGNAL PRO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(13);
        box.addView(title);
        signalText = new TextView(this);
        signalText.setText("WAIT\nচার্ট বিশ্লেষণ হচ্ছে...");
        signalText.setTextColor(Color.WHITE);
        signalText.setTextSize(18);
        signalText.setPadding(0, 8, 0, 0);
        box.addView(signalText);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = 20; p.y = 160;
        wm.addView(box, p);
        panel = box;
    }

    private void startCapture() {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        int density = m.densityDpi;
        reader = ImageReader.newInstance(m.widthPixels, m.heightPixels, PixelFormat.RGBA_8888, 2);
        display = projection.createVirtualDisplay("SignalCapture", m.widthPixels, m.heightPixels, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, handler);
        reader.setOnImageAvailableListener(r -> {
            Image image = null;
            try {
                image = r.acquireLatestImage();
                if (image != null) analyze(image);
            } catch (Exception ignored) {
            } finally {
                if (image != null) image.close();
            }
        }, handler);
    }

    // Experimental color balance only; it does not identify candles or predict price movement.
    private void analyze(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int w = image.getWidth(), h = image.getHeight();
        int green = 0, red = 0, sampled = 0;
        int yStart = h / 4, yEnd = (h * 3) / 4;
        int xStart = w / 5, xEnd = (w * 4) / 5;
        for (int y = yStart; y < yEnd; y += 12) {
            for (int x = xStart; x < xEnd; x += 12) {
                int index = y * rowStride + x * pixelStride;
                if (index + 2 >= buffer.limit()) continue;
                int rr = buffer.get(index) & 0xff;
                int gg = buffer.get(index + 1) & 0xff;
                int bb = buffer.get(index + 2) & 0xff;
                if (gg > rr * 1.25 && gg > bb * 1.15 && gg > 80) green++;
                if (rr > gg * 1.25 && rr > bb * 1.15 && rr > 80) red++;
                sampled++;
            }
        }
        final String result;
        if (sampled == 0 || Math.abs(green - red) < sampled * 0.015) result = "WAIT\nস্পষ্ট রঙের পার্থক্য নেই";
        else if (green > red) result = "GREEN বেশি\nBUY নয়—শুধু রঙের ইঙ্গিত";
        else result = "RED বেশি\nSELL নয়—শুধু রঙের ইঙ্গিত";
        handler.post(() -> { if (signalText != null) signalText.setText(result); });
    }

    @Override public void onDestroy() {
        if (reader != null) reader.close();
        if (display != null) display.release();
        if (projection != null) projection.stop();
        if (wm != null && panel != null) try { wm.removeView(panel); } catch (Exception ignored) {}
        super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent intent) { return null; }
}

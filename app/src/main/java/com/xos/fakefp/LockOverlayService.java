package com.xos.fakefp;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;

public class LockOverlayService extends Service {
    private WindowManager wm;
    private View circleView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable unlockTask;

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) showCircleIfLocked();
            else if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) hideCircle();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel("fp", "FakeFP", NotificationManager.IMPORTANCE_MIN);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        startForeground(1, new Notification.Builder(this, "fp").setContentTitle("FakeFP Active").build());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        setupCircleView();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screenReceiver, filter);
    }

    private void setupCircleView() {
        circleView = new View(this);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        ring.setStroke(6, Color.argb(110, 255, 255, 255));
        circleView.setBackground(ring);
        circleView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1.0f);
                unlockTask = this::unlockDevice;
                handler.postDelayed(unlockTask, 500);
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.6f);
                if (unlockTask != null) handler.removeCallbacks(unlockTask);
                return true;
            }
            return false;
        });
    }

    private void showCircleIfLocked() {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km.isKeyguardLocked() && !km.isDeviceSecure() && circleView.getParent() == null) {
            int size = (int) (75 * getResources().getDisplayMetrics().density);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.CENTER;
            params.y = (int) (130 * getResources().getDisplayMetrics().density);
            wm.addView(circleView, params);
        }
    }

    private void hideCircle() {
        if (circleView != null && circleView.getParent() != null) wm.removeView(circleView);
    }

    private void unlockDevice() {
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", "wm dismiss-keyguard"});
            hideCircle();
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() { unregisterReceiver(screenReceiver); hideCircle(); super.onDestroy(); }
    @Override
    public IBinder onBind(Intent intent) { return null; }
}

package com.altomedia.cineprompt;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.annotation.Nullable;

/**
 * Keeps the WebView process alive while a long AI generation is running and
 * publishes the completion notification even when the app is in the background.
 */
public class GenerationService extends Service {

    public static final String ACTION_START = "com.altomedia.cineprompt.action.START_GENERATION";
    public static final String ACTION_UPDATE = "com.altomedia.cineprompt.action.UPDATE_GENERATION";
    public static final String ACTION_FINISH = "com.altomedia.cineprompt.action.FINISH_GENERATION";
    public static final String ACTION_CANCEL = "com.altomedia.cineprompt.action.CANCEL_GENERATION";

    public static final String EXTRA_LABEL = "extra_label";
    public static final String EXTRA_SUCCESS = "extra_success";
    public static final String EXTRA_MESSAGE = "extra_message";

    private static final String CHANNEL_PROGRESS = "generation_progress";
    private static final String CHANNEL_DONE = "generation_done";
    private static final int NOTIFICATION_PROGRESS_ID = 4101;
    private static final int NOTIFICATION_DONE_ID = 4102;
    private static final long WAKE_LOCK_TIMEOUT_MS = 3L * 60L * 60L * 1000L;

    private static volatile boolean running;

    private PowerManager.WakeLock wakeLock;
    private String currentLabel = "";

    public static boolean isRunning() {
        return running;
    }

    public static void start(Context context, String label) {
        Intent intent = new Intent(context, GenerationService.class)
                .setAction(ACTION_START)
                .putExtra(EXTRA_LABEL, label == null ? "" : label);
        startServiceCompat(context, intent);
    }

    public static void update(Context context, String label) {
        if (!running) {
            return;
        }
        Intent intent = new Intent(context, GenerationService.class)
                .setAction(ACTION_UPDATE)
                .putExtra(EXTRA_LABEL, label == null ? "" : label);
        sendToRunningService(context, intent);
    }

    public static void finish(Context context, boolean success, String message) {
        if (!running) {
            postCompletion(context, success, message);
            return;
        }
        Intent intent = new Intent(context, GenerationService.class)
                .setAction(ACTION_FINISH)
                .putExtra(EXTRA_SUCCESS, success)
                .putExtra(EXTRA_MESSAGE, message == null ? "" : message);
        try {
            sendToRunningService(context, intent);
        } catch (RuntimeException e) {
            running = false;
            postCompletion(context, success, message);
        }
    }

    public static void cancel(Context context) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(NOTIFICATION_DONE_ID);
            manager.cancel(NOTIFICATION_PROGRESS_ID);
        }
        if (!running) {
            return;
        }
        Intent intent = new Intent(context, GenerationService.class).setAction(ACTION_CANCEL);
        try {
            sendToRunningService(context, intent);
        } catch (RuntimeException e) {
            running = false;
            try {
                context.stopService(new Intent(context, GenerationService.class));
            } catch (RuntimeException ignored) {
            }
        }
    }

    private static void startServiceCompat(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    private static void sendToRunningService(Context context, Intent intent) {
        try {
            context.startService(intent);
        } catch (RuntimeException e) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                throw e;
            }
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannels(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_NOT_STICKY;
        }
        String action = intent.getAction();
        if (ACTION_CANCEL.equals(action)) {
            releaseWakeLock();
            running = false;
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.cancel(NOTIFICATION_PROGRESS_ID);
            }
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_FINISH.equals(action)) {
            boolean success = intent.getBooleanExtra(EXTRA_SUCCESS, true);
            String message = intent.getStringExtra(EXTRA_MESSAGE);
            postCompletion(this, success, message);
            releaseWakeLock();
            running = false;
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(action) || ACTION_UPDATE.equals(action)) {
            String label = intent.getStringExtra(EXTRA_LABEL);
            if (label != null && !label.isEmpty()) {
                currentLabel = label;
            }
            running = true;
            acquireWakeLock();
            startForegroundCompat(buildProgressNotification());
        }
        return START_NOT_STICKY;
    }

    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_PROGRESS_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_PROGRESS_ID, notification);
        }
    }

    private Notification buildProgressNotification() {
        Notification.Builder builder = newNotificationBuilderInstance(CHANNEL_PROGRESS)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(getString(R.string.generation_running))
                .setContentText(currentLabel.isEmpty()
                        ? getString(R.string.generation_running_text)
                        : currentLabel)
                .setStyle(new Notification.BigTextStyle().bigText(
                        currentLabel.isEmpty()
                                ? getString(R.string.generation_running_text)
                                : currentLabel))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(0, 0, true)
                .setContentIntent(launchIntent())
                .setColor(0xFFF59E0B);
        return builder.build();
    }

    private static void postCompletion(Context context, boolean success, String message) {
        ensureChannels(context);
        String text = message == null || message.trim().isEmpty()
                ? context.getString(success ? R.string.generation_complete_text : R.string.generation_failed_text)
                : message;
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_DONE);
        } else {
            builder = new Notification.Builder(context);
        }
        builder.setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(success ? R.string.generation_complete : R.string.generation_failed))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(launchIntent(context))
                .setColor(success ? 0xFF22C55E : 0xFFEF4444);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_DONE_ID, builder.build());
        }
    }

    private Notification.Builder newNotificationBuilderInstance(String channelId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new Notification.Builder(this, channelId);
        }
        return new Notification.Builder(this);
    }

    static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel progress = new NotificationChannel(
                CHANNEL_PROGRESS,
                context.getString(R.string.generation_channel_progress),
                NotificationManager.IMPORTANCE_LOW);
        progress.setDescription(context.getString(R.string.generation_channel_progress_desc));
        manager.createNotificationChannel(progress);

        NotificationChannel done = new NotificationChannel(
                CHANNEL_DONE,
                context.getString(R.string.generation_channel_done),
                NotificationManager.IMPORTANCE_DEFAULT);
        done.setDescription(context.getString(R.string.generation_channel_done_desc));
        manager.createNotificationChannel(done);
    }

    private PendingIntent launchIntent() {
        return launchIntent(this);
    }

    private static PendingIntent launchIntent(Context context) {
        Intent intent = new Intent(context, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(context, 0, intent, flags);
    }

    private void acquireWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            return;
        }
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (powerManager == null) {
            return;
        }
        wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ALTOPRO:generation");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        wakeLock = null;
    }

    @Override
    public void onDestroy() {
        releaseWakeLock();
        running = false;
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

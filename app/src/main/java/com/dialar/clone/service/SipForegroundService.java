package com.dialar.clone.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.dialar.clone.DialArApplication;
import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.ui.CallActivity;
import com.dialar.clone.ui.MainActivity;
import com.dialar.clone.voip.SipManager;

import org.linphone.core.Call;

public class SipForegroundService extends Service {
    public static final String ACTION_START = "com.dialar.clone.action.START_SIP";
    public static final String ACTION_STOP = "com.dialar.clone.action.STOP_SIP";
    public static final String ACTION_ANSWER = "com.dialar.clone.action.ANSWER_CALL";
    public static final String ACTION_DECLINE = "com.dialar.clone.action.DECLINE_CALL";

    private static final String CHANNEL_SERVICE = "sip_service_channel";
    private static final String CHANNEL_INCOMING = "sip_incoming_channel";
    private static final int NOTIF_SERVICE_ID = 1001;
    private static final int NOTIF_INCOMING_ID = 1002;

    private SipManager sipManager;
    private SettingsRepository settings;

    @Override
    public void onCreate() {
        super.onCreate();
        settings = DialArApplication.getInstance().getSettingsRepository();
        sipManager = SipManager.getInstance(this);
        createNotificationChannels();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;

        if (ACTION_STOP.equals(action)) {
            sipManager.unregister();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        } else if (ACTION_ANSWER.equals(action)) {
            dismissIncomingNotification();
            sipManager.acceptIncomingCall(settings);
            Intent callIntent = new Intent(this, CallActivity.class);
            callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(callIntent);
            return START_STICKY;
        } else if (ACTION_DECLINE.equals(action)) {
            dismissIncomingNotification();
            sipManager.endCall();
            return START_STICKY;
        }

        startForeground(NOTIF_SERVICE_ID, buildServiceNotification("Connecting SIP..."));

        sipManager.setListener(new SipManager.SipListener() {
            @Override
            public void onRegistrationChanged(boolean registered, String message) {
                updateServiceNotification(registered ? "SIP Online - Ready for calls" : "SIP Offline");
            }

            @Override
            public void onIncomingCall(String remoteAddress) {
                showIncomingCallNotification(remoteAddress);
            }

            @Override
            public void onCallStateChanged(Call.State state, String remoteAddress, String message) {
                if (state == Call.State.End || state == Call.State.Error || state == Call.State.Released) {
                    dismissIncomingNotification();
                }
            }
        });

        sipManager.register(
                settings.getSipUsername(),
                settings.getSipPassword(),
                settings.getSipHost(),
                settings.getSipPort()
        );

        return START_STICKY;
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_SERVICE, "SIP Service", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(serviceChannel);

            NotificationChannel incomingChannel = new NotificationChannel(
                    CHANNEL_INCOMING, "Incoming Calls", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(incomingChannel);
        }
    }

    private Notification buildServiceNotification(String statusText) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_SERVICE)
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("Dial AR")
                .setContentText(statusText)
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .build();
    }

    private void updateServiceNotification(String statusText) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIF_SERVICE_ID, buildServiceNotification(statusText));
    }

    private void showIncomingCallNotification(String caller) {
        Intent fullScreenIntent = new Intent(this, CallActivity.class);
        fullScreenIntent.putExtra("EXTRA_NUMBER", caller);
        fullScreenIntent.putExtra("EXTRA_INCOMING", true);
        PendingIntent fullScreenPending = PendingIntent.getActivity(
                this, 1, fullScreenIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent answerIntent = new Intent(this, SipForegroundService.class).setAction(ACTION_ANSWER);
        PendingIntent answerPending = PendingIntent.getService(
                this, 2, answerIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent declineIntent = new Intent(this, SipForegroundService.class).setAction(ACTION_DECLINE);
        PendingIntent declinePending = PendingIntent.getService(
                this, 3, declineIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_INCOMING)
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle("Incoming SIP Call")
                .setContentText(caller != null ? caller : "Unknown")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(fullScreenPending, true)
                .setAutoCancel(true)
                .setOngoing(true)
                .addAction(android.R.drawable.sym_action_call, "Answer", answerPending)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePending)
                .build();

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIF_INCOMING_ID, notification);
    }

    private void dismissIncomingNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTIF_INCOMING_ID);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

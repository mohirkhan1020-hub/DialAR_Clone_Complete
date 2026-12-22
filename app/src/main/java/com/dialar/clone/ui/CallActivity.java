package com.dialar.clone.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.dialar.clone.DialArApplication;
import com.dialar.clone.R;
import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.util.PhoneNumberUtils;
import com.dialar.clone.voip.SipManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.linphone.core.Call;

public class CallActivity extends AppCompatActivity {
    private TextView tvStatus, tvTimer;
    private SipManager sipManager;
    private SettingsRepository settings;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private long elapsedSeconds = 0;
    private boolean timerRunning = false;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (timerRunning) {
                tvTimer.setText(PhoneNumberUtils.formatDuration(elapsedSeconds++));
                timerHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);

        settings = DialArApplication.getInstance().getSettingsRepository();
        sipManager = SipManager.getInstance(this);

        tvStatus = findViewById(R.id.tv_call_status);
        TextView tvNumber = findViewById(R.id.tv_call_number);
        tvTimer = findViewById(R.id.tv_call_timer);

        String number = getIntent().getStringExtra("EXTRA_NUMBER");
        boolean isIncoming = getIntent().getBooleanExtra("EXTRA_INCOMING", false);
        tvNumber.setText(number != null ? number : "Unknown");

        FloatingActionButton fabAnswer = findViewById(R.id.fab_answer);
        FloatingActionButton fabEnd = findViewById(R.id.fab_end_call);

        if (isIncoming) {
            tvStatus.setText("Incoming Call...");
            fabAnswer.setVisibility(View.VISIBLE);
            fabAnswer.setOnClickListener(v -> {
                sipManager.acceptIncomingCall(settings);
                fabAnswer.setVisibility(View.GONE);
                startTimer();
            });
        } else {
            startTimer();
        }

        fabEnd.setOnClickListener(v -> { sipManager.endCall(); finish(); });

        Button btnMute = findViewById(R.id.btn_mute);
        btnMute.setOnClickListener(v -> btnMute.setText(sipManager.toggleMute() ? "Unmute" : "Mute"));

        Button btnSpeaker = findViewById(R.id.btn_speaker);
        btnSpeaker.setOnClickListener(v -> btnSpeaker.setText(sipManager.toggleSpeaker() ? "Earpiece" : "Speaker"));

        Button btnHold = findViewById(R.id.btn_hold);
        btnHold.setOnClickListener(v -> btnHold.setText(sipManager.toggleHold() ? "Resume" : "Hold"));

        View dtmfLayout = findViewById(R.id.layout_dtmf);
        findViewById(R.id.btn_dtmf).setOnClickListener(v -> dtmfLayout.setVisibility(dtmfLayout.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        EditText etDtmf = findViewById(R.id.et_dtmf_input);
        findViewById(R.id.btn_send_dtmf).setOnClickListener(v -> {
            for (char c : etDtmf.getText().toString().toCharArray()) sipManager.sendDtmf(c);
            etDtmf.setText("");
        });

        sipManager.setListener(new SipManager.SipListener() {
            @Override public void onRegistrationChanged(boolean registered, String message) {}
            @Override public void onIncomingCall(String remoteAddress) {}
            @Override
            public void onCallStateChanged(Call.State state, String remoteAddress, String message) {
                tvStatus.setText(state.name());
                if (state == Call.State.Connected || state == Call.State.StreamsRunning) startTimer();
                else if (state == Call.State.End || state == Call.State.Error || state == Call.State.Released) { timerRunning = false; finish(); }
            }
        });
    }

    private void startTimer() {
        if (!timerRunning) { timerRunning = true; timerHandler.post(timerRunnable); }
    }

    @Override
    protected void onDestroy() {
        timerRunning = false;
        timerHandler.removeCallbacks(timerRunnable);
        super.onDestroy();
    }
}

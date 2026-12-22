package com.dialar.clone.voip;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.util.PhoneNumberUtils;

import org.linphone.core.Account;
import org.linphone.core.AccountParams;
import org.linphone.core.Address;
import org.linphone.core.AuthInfo;
import org.linphone.core.Call;
import org.linphone.core.CallParams;
import org.linphone.core.Core;
import org.linphone.core.CoreListenerStub;
import org.linphone.core.Factory;
import org.linphone.core.MediaEncryption;
import org.linphone.core.PayloadType;
import org.linphone.core.RegistrationState;
import org.linphone.core.TransportType;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SipManager {
    private static final String TAG = "SipManager";
    private static volatile SipManager instance;

    private final Context appContext;
    private final AudioManager audioManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Core core;
    private SipListener listener;
    private boolean isSpeakerOn = false;
    private boolean isMuted = false;
    private boolean isOnHold = false;
    private Runnable iterateRunnable;

    public interface SipListener {
        void onRegistrationChanged(boolean registered, String message);
        void onIncomingCall(String remoteAddress);
        void onCallStateChanged(Call.State state, String remoteAddress, String message);
    }

    private SipManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.audioManager = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
        initCore();
    }

    public static SipManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SipManager.class) {
                if (instance == null) {
                    instance = new SipManager(context);
                }
            }
        }
        return instance;
    }

    public void setListener(SipListener listener) {
        this.listener = listener;
    }

    private void initCore() {
        try {
            Factory factory = Factory.instance();
            factory.setDebugMode(false, "DialAR");
            core = factory.createCore(null, null, appContext);
            core.setEchoCancellationEnabled(true);
            core.setAdaptiveRateControlEnabled(true);
            core.setMediaEncryption(MediaEncryption.None);

            for (PayloadType pt : core.getAudioPayloadTypes()) {
                String mime = pt.getMimeType();
                boolean enable = "opus".equalsIgnoreCase(mime)
                        || "PCMU".equalsIgnoreCase(mime)
                        || "PCMA".equalsIgnoreCase(mime);
                pt.enable(enable);
            }

            core.addListener(coreListener);
            core.start();
            startIterateLoop();
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Linphone Core", e);
        }
    }

    private void startIterateLoop() {
        iterateRunnable = new Runnable() {
            @Override
            public void run() {
                if (core != null) {
                    core.iterate();
                }
                mainHandler.postDelayed(this, 20);
            }
        };
        mainHandler.post(iterateRunnable);
    }

    private final CoreListenerStub coreListener = new CoreListenerStub() {
        @Override
        public void onAccountRegistrationStateChanged(Core core, Account account, RegistrationState state, String message) {
            boolean ok = state == RegistrationState.Ok;
            if (listener != null) {
                mainHandler.post(() -> listener.onRegistrationChanged(ok, state.name() + ": " + message));
            }
        }

        @Override
        public void onCallStateChanged(Core core, Call call, Call.State state, String message) {
            String remote = call.getRemoteAddress() != null
                    ? call.getRemoteAddress().getUsername()
                    : "Unknown";

            if (state == Call.State.IncomingReceived) {
                if (listener != null) {
                    mainHandler.post(() -> listener.onIncomingCall(remote));
                }
            } else if (state == Call.State.StreamsRunning) {
                setInCallAudioMode(true);
            } else if (state == Call.State.End || state == Call.State.Error || state == Call.State.Released) {
                if (core.getCallsNb() == 0) {
                    setInCallAudioMode(false);
                    isMuted = false;
                    isSpeakerOn = false;
                    isOnHold = false;
                }
            }

            if (listener != null) {
                mainHandler.post(() -> listener.onCallStateChanged(state, remote, message));
            }
        }
    };

    public void register(String username, String password, String domain, int port) {
        if (core == null) return;
        if (username == null || username.isEmpty() || domain == null || domain.isEmpty()) {
            if (listener != null) {
                listener.onRegistrationChanged(false, "Missing SIP credentials");
            }
            return;
        }

        try {
            core.clearAccounts();
            core.clearAllAuthInfo();

            Factory factory = Factory.instance();
            AuthInfo authInfo = factory.createAuthInfo(username, null, password, null, null, domain);
            core.addAuthInfo(authInfo);

            AccountParams params = core.createAccountParams();
            Address identity = factory.createAddress("sip:" + username + "@" + domain);
            params.setIdentityAddress(identity);

            String serverUri = "sip:" + domain + (port > 0 ? ":" + port : "");
            Address serverAddr = factory.createAddress(serverUri);
            if (serverAddr != null) {
                serverAddr.setTransport(TransportType.Udp);
                params.setServerAddress(serverAddr);
            }

            params.setRegisterEnabled(true);
            params.setExpires(300);

            Account account = core.createAccount(params);
            core.addAccount(account);
            core.setDefaultAccount(account);
            core.refreshRegisters();
        } catch (Exception e) {
            Log.e(TAG, "SIP register error", e);
            if (listener != null) {
                listener.onRegistrationChanged(false, "Error: " + e.getMessage());
            }
        }
    }

    public void unregister() {
        if (core == null) return;
        Account account = core.getDefaultAccount();
        if (account != null) {
            AccountParams params = account.getParams().clone();
            params.setRegisterEnabled(false);
            account.setParams(params);
        }
    }

    public boolean isRegistered() {
        if (core == null) return false;
        Account account = core.getDefaultAccount();
        return account != null && account.getState() == RegistrationState.Ok;
    }

    public boolean makeCall(String rawNumber, SettingsRepository settings) {
        if (core == null) return false;
        String formatted = PhoneNumberUtils.formatBangladeshNumber(rawNumber);
        String domain = settings.getSipHost();
        if (domain == null || domain.isEmpty()) return false;

        try {
            String sipUri = formatted.startsWith("sip:")
                    ? formatted
                    : "sip:" + formatted + "@" + domain;
            Address address = core.interpretUrl(sipUri);
            if (address == null) return false;

            CallParams params = core.createCallParams(null);
            if (params == null) return false;
            params.setAudioEnabled(true);
            params.setVideoEnabled(false);

            if (settings.isRecordSipCalls()) {
                params.setRecordFile(createRecordFilePath(formatted));
            }

            setInCallAudioMode(true);
            Call call = core.inviteAddressWithParams(address, params);
            if (call != null && settings.isRecordSipCalls()) {
                call.startRecording();
            }
            return call != null;
        } catch (Exception e) {
            Log.e(TAG, "makeCall failed", e);
            return false;
        }
    }

    public void acceptIncomingCall(SettingsRepository settings) {
        if (core == null) return;
        Call call = core.getCurrentCall();
        if (call == null && core.getCalls().length > 0) {
            call = core.getCalls()[0];
        }
        if (call != null) {
            CallParams params = core.createCallParams(call);
            if (params != null && settings != null && settings.isRecordSipCalls()) {
                params.setRecordFile(createRecordFilePath("incoming"));
            }
            setInCallAudioMode(true);
            call.acceptWithParams(params);
            if (settings != null && settings.isRecordSipCalls()) {
                call.startRecording();
            }
        }
    }

    public void endCall() {
        if (core == null) return;
        Call call = core.getCurrentCall();
        if (call != null) {
            call.terminate();
        } else if (core.getCalls().length > 0) {
            core.terminateAllCalls();
        }
        setInCallAudioMode(false);
    }

    public boolean toggleMute() {
        if (core == null) return false;
        isMuted = !isMuted;
        core.setMicEnabled(!isMuted);
        return isMuted;
    }

    public boolean toggleSpeaker() {
        if (audioManager == null) return false;
        isSpeakerOn = !isSpeakerOn;
        audioManager.setSpeakerphoneOn(isSpeakerOn);
        return isSpeakerOn;
    }

    public boolean toggleHold() {
        if (core == null) return false;
        Call call = core.getCurrentCall();
        if (call == null) return false;
        if (!isOnHold) {
            call.pause();
            isOnHold = true;
        } else {
            call.resume();
            isOnHold = false;
        }
        return isOnHold;
    }

    public void sendDtmf(char digit) {
        if (core == null) return;
        Call call = core.getCurrentCall();
        if (call != null) {
            call.sendDtmf(digit);
        }
    }

    private void setInCallAudioMode(boolean active) {
        if (audioManager == null) return;
        if (active) {
            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        } else {
            audioManager.setSpeakerphoneOn(false);
            audioManager.setMode(AudioManager.MODE_NORMAL);
        }
    }

    private String createRecordFilePath(String label) {
        File dir = new File(appContext.getExternalFilesDir(null), "recordings");
        if (!dir.exists()) dir.mkdirs();
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String safeLabel = label.replaceAll("[^0-9A-Za-z_]", "");
        return new File(dir, "sip_" + safeLabel + "_" + ts + ".wav").getAbsolutePath();
    }

    public void destroy() {
        if (iterateRunnable != null) mainHandler.removeCallbacks(iterateRunnable);
        if (core != null) {
            core.stop();
            core = null;
        }
        instance = null;
    }
}

package com.dialar.clone.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dialar.clone.DialArApplication;
import com.dialar.clone.R;
import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.data.api.ApiClient;
import com.dialar.clone.data.model.BalanceResponse;
import com.dialar.clone.service.SipForegroundService;
import com.google.android.material.switchmaterial.SwitchMaterial;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SettingsFragment extends Fragment {
    private EditText etBaseUrl, etToken, etSipUser, etSipPass, etSipHost, etSipPort;
    private SwitchMaterial swAutoFetch, swAlwaysOn, swRecord;
    private TextView tvResult;
    private SettingsRepository settings;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settings = DialArApplication.getInstance().getSettingsRepository();

        etBaseUrl = view.findViewById(R.id.et_api_base_url);
        etToken = view.findViewById(R.id.et_api_token);
        etSipUser = view.findViewById(R.id.et_sip_username);
        etSipPass = view.findViewById(R.id.et_sip_password);
        etSipHost = view.findViewById(R.id.et_sip_host);
        etSipPort = view.findViewById(R.id.et_sip_port);
        swAutoFetch = view.findViewById(R.id.switch_auto_fetch);
        swAlwaysOn = view.findViewById(R.id.switch_always_on);
        swRecord = view.findViewById(R.id.switch_record_calls);
        tvResult = view.findViewById(R.id.tv_test_result);

        etBaseUrl.setText(settings.getApiBaseUrl());
        etToken.setText(settings.getApiToken());
        etSipUser.setText(settings.getSipUsername());
        etSipPass.setText(settings.getSipPassword());
        etSipHost.setText(settings.getSipHost());
        etSipPort.setText(String.valueOf(settings.getSipPort()));
        swAutoFetch.setChecked(settings.isAutoFetchSip());
        swAlwaysOn.setChecked(settings.isAlwaysOnNotification());
        swRecord.setChecked(settings.isRecordSipCalls());

        view.findViewById(R.id.btn_save_settings).setOnClickListener(v -> saveAndApply());
        view.findViewById(R.id.btn_test_connection).setOnClickListener(v -> testConnection());
    }

    private void saveAndApply() {
        settings.setApiBaseUrl(etBaseUrl.getText().toString());
        settings.setApiToken(etToken.getText().toString());
        settings.setSipUsername(etSipUser.getText().toString());
        settings.setSipPassword(etSipPass.getText().toString());
        settings.setSipHost(etSipHost.getText().toString());
        try { settings.setSipPort(Integer.parseInt(etSipPort.getText().toString().trim())); }
        catch (NumberFormatException ignored) { settings.setSipPort(5060); }
        settings.setAutoFetchSip(swAutoFetch.isChecked());
        settings.setAlwaysOnNotification(swAlwaysOn.isChecked());
        settings.setRecordSipCalls(swRecord.isChecked());
        ApiClient.reset();

        Intent serviceIntent = new Intent(requireContext(), SipForegroundService.class);
        if (settings.isAlwaysOnNotification()) {
            serviceIntent.setAction(SipForegroundService.ACTION_START);
            ContextCompat.startForegroundService(requireContext(), serviceIntent);
        } else {
            serviceIntent.setAction(SipForegroundService.ACTION_STOP);
            requireContext().startService(serviceIntent);
        }
        Toast.makeText(getContext(), "Settings saved & SIP updated", Toast.LENGTH_SHORT).show();
    }

    private void testConnection() {
        saveAndApply();
        tvResult.setText("Testing connection...");
        ApiClient.getService(settings).getBalance().enqueue(new Callback<BalanceResponse>() {
            @Override
            public void onResponse(@NonNull Call<BalanceResponse> call, @NonNull Response<BalanceResponse> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    BalanceResponse b = response.body();
                    settings.saveBalanceInfo(b.balance, b.currency, b.minutesLeft);
                    tvResult.setText("SUCCESS! Balance: " + b.balance + " " + b.currency + " | Minutes: " + b.minutesLeft);
                } else {
                    tvResult.setText("ERROR HTTP " + response.code() + ": " + response.message());
                }
            }
            @Override
            public void onFailure(@NonNull Call<BalanceResponse> call, @NonNull Throwable t) {
                if (isAdded()) tvResult.setText("FAILED: " + t.getMessage());
            }
        });
    }
}

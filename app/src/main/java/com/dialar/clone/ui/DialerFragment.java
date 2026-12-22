package com.dialar.clone.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.dialar.clone.util.PhoneNumberUtils;
import com.dialar.clone.util.SimCallHelper;
import com.dialar.clone.voip.SipManager;
import com.google.android.material.chip.Chip;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DialerFragment extends Fragment {
    private EditText etPhone;
    private TextView tvPreview, tvBalance, tvStatus;
    private SettingsRepository settings;
    private int selectedMode = 2;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dialer, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settings = DialArApplication.getInstance().getSettingsRepository();
        selectedMode = settings.getSelectedCallMode();

        etPhone = view.findViewById(R.id.et_phone_number);
        tvPreview = view.findViewById(R.id.tv_formatted_preview);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvStatus = view.findViewById(R.id.tv_sip_status);

        Chip chipSim1 = view.findViewById(R.id.chip_sim1);
        Chip chipSim2 = view.findViewById(R.id.chip_sim2);
        Chip chipSip = view.findViewById(R.id.chip_sip);

        chipSim1.setText(SimCallHelper.getSimLabel(requireContext(), 0));
        chipSim2.setText(SimCallHelper.getSimLabel(requireContext(), 1));

        if (selectedMode == 0) chipSim1.setChecked(true);
        else if (selectedMode == 1) chipSim2.setChecked(true);
        else chipSip.setChecked(true);

        chipSim1.setOnClickListener(v -> { selectedMode = 0; settings.setSelectedCallMode(0); });
        chipSim2.setOnClickListener(v -> { selectedMode = 1; settings.setSelectedCallMode(1); });
        chipSip.setOnClickListener(v -> { selectedMode = 2; settings.setSelectedCallMode(2); });

        int[] btnIds = {R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4, R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9, R.id.btn_star, R.id.btn_0, R.id.btn_hash};
        for (int id : btnIds) {
            Button b = view.findViewById(id);
            b.setOnClickListener(v -> appendDigit(b.getText().toString()));
        }
        view.findViewById(R.id.btn_0).setOnLongClickListener(v -> { appendDigit("+"); return true; });
        view.findViewById(R.id.btn_backspace).setOnClickListener(v -> {
            String cur = etPhone.getText().toString();
            if (!cur.isEmpty()) { etPhone.setText(cur.substring(0, cur.length() - 1)); updatePreview(); }
        });
        view.findViewById(R.id.btn_refresh_balance).setOnClickListener(v -> fetchBalance());
        view.findViewById(R.id.fab_call).setOnClickListener(v -> placeCall());

        updateBalanceUi();
        updateSipStatusUi();
        fetchBalance();
    }

    private void appendDigit(String d) { etPhone.append(d); updatePreview(); }

    private void updatePreview() {
        String raw = etPhone.getText().toString();
        String formatted = PhoneNumberUtils.formatBangladeshNumber(raw);
        tvPreview.setText(!formatted.equals(raw) && !formatted.isEmpty() ? "Formatted: " + formatted : "");
    }

    private void placeCall() {
        String raw = etPhone.getText().toString().trim();
        if (raw.isEmpty()) { Toast.makeText(getContext(), "Enter a number", Toast.LENGTH_SHORT).show(); return; }
        if (PhoneNumberUtils.isEmergencyNumber(raw)) { SimCallHelper.placeGsmCall(requireContext(), raw, 0); return; }
        if (selectedMode == 0 || selectedMode == 1) { SimCallHelper.placeGsmCall(requireContext(), raw, selectedMode); return; }
        String formatted = PhoneNumberUtils.formatBangladeshNumber(raw);
        if (SipManager.getInstance(requireContext()).makeCall(formatted, settings)) {
            Intent intent = new Intent(requireContext(), CallActivity.class);
            intent.putExtra("EXTRA_NUMBER", formatted);
            startActivity(intent);
        } else {
            Toast.makeText(getContext(), "SIP call failed. Check Settings.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateBalanceUi() {
        tvBalance.setText("Balance: " + settings.getLastBalance() + " " + settings.getLastCurrency() + " | " + settings.getLastMinutes() + " min");
    }

    private void updateSipStatusUi() {
        boolean online = SipManager.getInstance(requireContext()).isRegistered();
        tvStatus.setText(online ? "● Online" : "● Offline");
        tvStatus.setTextColor(ContextCompat.getColor(requireContext(), online ? R.color.online_green : R.color.offline_gray));
    }

    private void fetchBalance() {
        ApiClient.getService(settings).getBalance().enqueue(new Callback<BalanceResponse>() {
            @Override
            public void onResponse(@NonNull Call<BalanceResponse> call, @NonNull Response<BalanceResponse> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    BalanceResponse body = response.body();
                    settings.saveBalanceInfo(body.balance, body.currency, body.minutesLeft);
                    if (settings.isAutoFetchSip() && body.sipId != null && !body.sipId.isEmpty()) {
                        settings.setSipUsername(body.sipId);
                        if (body.sipPassword != null) settings.setSipPassword(body.sipPassword);
                        if (body.sipDomain != null) settings.setSipHost(body.sipDomain);
                        if (body.sipPort > 0) settings.setSipPort(body.sipPort);
                        SipManager.getInstance(requireContext()).register(settings.getSipUsername(), settings.getSipPassword(), settings.getSipHost(), settings.getSipPort());
                    }
                    updateBalanceUi();
                    updateSipStatusUi();
                }
            }
            @Override
            public void onFailure(@NonNull Call<BalanceResponse> call, @NonNull Throwable t) {
                if (isAdded()) updateSipStatusUi();
            }
        });
    }
}

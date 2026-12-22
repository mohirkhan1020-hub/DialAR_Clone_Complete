package com.dialar.clone.service;

import android.content.Intent;
import android.telecom.Call;
import android.telecom.InCallService;

import com.dialar.clone.ui.CallActivity;

public class DialArInCallService extends InCallService {
    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);
        String number = call.getDetails().getHandle() != null
                ? call.getDetails().getHandle().getSchemeSpecificPart()
                : "";
        Intent intent = new Intent(this, CallActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("EXTRA_NUMBER", number);
        intent.putExtra("EXTRA_IS_GSM", true);
        startActivity(intent);
    }
}

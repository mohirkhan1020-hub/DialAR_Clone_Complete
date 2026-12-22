package com.dialar.clone.util;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import java.util.List;

public final class SimCallHelper {
    private SimCallHelper() {}

    public static void placeGsmCall(Context context, String rawNumber, int simSlotIndex) {
        String number = PhoneNumberUtils.cleanNumber(rawNumber);
        if (number.isEmpty()) {
            Toast.makeText(context, "Enter a phone number", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "CALL_PHONE permission required", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.fromParts("tel", number, null);
        Intent intent = new Intent(Intent.ACTION_CALL, uri);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            TelecomManager tm = (TelecomManager) context.getSystemService(Context.TELECOM_SERVICE);
            if (tm != null && !PhoneNumberUtils.isEmergencyNumber(number)) {
                List<PhoneAccountHandle> accounts = tm.getCallCapablePhoneAccounts();
                if (accounts != null && simSlotIndex >= 0 && simSlotIndex < accounts.size()) {
                    intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, accounts.get(simSlotIndex));
                }
            }
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Unable to place call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static String getSimLabel(Context context, int slotIndex) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            return "SIM " + (slotIndex + 1);
        }
        SubscriptionManager sm = (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
        if (sm != null) {
            List<SubscriptionInfo> list = sm.getActiveSubscriptionInfoList();
            if (list != null) {
                for (SubscriptionInfo info : list) {
                    if (info.getSimSlotIndex() == slotIndex) {
                        CharSequence name = info.getCarrierName();
                        if (name != null && name.length() > 0) {
                            return "SIM " + (slotIndex + 1) + " (" + name + ")";
                        }
                    }
                }
            }
        }
        return "SIM " + (slotIndex + 1);
    }
}

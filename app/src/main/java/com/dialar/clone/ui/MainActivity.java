package com.dialar.clone.ui;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dialar.clone.DialArApplication;
import com.dialar.clone.R;
import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.service.SipForegroundService;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> startSipServiceIfEnabled());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_contacts) selected = new ContactsFragment();
            else if (id == R.id.nav_settings) selected = new SettingsFragment();
            else selected = new DialerFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, selected).commit();
            return true;
        });

        if (savedInstanceState == null) bottomNav.setSelectedItemId(R.id.nav_dialer);
        requestAppPermissions();
        requestDefaultDialerRole();
    }

    private void requestAppPermissions() {
        List<String> needed = new ArrayList<>();
        String[] perms = {
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.ANSWER_PHONE_CALLS
        };
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) needed.add(p);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (!needed.isEmpty()) permissionLauncher.launch(needed.toArray(new String[0]));
        else startSipServiceIfEnabled();
    }

    private void requestDefaultDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 2001);
            }
        }
    }

    private void startSipServiceIfEnabled() {
        SettingsRepository settings = DialArApplication.getInstance().getSettingsRepository();
        if (settings.isAlwaysOnNotification() && !settings.getSipHost().isEmpty()) {
            Intent serviceIntent = new Intent(this, SipForegroundService.class).setAction(SipForegroundService.ACTION_START);
            ContextCompat.startForegroundService(this, serviceIntent);
        }
    }
}

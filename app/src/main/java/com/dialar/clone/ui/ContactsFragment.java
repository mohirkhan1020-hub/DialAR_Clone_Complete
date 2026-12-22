package com.dialar.clone.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dialar.clone.DialArApplication;
import com.dialar.clone.R;
import com.dialar.clone.data.SettingsRepository;
import com.dialar.clone.util.PhoneNumberUtils;
import com.dialar.clone.util.SimCallHelper;
import com.dialar.clone.voip.SipManager;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class ContactsFragment extends Fragment {
    private final List<String[]> displayItems = new ArrayList<>();
    private SimpleAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_contacts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView rv = view.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new SimpleAdapter(displayItems, this::onItemCallClick);
        rv.setAdapter(adapter);

        TabLayout tabLayout = view.findViewById(R.id.tab_layout);
        tabLayout.addTab(tabLayout.newTab().setText("Contacts"));
        tabLayout.addTab(tabLayout.newTab().setText("Call Log"));
        loadContacts();

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { if (tab.getPosition() == 0) loadContacts(); else loadCallLogs(); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadContacts() {
        displayItems.clear();
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(getContext(), "READ_CONTACTS permission required", Toast.LENGTH_SHORT).show();
            adapter.notifyDataSetChanged();
            return;
        }
        Cursor c = requireContext().getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
        if (c != null) {
            int count = 0;
            while (c.moveToNext() && count < 200) { displayItems.add(new String[]{c.getString(0), c.getString(1)}); count++; }
            c.close();
        }
        adapter.notifyDataSetChanged();
    }

    private void loadCallLogs() {
        displayItems.clear();
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(getContext(), "READ_CALL_LOG permission required", Toast.LENGTH_SHORT).show();
            adapter.notifyDataSetChanged();
            return;
        }
        Cursor c = requireContext().getContentResolver().query(
                CallLog.Calls.CONTENT_URI,
                new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER},
                null, null, CallLog.Calls.DATE + " DESC");
        if (c != null) {
            int count = 0;
            while (c.moveToNext() && count < 100) {
                String name = c.getString(0);
                String num = c.getString(1);
                displayItems.add(new String[]{name != null && !name.isEmpty() ? name : num, num});
                count++;
            }
            c.close();
        }
        adapter.notifyDataSetChanged();
    }

    private void onItemCallClick(String number) {
        SettingsRepository settings = DialArApplication.getInstance().getSettingsRepository();
        int mode = settings.getSelectedCallMode();
        if (PhoneNumberUtils.isEmergencyNumber(number)) SimCallHelper.placeGsmCall(requireContext(), number, 0);
        else if (mode == 0 || mode == 1) SimCallHelper.placeGsmCall(requireContext(), number, mode);
        else {
            String formatted = PhoneNumberUtils.formatBangladeshNumber(number);
            if (SipManager.getInstance(requireContext()).makeCall(formatted, settings)) {
                startActivity(new Intent(requireContext(), CallActivity.class).putExtra("EXTRA_NUMBER", formatted));
            }
        }
    }

    private static class SimpleAdapter extends RecyclerView.Adapter<SimpleAdapter.VH> {
        interface OnCallListener { void onCall(String number); }
        private final List<String[]> items;
        private final OnCallListener listener;

        SimpleAdapter(List<String[]> items, OnCallListener listener) { this.items = items; this.listener = listener; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            String[] row = items.get(pos);
            h.t1.setText(row[0]); h.t2.setText(row[1]);
            h.t1.setTextColor(0xFFF0F6FC); h.t2.setTextColor(0xFF8B949E);
            h.itemView.setOnClickListener(v -> listener.onCall(row[1]));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView t1, t2;
            VH(@NonNull View v) { super(v); t1 = v.findViewById(android.R.id.text1); t2 = v.findViewById(android.R.id.text2); }
        }
    }
}

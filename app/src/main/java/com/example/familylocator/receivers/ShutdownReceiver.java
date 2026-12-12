package com.example.familylocator.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.example.familylocator.data.FirebaseHelper;

public class ShutdownReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_SHUTDOWN.equals(intent.getAction()) || 
            "android.intent.action.QUICKBOOT_POWEROFF".equals(intent.getAction())) {
            FirebaseHelper.updateDeviceStatus("offline");
        }
    }
}
package com.example.familylocator.receivers;

import android.util.Log;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.telephony.TelephonyManager;
import com.example.familylocator.services.LocationTrackingService;

public class CallReceiver extends BroadcastReceiver {
    private static final String PREFS_NAME = "CallPrefs";
    private static final String KEY_MISSED_COUNT = "missed_count";
    private static int lastState = TelephonyManager.CALL_STATE_IDLE;

    @Override
    public void onReceive(Context context, Intent intent) {
        
        Log.d("CallReceiver", "Broadcast received: " + intent.getAction());
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) {
            return;
        }

        String stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        Log.d("CallReceiver", "Phone state: " + stateStr);
        
        int currentState = TelephonyManager.CALL_STATE_IDLE;

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(stateStr)) {
            currentState = TelephonyManager.CALL_STATE_RINGING;
        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(stateStr)) {
            currentState = TelephonyManager.CALL_STATE_OFFHOOK;
        }

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int currentCount = prefs.getInt(KEY_MISSED_COUNT, 0);

        Log.d("CallReceiver", "Last state: " + lastState + ", Current state: " + currentState);
        Log.d("CallReceiver", "Missed call counter: " + currentCount);

        if (lastState == TelephonyManager.CALL_STATE_RINGING && currentState == TelephonyManager.CALL_STATE_IDLE) {
            currentCount++;
            prefs.edit().putInt(KEY_MISSED_COUNT, currentCount).apply();
            Log.d("CallReceiver", "Missed call count: " + currentCount);
            if (currentCount >= 3) {
                Intent serviceIntent = new Intent(context, LocationTrackingService.class);
                serviceIntent.setAction("TRIGGER_IMMEDIATE_SYNC");
                context.startService(serviceIntent);
                prefs.edit().putInt(KEY_MISSED_COUNT, 0).apply();
            }
        } else if (currentState == TelephonyManager.CALL_STATE_OFFHOOK) {
            prefs.edit().putInt(KEY_MISSED_COUNT, 0).apply();
        }
        lastState = currentState;
    }
}
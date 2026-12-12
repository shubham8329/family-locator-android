
package com.example.familylocator.services;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.familylocator.data.FirebaseHelper;
import com.example.familylocator.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class LocationTrackingService extends Service {

    public static volatile boolean isRunning = false;

    private static final String TAG = "LocationTrackingService";
    private static final int NOTIFICATION_ID = 1;
    private static final int LOCATION_UPDATED_NOTIFICATION_ID = 2;

    private static final String CHANNEL_ID = "LocationTrackingChannel";
    private static final String ALERT_CHANNEL_ID = "LocationUpdateAlerts";

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    @Override
    public void onCreate() {
        super.onCreate();

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        createNotificationChannels();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }

                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        FirebaseHelper.updateLocationInFirestore(
                                location,
                                "online"
                        );
                    }
                }
            }
        };
    }

    @SuppressLint("ForegroundServiceType")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Notification notification =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setContentTitle("Family Protection Active")
                        .setContentText("Sharing location securely.")
                        .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setOngoing(true)
                        .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        isRunning = true;
        FirebaseHelper.updateDeviceStatus("online");

        if (intent != null
                && "TRIGGER_IMMEDIATE_SYNC".equals(intent.getAction())) {
            requestSingleHighAccuracyLocation();
        } else {
            startPeriodicLocationUpdates();
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isRunning = false;

        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }

        FirebaseHelper.updateDeviceStatus("offline");
        super.onDestroy();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
    }

    @SuppressLint("MissingPermission")
    private void startPeriodicLocationUpdates() {
        LocationRequest locationRequest =
                new LocationRequest.Builder(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        10 * 60 * 1000
                )
                        .setMinUpdateIntervalMillis(5 * 60 * 1000)
                        .build();

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        );
    }

    @SuppressLint("MissingPermission")
    private void requestSingleHighAccuracyLocation() {
        fusedLocationClient
                .getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        null
                )
                .addOnSuccessListener(location -> {
                    if (location == null) {
                        Log.w(TAG, "Immediate location request returned null.");
                        return;
                    }

                    FirebaseHelper.updateLocationInFirestore(
                            location,
                            "triggered_by_missed_calls",
                            new FirebaseHelper.LocationUpdateCallback() {
                                @Override
                                public void onSuccess() {
                                    Log.d(TAG, "Missed-call location saved to Firebase.");
                                    showLocationUpdatedNotification();
                                }

                                @Override
                                public void onFailure(Exception exception) {
                                    Log.e(
                                            TAG,
                                            "Failed to save missed-call location.",
                                            exception
                                    );
                                }
                            }
                    );
                })
                .addOnFailureListener(exception ->
                        Log.e(TAG, "Failed to get current location.", exception)
                );
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager == null) {
                return;
            }

            NotificationChannel trackingChannel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Location Tracking",
                            NotificationManager.IMPORTANCE_LOW
                    );

            trackingChannel.setDescription(
                    "Family Locator background location tracking"
            );

            NotificationChannel alertChannel =
                    new NotificationChannel(
                            ALERT_CHANNEL_ID,
                            "Safety Location Alerts",
                            NotificationManager.IMPORTANCE_DEFAULT
                    );

            alertChannel.setDescription(
                    "Alerts when Family Locator updates location after missed calls"
            );

            manager.createNotificationChannel(trackingChannel);
            manager.createNotificationChannel(alertChannel);
        }
    }

    private void showLocationUpdatedNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                        this,
                        android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Notification permission not granted.");
            return;
        }

        Intent launchIntent = getPackageManager()
                .getLaunchIntentForPackage(getPackageName());

        PendingIntent pendingIntent = null;

        if (launchIntent != null) {
            launchIntent.setFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pendingIntentFlags |= PendingIntent.FLAG_IMMUTABLE;
            }

            pendingIntent = PendingIntent.getActivity(
                    this,
                    100,
                    launchIntent,
                    pendingIntentFlags
            );
        }

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                        .setContentTitle("Family Locator")
                        .setContentText(
                                "Safety location updated after 3 missed calls."
                        )
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(
                                                "Your location was successfully saved to Firebase after 3 missed calls."
                                        )
                        )
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true);

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        NotificationManager manager =
                (NotificationManager) getSystemService(
                        NOTIFICATION_SERVICE
                );

        if (manager != null) {
            manager.notify(
                    LOCATION_UPDATED_NOTIFICATION_ID,
                    builder.build()
            );
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

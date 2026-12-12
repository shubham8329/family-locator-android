
package com.example.familylocator.data;

import android.location.Location;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class FirebaseHelper {

    private static final String COLLECTION_USERS = "users";

    // Callback to report whether the location was saved successfully.
    public interface LocationUpdateCallback {
        void onSuccess();

        void onFailure(Exception exception);
    }

    // Keep the original method for existing code.
    public static void updateLocationInFirestore(
            Location location,
            String status
    ) {
        updateLocationInFirestore(location, status, null);
    }

    // New method that reports the Firestore write result.
    public static void updateLocationInFirestore(
            Location location,
            String status,
            LocationUpdateCallback callback
    ) {
        if (location == null) {
            if (callback != null) {
                callback.onFailure(
                        new IllegalArgumentException("Location is null")
                );
            }
            return;
        }

        String userId = getCurrentUserId();

        if (userId == null) {
            if (callback != null) {
                callback.onFailure(
                        new IllegalStateException("User is not logged in")
                );
            }
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("latitude", location.getLatitude());
        data.put("longitude", location.getLongitude());
        data.put("timestamp", FieldValue.serverTimestamp());
        data.put("device_status", status);

        FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(userId)
                .set(data)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(exception -> {
                    if (callback != null) {
                        callback.onFailure(exception);
                    }
                });
    }

    public static void updateDeviceStatus(String status) {
        String userId = getCurrentUserId();

        if (userId == null) {
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(userId)
                .update("device_status", status);
    }

    private static String getCurrentUserId() {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            return FirebaseAuth.getInstance()
                    .getCurrentUser()
                    .getUid();
        }

        return null;
    }
}

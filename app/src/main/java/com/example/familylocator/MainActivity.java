package com.example.familylocator;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.familylocator.services.LocationTrackingService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private TextView tvServiceStatus;
    private TextView tvLocationStatus;
    private TextView tvBackgroundStatus;
    private TextView tvPhoneStatus;
    private TextView tvNotificationStatus;

    private Button btnToggleService;
    private Button btnGrantPermissions;
    private Button btnSignOut;
    private Button btnPendingInvitations;

    private View layoutFamilyCircle;
    private View layoutEmergencySos;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // Stage 1 permissions
    private final ActivityResultLauncher<String[]> initialPermissionsLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    this::onInitialPermissionsResult
            );

    // Stage 2 background location
    private final ActivityResultLauncher<String> backgroundLocationLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    this::onBackgroundLocationResult
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();

        loadDashboardFamilyMembers();

        if (hasAllPermissions()) {
            startLocationTrackingService();
        } else {
            checkAndRequestPermissions();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        updateUI();
        loadDashboardFamilyMembers();
    }

    // =========================================================================
    // INITIALIZE VIEWS
    // =========================================================================

    private void initViews() {

        tvServiceStatus = findViewById(R.id.tv_service_status);
        tvLocationStatus = findViewById(R.id.tv_location_status);
        tvBackgroundStatus = findViewById(R.id.tv_background_status);
        tvPhoneStatus = findViewById(R.id.tv_phone_status);
        tvNotificationStatus = findViewById(R.id.tv_notification_status);

        btnToggleService = findViewById(R.id.btn_toggle_service);
        btnGrantPermissions = findViewById(R.id.btn_grant_permissions);
        btnSignOut = findViewById(R.id.btn_sign_out);
        btnPendingInvitations = findViewById(R.id.btn_pending_invitations);

        layoutFamilyCircle = findViewById(R.id.layout_family_circle);
        layoutEmergencySos = findViewById(R.id.layout_emergency_sos);
    }

    // =========================================================================
    // CLICK LISTENERS
    // =========================================================================

    private void setupListeners() {

        btnToggleService.setOnClickListener(v -> {

            if (isServiceRunning()) {
                stopLocationTrackingService();
            } else {

                if (hasAllPermissions()) {
                    startLocationTrackingService();
                } else {
                    checkAndRequestPermissions();
                }
            }
        });

        btnGrantPermissions.setOnClickListener(v ->
                checkAndRequestPermissions()
        );

        layoutFamilyCircle.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    FamilyMembersActivity.class
            );

            startActivity(intent);
        });

        layoutEmergencySos.setOnClickListener(v -> {

            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Emergency SOS")
                    .setMessage(
                            "Send an emergency alert with your current location?"
                    )
                    .setNegativeButton(
                            "Cancel",
                            null
                    )
                    .setPositiveButton(
                            "Send SOS",
                            (dialog, which) -> sendEmergencyAlert()
                    )
                    .show();
        });

        btnPendingInvitations.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    PendingInvitationsActivity.class
            );

            startActivity(intent);
        });

        btnSignOut.setOnClickListener(v -> {

            if (isServiceRunning()) {
                stopLocationTrackingService();
            }

            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(
                    MainActivity.this,
                    LoginActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    // =========================================================================
    // DASHBOARD FAMILY MEMBERS
    // =========================================================================

    private void loadDashboardFamilyMembers() {

        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String currentUid =
                mAuth.getCurrentUser().getUid();

        db.collection("familyMembers")
                .whereEqualTo("user1Uid", currentUid)
                .get()
                .addOnSuccessListener(user1Snapshot -> {

                    db.collection("familyMembers")
                            .whereEqualTo("user2Uid", currentUid)
                            .get()
                            .addOnSuccessListener(user2Snapshot -> {

                                List<DocumentSnapshot> familyDocuments =
                                        new ArrayList<>();

                                familyDocuments.addAll(
                                        user1Snapshot.getDocuments()
                                );

                                familyDocuments.addAll(
                                        user2Snapshot.getDocuments()
                                );

                                updateDashboardFamilyCircle(
                                        familyDocuments,
                                        currentUid
                                );
                            })
                            .addOnFailureListener(e ->
                                    showFamilyLoadError()
                            );
                })
                .addOnFailureListener(e ->
                        showFamilyLoadError()
                );
    }

    private void updateDashboardFamilyCircle(
            List<DocumentSnapshot> familyDocuments,
            String currentUid) {

        if (!(layoutFamilyCircle instanceof LinearLayout)) {
            return;
        }

        LinearLayout familyLayout =
                (LinearLayout) layoutFamilyCircle;

        /*
         * Existing XML structure:
         *
         * 0 = Header
         * 1 = Subtitle
         * 2+ = Dummy members
         *
         * Remove the hard-coded dummy members.
         */
        while (familyLayout.getChildCount() > 2) {

            familyLayout.removeViewAt(2);
        }

        TextView activeCountView = null;

        if (familyLayout.getChildCount() > 0) {

            View header =
                    familyLayout.getChildAt(0);

            if (header instanceof LinearLayout) {

                LinearLayout headerLayout =
                        (LinearLayout) header;

                if (headerLayout.getChildCount() > 1) {

                    View possibleCount =
                            headerLayout.getChildAt(1);

                    if (possibleCount instanceof TextView) {

                        activeCountView =
                                (TextView) possibleCount;
                    }
                }
            }
        }

        if (familyDocuments.isEmpty()) {

            if (activeCountView != null) {

                activeCountView.setText(
                        "0 Active"
                );
            }

            TextView emptyView =
                    new TextView(this);

            emptyView.setText(
                    "No family members connected yet"
            );

           emptyView.setTextColor(
        android.graphics.Color.parseColor("#B8C8E5")
);

            emptyView.setTextSize(13);

            emptyView.setPadding(
                    0,
                    24,
                    0,
                    8
            );

            familyLayout.addView(emptyView);

            return;
        }

        /*
         * Avoid displaying the same family document twice.
         */
        Set<String> addedMemberUids =
                new HashSet<>();

        int activeMembers = 0;

        for (DocumentSnapshot document :
                familyDocuments) {

            String memberUid;

            String memberEmail;

            String status;

            if (currentUid.equals(
                    document.getString("user1Uid"))) {

                memberUid =
                        document.getString("user2Uid");

                memberEmail =
                        document.getString("user2Email");

            } else {

                memberUid =
                        document.getString("user1Uid");

                memberEmail =
                        document.getString("user1Email");
            }

            status =
                    document.getString("status");

            if (memberUid == null) {
                continue;
            }

            if (addedMemberUids.contains(memberUid)) {
                continue;
            }

            addedMemberUids.add(memberUid);

            if ("active".equalsIgnoreCase(status)) {
                activeMembers++;
            }

            loadMemberLocationAndAddCard(
                    familyLayout,
                    memberUid,
                    memberEmail,
                    status
            );
        }

        if (activeCountView != null) {

            activeCountView.setText(
                    activeMembers + " Active"
            );
        }
    }

    private void loadMemberLocationAndAddCard(
            LinearLayout familyLayout,
            String memberUid,
            String memberEmail,
            String familyStatus) {

        db.collection("users")
                .document(memberUid)
                .get()
                .addOnSuccessListener(userDocument -> {

                    Double latitude =
                            userDocument.getDouble("latitude");

                    Double longitude =
                            userDocument.getDouble("longitude");

                    String deviceStatus =
                            userDocument.getString(
                                    "status"
                            );

                    if (deviceStatus == null) {

                        deviceStatus =
                                userDocument.getString(
                                        "device_status"
                                );
                    }

                    boolean locationAvailable =
                            latitude != null
                                    && longitude != null;

                    addDashboardMemberCard(
                            familyLayout,
                            memberUid,
                            memberEmail,
                            familyStatus,
                            deviceStatus,
                            latitude,
                            longitude,
                            locationAvailable
                    );
                })
                .addOnFailureListener(e -> {

                    addDashboardMemberCard(
                            familyLayout,
                            memberUid,
                            memberEmail,
                            familyStatus,
                            null,
                            null,
                            null,
                            false
                    );
                });
    }

    private void addDashboardMemberCard(
            LinearLayout familyLayout,
            String memberUid,
            String memberEmail,
            String familyStatus,
            String deviceStatus,
            Double latitude,
            Double longitude,
            boolean locationAvailable) {

        LinearLayout memberLayout =
                new LinearLayout(this);

        memberLayout.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        memberLayout.setOrientation(
                LinearLayout.HORIZONTAL
        );

        memberLayout.setGravity(
                Gravity.CENTER_VERTICAL
        );

        memberLayout.setPadding(
                0,
                18,
                0,
                0
        );

        // Initial letter
        TextView avatar =
                new TextView(this);

        avatar.setLayoutParams(
                new LinearLayout.LayoutParams(
                        44,
                        44
                )
        );

        avatar.setGravity(
                Gravity.CENTER
        );

        avatar.setText(
                getInitial(memberEmail)
        );

      avatar.setTextColor(
        android.graphics.Color.parseColor("#7CEBFF")
        );
        avatar.setTextSize(17);

        // Premium cyan avatar text
avatar.setTextColor(
        android.graphics.Color.parseColor("#7CEBFF")
);

// Transparent blue glass background
avatar.setBackgroundColor(
        android.graphics.Color.parseColor("#263D79B8")
);

        // Information container
        LinearLayout infoLayout =
                new LinearLayout(this);

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        infoParams.setMargins(
                12,
                0,
                8,
                0
        );

        infoLayout.setLayoutParams(
                infoParams
        );

        infoLayout.setOrientation(
                LinearLayout.VERTICAL
        );

        TextView name =
                new TextView(this);

        name.setText(
                getDisplayName(memberEmail)
        );

        name.setTextColor(
        android.graphics.Color.parseColor("#FFFFFF")
);

        name.setTextSize(14);

        name.setTextSize(
                14
        );

        name.setTypeface(
                null,
                android.graphics.Typeface.BOLD
        );

        TextView details =
                new TextView(this);

        String statusText;

        if ("active".equalsIgnoreCase(familyStatus)) {

            if (locationAvailable) {

                statusText =
                        "Connected • Location available";

            } else {

                statusText =
                        "Connected • Location unavailable";
            }

        } else {

            statusText =
                    "Not active";
        }

        details.setText(
                statusText
        );

        details.setTextColor(
        android.graphics.Color.parseColor("#B8C8E5")
);

        details.setTextSize(11);

        details.setPadding(
                0,
                2,
                0,
                0
        );

        infoLayout.addView(name);
        infoLayout.addView(details);

        // Right side
        LinearLayout rightLayout =
                new LinearLayout(this);

        rightLayout.setOrientation(
                LinearLayout.VERTICAL
        );

        rightLayout.setGravity(
                Gravity.CENTER_HORIZONTAL
        );

        TextView onlineStatus =
                new TextView(this);

        boolean online =
                "active".equalsIgnoreCase(familyStatus)
                        && (
                        deviceStatus == null
                                || "active".equalsIgnoreCase(
                                deviceStatus
                        )
                );

        onlineStatus.setText(
                online ? "● Online" : "● Offline"
        );

       onlineStatus.setTextColor(
        online
                ? android.graphics.Color.parseColor("#54E6C1")
                : android.graphics.Color.parseColor("#AAB9D4")
);

        onlineStatus.setTextSize(11);

        rightLayout.addView(
                onlineStatus
        );

        if (locationAvailable) {

            TextView viewLocation =
                    new TextView(this);

            viewLocation.setText(
                    "View Location"
            );

            viewLocation.setTextColor(
        android.graphics.Color.parseColor("#61DDF0")
);
            viewLocation.setTextSize(11);

            viewLocation.setPadding(
                    0,
                    6,
                    0,
                    0
            );

            final double finalLatitude =
                    latitude;

            final double finalLongitude =
                    longitude;

            viewLocation.setOnClickListener(
                    v -> openLocationOnMap(
                            finalLatitude,
                            finalLongitude
                    )
            );

            rightLayout.addView(
                    viewLocation
            );
        }

        memberLayout.addView(avatar);
        memberLayout.addView(infoLayout);
        memberLayout.addView(rightLayout);

        familyLayout.addView(
                memberLayout
        );
    }

    private String getDisplayName(
            String email) {

        if (email == null || email.trim().isEmpty()) {
            return "Family Member";
        }

        String localPart =
                email.substring(
                        0,
                        email.indexOf("@") > 0
                                ? email.indexOf("@")
                                : email.length()
                );

        if (localPart.isEmpty()) {
            return "Family Member";
        }

        return localPart;
    }

    private String getInitial(
            String email) {

        String name =
                getDisplayName(email);

        return name.substring(
                0,
                1
        ).toUpperCase();
    }

    private void openLocationOnMap(
            double latitude,
            double longitude) {

        Uri uri =
                Uri.parse(
                        "geo:"
                                + latitude
                                + ","
                                + longitude
                                + "?q="
                                + latitude
                                + ","
                                + longitude
                );

        Intent intent =
                new Intent(
                        Intent.ACTION_VIEW,
                        uri
                );

        try {

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "No map application available",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showFamilyLoadError() {

        Toast.makeText(
                this,
                "Unable to load family members",
                Toast.LENGTH_SHORT
        ).show();
    }

    // =========================================================================
    // PERMISSION CHECKS
    // =========================================================================

    private boolean hasPermission(String permission) {

        return ContextCompat.checkSelfPermission(
                this,
                permission
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasFineLocationPermission() {

        return hasPermission(
                Manifest.permission.ACCESS_FINE_LOCATION
        );
    }

    private boolean hasCoarseLocationPermission() {

        return hasPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION
        );
    }

    private boolean hasPhoneStatePermission() {

        return hasPermission(
                Manifest.permission.READ_PHONE_STATE
        );
    }

    private boolean hasNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            return hasPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            );
        }

        return true;
    }

    private boolean hasBackgroundLocationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            return hasPermission(
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
            );
        }

        return true;
    }

    private boolean hasInitialPermissions() {

        return hasFineLocationPermission()
                && hasCoarseLocationPermission()
                && hasPhoneStatePermission()
                && hasNotificationPermission();
    }

    private boolean hasAllPermissions() {

        return hasInitialPermissions()
                && hasBackgroundLocationPermission();
    }

    // =========================================================================
    // PERMISSION WORKFLOW
    // =========================================================================

    private void checkAndRequestPermissions() {

        if (!hasInitialPermissions()) {

            List<String> permissionsNeeded =
                    new ArrayList<>();

            if (!hasFineLocationPermission()) {

                permissionsNeeded.add(
                        Manifest.permission.ACCESS_FINE_LOCATION
                );
            }

            if (!hasCoarseLocationPermission()) {

                permissionsNeeded.add(
                        Manifest.permission.ACCESS_COARSE_LOCATION
                );
            }

            if (!hasPhoneStatePermission()) {

                permissionsNeeded.add(
                        Manifest.permission.READ_PHONE_STATE
                );
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && !hasNotificationPermission()) {

                permissionsNeeded.add(
                        Manifest.permission.POST_NOTIFICATIONS
                );
            }

            if (!permissionsNeeded.isEmpty()) {

                initialPermissionsLauncher.launch(
                        permissionsNeeded.toArray(
                                new String[0]
                        )
                );
            }

        } else if (!hasBackgroundLocationPermission()) {

            promptForBackgroundLocation();

        } else {

            startLocationTrackingService();
        }
    }

    private void onInitialPermissionsResult(
            Map<String, Boolean> results) {

        boolean fineGranted =
                hasFineLocationPermission();

        boolean phoneGranted =
                hasPhoneStatePermission();

        boolean notificationGranted =
                hasNotificationPermission();

        updateUI();

        if (!fineGranted) {

            handlePermissionDenied(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    getString(
                            R.string.permission_fine_location_title
                    ),
                    getString(
                            R.string.permission_fine_location_rationale
                    )
            );

            return;
        }

        if (!phoneGranted) {

            showInformationalDialog(
                    getString(
                            R.string.permission_phone_state_title
                    ),
                    getString(
                            R.string.permission_phone_state_warning
                    )
            );
        }

        if (!notificationGranted) {

            showInformationalDialog(
                    getString(
                            R.string.permission_notification_title
                    ),
                    getString(
                            R.string.permission_notification_warning
                    )
            );
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && !hasBackgroundLocationPermission()) {

            promptForBackgroundLocation();

        } else {

            startLocationTrackingService();
        }
    }

    private void promptForBackgroundLocation() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || hasBackgroundLocationPermission()) {

            startLocationTrackingService();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(
                        R.string.dialog_background_location_title
                )
                .setMessage(
                        R.string.dialog_background_location_message
                )
                .setCancelable(false)
                .setPositiveButton(
                        R.string.btn_continue,
                        (dialog, which) ->
                                backgroundLocationLauncher.launch(
                                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                                )
                )
                .setNegativeButton(
                        R.string.btn_not_now,
                        (dialog, which) -> {

                            dialog.dismiss();

                            showInformationalDialog(
                                    getString(
                                            R.string.background_location_skipped_title
                                    ),
                                    getString(
                                            R.string.background_location_skipped_message
                                    )
                            );

                            updateUI();
                        }
                )
                .show();
    }

    private void onBackgroundLocationResult(
            boolean isGranted) {

        updateUI();

        if (isGranted) {

            Toast.makeText(
                    this,
                    R.string.all_permissions_granted_toast,
                    Toast.LENGTH_SHORT
            ).show();

            startLocationTrackingService();

        } else {

            handlePermissionDenied(
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                    getString(
                            R.string.permission_background_denied_title
                    ),
                    getString(
                            R.string.permission_background_denied_message
                    )
            );
        }
    }

    // =========================================================================
    // PERMISSION DENIAL
    // =========================================================================

    private void handlePermissionDenied(
            @NonNull String permission,
            @NonNull String title,
            @NonNull String rationale) {

        boolean shouldShowRationale =
                ActivityCompat.shouldShowRequestPermissionRationale(
                        this,
                        permission
                );

        AlertDialog.Builder builder =
                new AlertDialog.Builder(this)
                        .setTitle(title)
                        .setCancelable(false);

        if (shouldShowRationale) {

            builder.setMessage(rationale)
                    .setPositiveButton(
                            R.string.btn_try_again,
                            (dialog, which) ->
                                    checkAndRequestPermissions()
                    )
                    .setNegativeButton(
                            R.string.btn_cancel,
                            (dialog, which) ->
                                    dialog.dismiss()
                    );

        } else {

            String settingsMessage =
                    rationale
                            + "\n\n"
                            + getString(
                            R.string.permission_enable_in_settings_prompt
                    );

            builder.setMessage(settingsMessage)
                    .setPositiveButton(
                            R.string.btn_open_settings,
                            (dialog, which) ->
                                    openAppSettings()
                    )
                    .setNegativeButton(
                            R.string.btn_cancel,
                            (dialog, which) ->
                                    dialog.dismiss()
                    );
        }

        builder.show();
    }

    private void showInformationalDialog(
            String title,
            String message) {

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        android.R.string.ok,
                        (dialog, which) ->
                                dialog.dismiss()
                )
                .show();
    }

    private void openAppSettings() {

        Intent intent =
                new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                );

        Uri uri =
                Uri.fromParts(
                        "package",
                        getPackageName(),
                        null
                );

        intent.setData(uri);

        startActivity(intent);
    }

    // =========================================================================
    // PROTECTION SERVICE
    // =========================================================================

    private void startLocationTrackingService() {

        if (!hasAllPermissions()) {

            checkAndRequestPermissions();
            return;
        }

        Intent serviceIntent =
                new Intent(
                        this,
                        LocationTrackingService.class
                );

        ContextCompat.startForegroundService(
                this,
                serviceIntent
        );

        LocationTrackingService.isRunning = true;

        updateUI();

        Toast.makeText(
                this,
                R.string.service_started_toast,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void stopLocationTrackingService() {

        Intent serviceIntent =
                new Intent(
                        this,
                        LocationTrackingService.class
                );

        stopService(serviceIntent);

        LocationTrackingService.isRunning = false;

        updateUI();

        Toast.makeText(
                this,
                R.string.service_stopped_toast,
                Toast.LENGTH_SHORT
        ).show();
    }

    private boolean isServiceRunning() {

        return LocationTrackingService.isRunning;
    }

    // =========================================================================
    // UI
    // =========================================================================

    private void updateUI() {

        boolean serviceActive =
                isServiceRunning();

        if (serviceActive) {

            tvServiceStatus.setText(
                    R.string.status_service_active
            );

            tvServiceStatus.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.status_active
                    )
            );

            btnToggleService.setText(
                    R.string.btn_stop_protection
            );

        } else {

            tvServiceStatus.setText(
                    R.string.status_service_inactive
            );

            tvServiceStatus.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.status_inactive
                    )
            );

            btnToggleService.setText(
                    R.string.btn_start_protection
            );
        }

        setPermissionBadge(
                tvLocationStatus,
                hasFineLocationPermission(),
                R.string.perm_fine_location
        );

        setPermissionBadge(
                tvBackgroundStatus,
                hasBackgroundLocationPermission(),
                R.string.perm_background_location
        );

        setPermissionBadge(
                tvPhoneStatus,
                hasPhoneStatePermission(),
                R.string.perm_phone_state
        );

        setPermissionBadge(
                tvNotificationStatus,
                hasNotificationPermission(),
                R.string.perm_notifications
        );

        btnGrantPermissions.setVisibility(
                hasAllPermissions()
                        ? Button.GONE
                        : Button.VISIBLE
        );
    }

    private void setPermissionBadge(
            TextView textView,
            boolean granted,
            int labelResId) {

        String label =
                getString(labelResId);

        if (granted) {

            textView.setText(
                    getString(
                            R.string.badge_granted,
                            label
                    )
            );

            textView.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.status_active
                    )
            );

        } else {

            textView.setText(
                    getString(
                            R.string.badge_missing,
                            label
                    )
            );

            textView.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.status_inactive
                    )
            );
        }
    }

    // =========================================================================
    // EMERGENCY SOS
    // =========================================================================

    private void sendEmergencyAlert() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please login again",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String userId =
                FirebaseAuth.getInstance()
                        .getCurrentUser()
                        .getUid();

        String userEmail =
                FirebaseAuth.getInstance()
                        .getCurrentUser()
                        .getEmail();

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(userDocument -> {

                    Map<String, Object> alert =
                            new HashMap<>();

                    alert.put(
                            "userId",
                            userId
                    );

                    alert.put(
                            "userEmail",
                            userEmail
                    );

                    alert.put(
                            "status",
                            "active"
                    );

                    alert.put(
                            "createdAt",
                            FieldValue.serverTimestamp()
                    );

                    if (userDocument.contains("latitude")) {

                        alert.put(
                                "latitude",
                                userDocument.getDouble(
                                        "latitude"
                                )
                        );
                    }

                    if (userDocument.contains("longitude")) {

                        alert.put(
                                "longitude",
                                userDocument.getDouble(
                                        "longitude"
                                )
                        );
                    }

                    db.collection("emergencyAlerts")
                            .add(alert)
                            .addOnSuccessListener(
                                    documentReference -> {

                                        Toast.makeText(
                                                this,
                                                "Emergency SOS sent",
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                            )
                            .addOnFailureListener(e -> {

                                Toast.makeText(
                                        this,
                                        "Failed to send SOS: "
                                                + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Unable to get your latest location: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
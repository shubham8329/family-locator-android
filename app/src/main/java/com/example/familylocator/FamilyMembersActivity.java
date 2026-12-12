package com.example.familylocator;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class FamilyMembersActivity extends AppCompatActivity {

    private EditText etMemberName;
    private EditText etMemberEmail;
    private Button btnAddMember;

    private LinearLayout familyMembersContainer;
    private TextView tvNoFamilyMembers;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_members);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etMemberName =
                findViewById(R.id.et_member_name);

        etMemberEmail =
                findViewById(R.id.et_member_email);

        btnAddMember =
                findViewById(R.id.btn_add_member);

        familyMembersContainer =
                findViewById(R.id.family_members_container);

        tvNoFamilyMembers =
                findViewById(R.id.tv_no_family_members);

        btnAddMember.setOnClickListener(
                v -> sendInvitation()
        );

        loadFamilyMembers();
    }

    private void loadFamilyMembers() {

        if (mAuth.getCurrentUser() == null) {
            showNoFamilyMembers("Please login again");
            return;
        }

        String currentUid =
                mAuth.getCurrentUser().getUid();

        db.collection("familyMembers")
                .whereEqualTo("user1Uid", currentUid)
                .get()
                .addOnSuccessListener(user1Snapshot -> {

                    db.collection("familyMembers")
                            .whereEqualTo(
                                    "user2Uid",
                                    currentUid
                            )
                            .get()
                            .addOnSuccessListener(user2Snapshot -> {

                                familyMembersContainer
                                        .removeAllViews();

                                int totalMembers =
                                        user1Snapshot.size()
                                                + user2Snapshot.size();

                                if (totalMembers == 0) {
                                    showNoFamilyMembers(
                                            "No family members yet"
                                    );
                                    return;
                                }

                                tvNoFamilyMembers.setVisibility(
                                        TextView.GONE
                                );

                                user1Snapshot.getDocuments()
                                        .forEach(document -> {

                                            String memberUid =
                                                    document.getString(
                                                            "user2Uid"
                                                    );

                                            String memberEmail =
                                                    document.getString(
                                                            "user2Email"
                                                    );

                                            addFamilyMemberCard(
                                                    memberUid,
                                                    memberEmail
                                            );
                                        });

                                user2Snapshot.getDocuments()
                                        .forEach(document -> {

                                            String memberUid =
                                                    document.getString(
                                                            "user1Uid"
                                                    );

                                            String memberEmail =
                                                    document.getString(
                                                            "user1Email"
                                                    );

                                            addFamilyMemberCard(
                                                    memberUid,
                                                    memberEmail
                                            );
                                        });
                            })
                            .addOnFailureListener(e ->
                                    showNoFamilyMembers(
                                            "Unable to load family members"
                                    )
                            );
                })
                .addOnFailureListener(e ->
                        showNoFamilyMembers(
                                "Unable to load family members"
                        )
                );
    }

    private void addFamilyMemberCard(
            String memberUid,
            String memberEmail) {

        LinearLayout card =
                new LinearLayout(this);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                24,
                24,
                24,
                24
        );

        android.graphics.drawable.GradientDrawable cardBackground = new android.graphics.drawable.GradientDrawable();
        cardBackground.setColor(Color.WHITE);
        cardBackground.setCornerRadius(28f);
        cardBackground.setStroke(1, Color.rgb(225, 234, 245));
        card.setBackground(cardBackground);
        card.setElevation(5f);

        TextView name =
                new TextView(this);

        name.setText(
                "Family Member"
        );

        name.setTextSize(18);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(Color.rgb(26, 27, 30));
        name.setPadding(0, 0, 0, 8);

        TextView email =
                new TextView(this);

        email.setText(
                memberEmail == null
                        ? "Email unavailable"
                        : memberEmail
        );

        email.setTextSize(14);
        email.setTextColor(Color.rgb(104, 112, 125));
        email.setPadding(0, 0, 0, 14);

        TextView status =
                new TextView(this);

        status.setText(
                "Loading location..."
        );

        status.setTextSize(13);
        status.setTextColor(Color.rgb(22, 125, 85));
        status.setPadding(12, 8, 12, 8);
        android.graphics.drawable.GradientDrawable statusBackground = new android.graphics.drawable.GradientDrawable();
        statusBackground.setColor(Color.rgb(232, 248, 239));
        statusBackground.setCornerRadius(22f);
        status.setBackground(statusBackground);

        TextView location =
                new TextView(this);

        location.setText(
                "Location: Loading..."
        );

        location.setTextSize(14);
        location.setTextColor(Color.rgb(35, 73, 125));
        location.setPadding(16, 14, 16, 14);
        android.graphics.drawable.GradientDrawable locationBackground = new android.graphics.drawable.GradientDrawable();
        locationBackground.setColor(Color.rgb(239, 246, 255));
        locationBackground.setCornerRadius(18f);
        locationBackground.setStroke(1, Color.rgb(219, 234, 254));
        location.setBackground(locationBackground);

        Button viewLocationButton =
                new Button(this);

        viewLocationButton.setText(
                "View Map"
        );

        viewLocationButton.setEnabled(false);
        viewLocationButton.setTransformationMethod(null);
        viewLocationButton.setTextColor(Color.WHITE);
        viewLocationButton.setTextSize(15);
        viewLocationButton.setTypeface(null, android.graphics.Typeface.BOLD);
        viewLocationButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(37, 99, 235)));

        card.addView(name);
        card.addView(email);
        card.addView(status);
        card.addView(location);
        card.addView(viewLocationButton);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                0,
                0,
                0,
                16
        );

        familyMembersContainer.addView(
                card,
                params
        );

        if (memberUid == null
                || memberUid.trim().isEmpty()) {

            status.setText(
                    "Location unavailable"
            );

            location.setText(
                    "Location: No member ID"
            );

            return;
        }

        db.collection("users")
                .document(memberUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {

                        status.setText(
                                "Device not connected"
                        );

                        location.setText(
                                "Location: Not available"
                        );

                        return;
                    }

                    String deviceStatus =
                            document.getString(
                                    "device_status"
                            );

                    Double latitude =
                            document.getDouble(
                                    "latitude"
                            );

                    Double longitude =
                            document.getDouble(
                                    "longitude"
                            );

                    if (deviceStatus != null) {

                        status.setText(
                                "● " + deviceStatus
                        );

                    } else {

                        status.setText(
                                "● Connected"
                        );
                    }

                    if (latitude != null
                            && longitude != null) {

                        location.setText(
                                "Location: "
                                        + latitude
                                        + ", "
                                        + longitude
                        );

                        viewLocationButton.setEnabled(
                                true
                        );

                        viewLocationButton.setOnClickListener(
                                v -> {

                                    String mapUrl =
                                            "https://www.google.com/maps/search/?api=1&query="
                                                    + latitude
                                                    + ","
                                                    + longitude;

                                    android.content.Intent intent =
                                            new android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(
                                                            mapUrl
                                                    )
                                            );

                                    startActivity(intent);
                                }
                        );

                    } else {

                        location.setText(
                                "Location: Not available"
                        );
                    }
                })
                .addOnFailureListener(e -> {

                    status.setText(
                            "Unable to load device"
                    );

                    location.setText(
                            "Location: Unavailable"
                    );
                });
    }

    private void showNoFamilyMembers(
            String message) {

        familyMembersContainer.removeAllViews();

        tvNoFamilyMembers.setText(
                message
        );

        tvNoFamilyMembers.setVisibility(
                TextView.VISIBLE
        );
    }

    private void sendInvitation() {

        String memberName =
                etMemberName.getText().toString().trim();

        String memberEmail =
                etMemberEmail.getText().toString().trim()
                        .toLowerCase();

        if (TextUtils.isEmpty(memberName)) {
            etMemberName.setError(
                    "Enter family member name"
            );
            etMemberName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(memberEmail)) {
            etMemberEmail.setError(
                    "Enter family member email"
            );
            etMemberEmail.requestFocus();
            return;
        }

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please login again",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String senderUid =
                mAuth.getCurrentUser().getUid();

        String senderEmail =
                mAuth.getCurrentUser().getEmail();

        if (senderEmail != null
                && senderEmail.equalsIgnoreCase(memberEmail)) {

            Toast.makeText(
                    this,
                    "You cannot invite yourself",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        btnAddMember.setEnabled(false);

        Map<String, Object> invitation =
                new HashMap<>();

        invitation.put(
                "senderUid",
                senderUid
        );

        invitation.put(
                "senderEmail",
                senderEmail
        );

        invitation.put(
                "recipientEmail",
                memberEmail
        );

        invitation.put(
                "recipientName",
                memberName
        );

        invitation.put(
                "status",
                "pending"
        );

        invitation.put(
                "createdAt",
                System.currentTimeMillis()
        );

        db.collection("invitations")
                .add(invitation)
                .addOnSuccessListener(
                        documentReference -> {

                            btnAddMember.setEnabled(
                                    true
                            );

                            Toast.makeText(
                                    this,
                                    "Invitation sent",
                                    Toast.LENGTH_SHORT
                            ).show();

                            etMemberName.setText("");
                            etMemberEmail.setText("");
                        }
                )
                .addOnFailureListener(e -> {

                    btnAddMember.setEnabled(
                            true
                    );

                    Toast.makeText(
                            this,
                            "Failed to send invitation: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}

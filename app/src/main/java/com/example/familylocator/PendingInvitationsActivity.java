package com.example.familylocator;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class PendingInvitationsActivity extends AppCompatActivity {

    private LinearLayout invitationsContainer;
    private TextView tvEmptyInvitations;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pending_invitations);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        invitationsContainer =
                findViewById(R.id.invitations_container);

        tvEmptyInvitations =
                findViewById(R.id.tv_empty_invitations);

        loadPendingInvitations();
    }

    private void loadPendingInvitations() {

        if (mAuth.getCurrentUser() == null
                || mAuth.getCurrentUser().getEmail() == null) {

            tvEmptyInvitations.setText(
                    "Please login again"
            );

            tvEmptyInvitations.setVisibility(
                    TextView.VISIBLE
            );

            return;
        }

        String email = mAuth.getCurrentUser()
                .getEmail()
                .trim()
                .toLowerCase();

        db.collection("invitations")
                .whereEqualTo("recipientEmail", email)
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    invitationsContainer.removeAllViews();

                    if (querySnapshot.isEmpty()) {

                        tvEmptyInvitations.setText(
                                "No pending invitations"
                        );

                        tvEmptyInvitations.setVisibility(
                                TextView.VISIBLE
                        );

                        return;
                    }

                    tvEmptyInvitations.setVisibility(
                            TextView.GONE
                    );

                    querySnapshot.getDocuments()
                            .forEach(document -> {

                                String senderEmail =
                                        document.getString(
                                                "senderEmail"
                                        );

                                String recipientName =
                                        document.getString(
                                                "recipientName"
                                        );

                                String invitationId =
                                        document.getId();

                                addInvitationCard(
                                        invitationId,
                                        senderEmail,
                                        recipientName
                                );
                            });
                })
                .addOnFailureListener(e -> {

                    tvEmptyInvitations.setText(
                            "Unable to load invitations"
                    );

                    tvEmptyInvitations.setVisibility(
                            TextView.VISIBLE
                    );
                });
    }

    private void addInvitationCard(
            String invitationId,
            String senderEmail,
            String recipientName) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                24,
                24,
                24,
                24
        );

        card.setBackgroundResource(
                android.R.drawable.dialog_holo_light_frame
        );

        TextView title = new TextView(this);

        title.setText(
                "Family Invitation"
        );

        title.setTextSize(19);
        title.setTextColor(
                android.graphics.Color.parseColor("#FFFFFF")
        );
        title.setTypeface(
        null,
                android.graphics.Typeface.BOLD
        );
        title.setGravity(Gravity.START);

        TextView details = new TextView(this);

        details.setText(
                "From: "
                        + (senderEmail == null
                        ? "Unknown"
                        : senderEmail)
                        + "\nFor: "
                        + (recipientName == null
                        ? "You"
                        : recipientName)
        );

        details.setTextSize(14);
        details.setTextColor(
                android.graphics.Color.parseColor("#B8C8E5")
        );
        details.setPadding(0, 12, 0, 8);

        LinearLayout buttonsLayout =
                new LinearLayout(this);

        buttonsLayout.setOrientation(
                LinearLayout.HORIZONTAL
        );

        buttonsLayout.setGravity(
                Gravity.END
        );

        Button btnAccept = new Button(this);
        btnAccept.setText("Accept");
        btnAccept.setTextColor(
                android.graphics.Color.parseColor("#FFFFFF")
        );
        btnAccept.setTextSize(14);
        btnAccept.setAllCaps(false);
        btnAccept.setBackgroundTintList(
   android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#2878D0")
                )
);

Button btnReject = new Button(this);
btnReject.setText("Reject");
btnReject.setTextColor(
        android.graphics.Color.parseColor("#FFB4B4")
);
btnReject.setTextSize(14);
btnReject.setAllCaps(false);
btnReject.setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#493047")
        )
);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.setMargins(
                12,
                16,
                0,
                0
        );

        btnAccept.setLayoutParams(
                new LinearLayout.LayoutParams(buttonParams)
        );

        btnReject.setLayoutParams(
                new LinearLayout.LayoutParams(buttonParams)
        );

        buttonsLayout.addView(btnReject);
        buttonsLayout.addView(btnAccept);

        card.addView(title);
        card.addView(details);
        card.addView(buttonsLayout);

        invitationsContainer.addView(card);

        LinearLayout.LayoutParams cardParams =
                (LinearLayout.LayoutParams)
                        card.getLayoutParams();

        cardParams.setMargins(
                0,
                0,
                0,
                20
        );

        card.setLayoutParams(cardParams);

        btnAccept.setOnClickListener(v ->
                updateInvitationStatus(
                        invitationId,
                        "accepted"
                )
        );

        btnReject.setOnClickListener(v ->
                updateInvitationStatus(
                        invitationId,
                        "rejected"
                )
        );
    }

    private void updateInvitationStatus(
        String invitationId,
        String newStatus) {

    if (newStatus.equals("rejected")) {

        db.collection("invitations")
                .document(invitationId)
                .update("status", "rejected")
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Invitation rejected",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadPendingInvitations();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Failed to reject invitation: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

        return;
    }

    // =========================================================
    // ACCEPT INVITATION
    // =========================================================

    db.collection("invitations")
            .document(invitationId)
            .get()
            .addOnSuccessListener(invitationDocument -> {

                if (!invitationDocument.exists()) {

                    Toast.makeText(
                            this,
                            "Invitation no longer exists",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                String senderUid =
                        invitationDocument.getString("senderUid");

                String senderEmail =
                        invitationDocument.getString("senderEmail");

                String recipientEmail =
                        invitationDocument.getString("recipientEmail");

                if (senderUid == null
                        || senderEmail == null
                        || recipientEmail == null) {

                    Toast.makeText(
                            this,
                            "Invitation data is incomplete",
                            Toast.LENGTH_LONG
                    ).show();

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

                String recipientUid =
                        mAuth.getCurrentUser().getUid();

                // Create a unique relationship ID.
                String familyId =
                        senderUid + "_" + recipientUid;

                java.util.Map<String, Object> familyData =
                        new java.util.HashMap<>();

                familyData.put(
                        "user1Uid",
                        senderUid
                );

                familyData.put(
                        "user1Email",
                        senderEmail
                );

                familyData.put(
                        "user2Uid",
                        recipientUid
                );

                familyData.put(
                        "user2Email",
                        recipientEmail
                );

                familyData.put(
                        "status",
                        "active"
                );

                familyData.put(
                        "createdAt",
                        com.google.firebase.firestore.FieldValue.serverTimestamp()
                );

                db.collection("familyMembers")
                        .document(familyId)
                        .set(familyData)
                        .addOnSuccessListener(unused -> {

                            // Only mark invitation accepted
                            // after family membership is created.
                            db.collection("invitations")
                                    .document(invitationId)
                                    .update(
                                            "status",
                                            "accepted"
                                    )
                                    .addOnSuccessListener(unused2 -> {

                                        Toast.makeText(
                                                this,
                                                "Invitation accepted",
                                                Toast.LENGTH_SHORT
                                        ).show();

                                        loadPendingInvitations();
                                    })
                                    .addOnFailureListener(e -> {

                                        Toast.makeText(
                                                this,
                                                "Family added, but invitation update failed: "
                                                        + e.getMessage(),
                                                Toast.LENGTH_LONG
                                        ).show();
                                    });
                        })
                        .addOnFailureListener(e -> {

                            Toast.makeText(
                                    this,
                                    "Failed to create family connection: "
                                            + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        });
            })
            .addOnFailureListener(e -> {

                Toast.makeText(
                        this,
                        "Failed to read invitation: "
                                + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            });
        }
}
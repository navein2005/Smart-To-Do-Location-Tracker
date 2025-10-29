package com.example.smart_to_do_location_tracker;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final String TAG = "ForgotPasswordActivity";

    private TextInputEditText etEmail;
    private Button btnSendResetLink;
    private TextView tvGoToLogin;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        mAuth = FirebaseAuth.getInstance();

        etEmail = findViewById(R.id.edit_text_email);
        btnSendResetLink = findViewById(R.id.button_send_reset_link);
        tvGoToLogin = findViewById(R.id.text_view_go_to_login);

        // Set click listener for the "Send Reset Link" button
        btnSendResetLink.setOnClickListener(v -> sendPasswordResetEmail());

        // Set click listener for the "Back to Login" text
        tvGoToLogin.setOnClickListener(v -> {
            // Go back to LoginActivity
            startActivity(new Intent(ForgotPasswordActivity.this, LoginActivity.class));
            finish(); // Finish this activity
        });
    }

    private void sendPasswordResetEmail() {
        String email = etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email address.");
            return;
        }

        // Show progress (e.g., disable button)
        btnSendResetLink.setEnabled(false);
        btnSendResetLink.setText("Sending...");

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Password reset email sent successfully.");
                        Toast.makeText(ForgotPasswordActivity.this,
                                "Reset link sent! Please check your email.",
                                Toast.LENGTH_LONG).show();

                        // Send user back to the Login screen
                        startActivity(new Intent(ForgotPasswordActivity.this, LoginActivity.class));
                        finish();

                    } else {
                        Log.w(TAG, "sendPasswordResetEmail:failure", task.getException());
                        Toast.makeText(ForgotPasswordActivity.this,
                                "Failed to send reset email: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();

                        // Re-enable button
                        btnSendResetLink.setEnabled(true);
                        btnSendResetLink.setText("Send Reset Link");
                    }
                });
    }
}


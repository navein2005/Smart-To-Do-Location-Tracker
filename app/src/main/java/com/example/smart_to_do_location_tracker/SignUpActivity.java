package com.example.smart_to_do_location_tracker;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignUpActivity extends AppCompatActivity {

    private static final String TAG = "SignUpActivity";

    private TextInputEditText etEmail, etPassword, etConfirmPassword;
    private Button btnSignUp;
    private TextView tvGoToLogin;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI components
        etEmail = findViewById(R.id.edit_text_email);
        etPassword = findViewById(R.id.edit_text_password);
        etConfirmPassword = findViewById(R.id.edit_text_confirm_password);
        btnSignUp = findViewById(R.id.button_signup);
        tvGoToLogin = findViewById(R.id.text_view_go_to_login);

        // Set click listener for the Sign Up button
        btnSignUp.setOnClickListener(v -> createAccount());

        // Set click listener for the "Log In" text
        tvGoToLogin.setOnClickListener(v -> {
            // Go back to LoginActivity
            startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
            finish(); // Finish this activity
        });
    }

    private void createAccount() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        // --- Input Validation ---
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required.");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required.");
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters.");
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            etConfirmPassword.setError("Please confirm your password.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match.");
            return;
        }

        // --- Firebase Account Creation ---

        // Show progress bar (if you have one)
        // progressBar.setVisibility(View.VISIBLE);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    // progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        // Sign up success
                        Log.d(TAG, "createUserWithEmail:success");
                        FirebaseUser user = mAuth.getCurrentUser();

                        // Send verification email
                        if (user != null) {
                            sendVerificationEmail(user);
                        }

                    } else {
                        // If sign up fails, display a message to the user.
                        Log.w(TAG, "createUserWithEmail:failure", task.getException());
                        Toast.makeText(SignUpActivity.this, "Sign Up Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void sendVerificationEmail(FirebaseUser user) {
        user.sendEmailVerification()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Email verification sent.");
                        Toast.makeText(SignUpActivity.this,
                                "Sign up successful! A verification email has been sent.",
                                Toast.LENGTH_LONG).show();

                        // Sign out the user immediately so they must verify
                        mAuth.signOut();

                        // Send user back to Login screen
                        Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
                        // Clear the activity stack
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();

                    } else {
                        Log.e(TAG, "sendEmailVerification:failure", task.getException());
                        Toast.makeText(SignUpActivity.this,
                                "Sign up succeeded, but failed to send verification email.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}


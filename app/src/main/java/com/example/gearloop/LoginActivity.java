
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail, edtPassword;
    private Button btnLogin;
    private TextView txtBack, txtForgotPassword, txtRegister;
    private ProgressBar progressLogin;

    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        // Connect XML views
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        txtBack = findViewById(R.id.txtBack);
        txtForgotPassword = findViewById(R.id.txtForgotPassword);
        txtRegister = findViewById(R.id.txtRegister);
        progressLogin = findViewById(R.id.progressLogin);

        // Firebase
        firebaseAuth = FirebaseAuth.getInstance();

        usersReference = FirebaseDatabase
                .getInstance()
                .getReference("users");

        // Sign In
        btnLogin.setOnClickListener(v -> loginUser());

        // Return to Welcome
        txtBack.setOnClickListener(v -> finish());

        // Forgot Password
        txtForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ForgotPasswordActivity.class
            );
            startActivity(intent);
        });

        // Register new account
        txtRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    MainActivity.class
            );
            startActivity(intent);
            finish();
        });
    }

    private void loginUser() {

        String email = edtEmail.getText()
                .toString().trim();

        String password = edtPassword.getText()
                .toString();

        // Validate email
        if (TextUtils.isEmpty(email)) {
            edtEmail.setError("Enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Enter a valid email address");
            edtEmail.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            edtPassword.setError("Enter your password");
            edtPassword.requestFocus();
            return;
        }

        setLoading(true);

        // Authenticate with Firebase
        firebaseAuth
                .signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {
                        setLoading(false);

                        Toast.makeText(
                                LoginActivity.this,
                                "Login failed. Check your email and password.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    FirebaseUser user =
                            firebaseAuth.getCurrentUser();

                    if (user == null) {
                        setLoading(false);

                        Toast.makeText(
                                LoginActivity.this,
                                "Unable to load user account.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    loadUserRole(user.getUid());
                });
    }

    private void loadUserRole(String uid) {

        usersReference.child(uid)
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                if (!snapshot.exists()) {
                                    showProfileError(
                                            "User profile not found in Firebase.");
                                    return;
                                }

                                String role = snapshot.child("role")
                                        .getValue(String.class);

                                String name = snapshot.child("name")
                                        .getValue(String.class);

                                if (!"Customer".equals(role)
                                        && !"Owner".equals(role)) {
                                    showProfileError(
                                            "Invalid account role.");
                                    return;
                                }

                                setLoading(false);

                                // Select correct dashboard
                                Intent intent;

                                if ("Owner".equals(role)) {
                                    intent = new Intent(
                                            LoginActivity.this,
                                            OwnerDashboardActivity.class
                                    );
                                } else {
                                    intent = new Intent(
                                            LoginActivity.this,
                                            CustomerDashboardActivity.class
                                    );
                                }

                                // Pass user information
                                intent.putExtra("userRole", role);
                                intent.putExtra(
                                        "userName",
                                        name == null ? "" : name
                                );

                                // Remove Login from back stack
                                intent.setFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK |
                                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                                );

                                startActivity(intent);
                                finish();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                setLoading(false);

                                Toast.makeText(
                                        LoginActivity.this,
                                        "Cannot load profile: "
                                                + error.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                );
    }

    private void showProfileError(String message) {

        setLoading(false);

        // Leave Login ready for another attempt
        firebaseAuth.signOut();

        Toast.makeText(
                LoginActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void setLoading(boolean loading) {

        btnLogin.setEnabled(!loading);

        btnLogin.setText(
                loading ? "Signing in..." : "Sign In"
        );

        progressLogin.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }
}

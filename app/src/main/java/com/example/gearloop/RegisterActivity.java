
package com.example.gearloop;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText edtName;
    private EditText edtEmail;
    private EditText edtCity;
    private EditText edtPassword;
    private EditText edtConfirmPassword;

    private TextView txtSelectedRole;
    private TextView txtLogin;
    private TextView txtBack;

    private Button btnRegister;

    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersReference;

    private String selectedRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        // Connect XML views
        edtName = findViewById(R.id.edtName);
        edtEmail = findViewById(R.id.edtEmail);
        edtCity = findViewById(R.id.edtCity);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword =
                findViewById(R.id.edtConfirmPassword);

        txtSelectedRole = findViewById(R.id.txtSelectedRole);
        txtLogin = findViewById(R.id.txtLogin);
        txtBack = findViewById(R.id.txtBack);

        btnRegister = findViewById(R.id.btnRegister);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();

        usersReference = FirebaseDatabase
                .getInstance()
                .getReference("users");

        // Get role selected on Welcome screen
        SharedPreferences preferences =
                getSharedPreferences("GearLoopPrefs", MODE_PRIVATE);

        selectedRole = preferences.getString("selectedRole", "");

        // Validate role
        if (!"Customer".equals(selectedRole)
                && !"Owner".equals(selectedRole)) {

            Toast.makeText(
                    this,
                    "Please choose a role first.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Display selected role
        if ("Customer".equals(selectedRole)) {
            txtSelectedRole.setText(
                    "Customer — Rent Equipment"
            );
        } else {
            txtSelectedRole.setText(
                    "Owner — List Equipment"
            );
        }

        // Register button
        btnRegister.setOnClickListener(v -> registerUser());

        // Back to Welcome
        txtBack.setOnClickListener(v -> finish());

        // Existing account: open Login
        txtLogin.setOnClickListener(v -> {

            Intent intent = new Intent(
                    RegisterActivity.this,
                    LoginActivity.class
            );

            startActivity(intent);
            finish();
        });
    }

    private void registerUser() {

        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String city = edtCity.getText().toString().trim();

        String password =
                edtPassword.getText().toString();

        String confirmPassword =
                edtConfirmPassword.getText().toString();

        // 1. Validate name
        if (TextUtils.isEmpty(name)) {
            edtName.setError("Please enter your name");
            edtName.requestFocus();
            return;
        }

        // 2. Validate email
        if (TextUtils.isEmpty(email)) {
            edtEmail.setError("Please enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            edtEmail.setError(
                    "Enter a valid email address"
            );
            edtEmail.requestFocus();
            return;
        }

        // 3. Validate city
        if (TextUtils.isEmpty(city)) {
            edtCity.setError("Please enter your city");
            edtCity.requestFocus();
            return;
        }

        // 4. Validate password
        if (TextUtils.isEmpty(password)) {
            edtPassword.setError("Please enter a password");
            edtPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            edtPassword.setError(
                    "Password must have at least 6 characters"
            );
            edtPassword.requestFocus();
            return;
        }

        // 5. Confirm password
        if (TextUtils.isEmpty(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Please confirm your password"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Passwords do not match"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        // Prevent duplicate registration taps
        btnRegister.setEnabled(false);
        btnRegister.setText("Creating account...");

        // 6. Create Firebase Authentication user
        firebaseAuth
                .createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {

                        resetRegisterButton();

                        String message = "Registration failed";

                        if (task.getException() != null
                                && task.getException().getMessage() != null) {

                            message =
                                    task.getException().getMessage();
                        }

                        Toast.makeText(
                                RegisterActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    FirebaseUser user =
                            firebaseAuth.getCurrentUser();

                    if (user == null) {
                        resetRegisterButton();

                        Toast.makeText(
                                RegisterActivity.this,
                                "Account created, but user was not found.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    String uid = user.getUid();

                    // 7. Prepare Firebase Realtime Database profile
                    Map<String, Object> userData =
                            new HashMap<>();

                    userData.put("name", name);
                    userData.put("email", email);
                    userData.put("city", city);
                    userData.put("role", selectedRole);
                    userData.put(
                            "createdAt",
                            System.currentTimeMillis()
                    );

                    // Never store passwords in Realtime Database

                    // 8. Save profile under users/{uid}
                    usersReference
                            .child(uid)
                            .setValue(userData)
                            .addOnCompleteListener(databaseTask -> {

                                resetRegisterButton();

                                if (databaseTask.isSuccessful()) {

                                    Toast.makeText(
                                            RegisterActivity.this,
                                            "Account created successfully!",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    // Open the correct dashboard
                                    openDashboard(name);

                                } else {

                                    Toast.makeText(
                                            RegisterActivity.this,
                                            "Account created, but profile "
                                                    + "could not be saved. "
                                                    + "Please contact support "
                                                    + "or check Firebase rules.",
                                            Toast.LENGTH_LONG
                                    ).show();

                                    // Do not claim registration completed
                                    // or navigate until the profile is saved.
                                }
                            });
                });
    }

    private void openDashboard(String name) {

        Intent intent;

        if ("Customer".equals(selectedRole)) {

            intent = new Intent(
                    RegisterActivity.this,
                    CustomerDashboardActivity.class
            );

        } else {

            // Temporary Owner Dashboard
            intent = new Intent(
                    RegisterActivity.this,
                    DashboardActivity.class
            );
        }

        intent.putExtra("userName", name);
        intent.putExtra("userRole", selectedRole);

        // Clear registration and Welcome from Back stack
        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void resetRegisterButton() {
        btnRegister.setEnabled(true);
        btnRegister.setText("Create Account");
    }
}

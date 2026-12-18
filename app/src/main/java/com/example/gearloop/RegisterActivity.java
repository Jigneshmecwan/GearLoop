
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

        // Get role from Welcome screen
        SharedPreferences preferences =
                getSharedPreferences(
                        "GearLoopPrefs",
                        MODE_PRIVATE
                );

        selectedRole = preferences.getString(
                "selectedRole", "");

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
                    "Customer — Rent Equipment");
        } else {
            txtSelectedRole.setText(
                    "Owner — List Equipment");
        }

        // Create account
        btnRegister.setOnClickListener(
                v -> registerUser());

        // Back button
        txtBack.setOnClickListener(v -> finish());

        // Existing account: Sign In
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

        String name = edtName.getText()
                .toString().trim();

        String email = edtEmail.getText()
                .toString().trim();

        String city = edtCity.getText()
                .toString().trim();

        String password = edtPassword.getText()
                .toString();

        String confirmPassword =
                edtConfirmPassword.getText().toString();

        // Validate required fields
        if (TextUtils.isEmpty(name)) {
            edtName.setError("Please enter your name");
            edtName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email)) {
            edtEmail.setError("Please enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Enter a valid email address");
            edtEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(city)) {
            edtCity.setError("Please enter your city");
            edtCity.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            edtPassword.setError("Please enter a password");
            edtPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            edtPassword.setError(
                    "Password must have at least 6 characters");
            edtPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtConfirmPassword.setError(
                    "Passwords do not match");
            edtConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);

        // Step 1: Create Firebase Auth account
        firebaseAuth
                .createUserWithEmailAndPassword(
                        email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {
                        setLoading(false);

                        String message = "Registration failed";

                        if (task.getException() != null
                                && task.getException().getMessage()
                                != null) {

                            message = task.getException()
                                    .getMessage();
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
                        setLoading(false);

                        Toast.makeText(
                                this,
                                "Account created but user not found.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    String uid = user.getUid();

                    // Step 2: Prepare Firebase profile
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

                    // Never store passwords in database

                    // Step 3: Save user profile
                    usersReference.child(uid)
                            .setValue(userData)
                            .addOnCompleteListener(
                                    databaseTask -> {

                                        if (isFinishing()
                                                || isDestroyed()) {
                                            return;
                                        }

                                        setLoading(false);

                                        if (databaseTask.isSuccessful()) {

                                            Toast.makeText(
                                                    RegisterActivity.this,
                                                    "Account created successfully!",
                                                    Toast.LENGTH_SHORT
                                            ).show();

                                            openDashboard(name);

                                        } else {

                                            firebaseAuth.signOut();

                                            Toast.makeText(
                                                    RegisterActivity.this,
                                                    "Account created, but profile "
                                                            + "could not be saved. "
                                                            + "Check Firebase database rules.",
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        }
                                    }
                            );
                });
    }

    private void openDashboard(String name) {

        Intent intent;

        if ("Owner".equals(selectedRole)) {
            intent = new Intent(
                    RegisterActivity.this,
                    OwnerDashboardActivity.class
            );
        } else {
            intent = new Intent(
                    RegisterActivity.this,
                    CustomerDashboardActivity.class
            );
        }

        intent.putExtra("userRole", selectedRole);
        intent.putExtra("userName", name);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {

        btnRegister.setEnabled(!loading);

        btnRegister.setText(
                loading
                        ? "Creating account..."
                        : "Create Account"
        );
    }
}

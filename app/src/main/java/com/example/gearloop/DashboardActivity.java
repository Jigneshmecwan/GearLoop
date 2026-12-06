
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class DashboardActivity extends AppCompatActivity {

    private TextView txtDashboardTitle;
    private TextView txtWelcome;
    private TextView txtEmail;
    private Button btnLogout;

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        // Connect XML views
        txtDashboardTitle = findViewById(R.id.txtDashboardTitle);
        txtWelcome = findViewById(R.id.txtWelcome);
        txtEmail = findViewById(R.id.txtEmail);
        btnLogout = findViewById(R.id.btnLogout);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        // Check if the user is logged in
        if (currentUser == null) {
            openLogin();
            return;
        }

        // Get information from LoginActivity
        String role = getIntent().getStringExtra("userRole");
        String name = getIntent().getStringExtra("userName");

        // Check the user role
        if (role == null ||
                (!role.equals("Customer") &&
                        !role.equals("Owner"))) {

            Toast.makeText(
                    this,
                    "Unable to load account role",
                    Toast.LENGTH_SHORT
            ).show();

            openLogin();
            return;
        }

        // Display customer or owner dashboard
        if (role.equals("Customer")) {
            txtDashboardTitle.setText("Customer Dashboard");
        } else {
            txtDashboardTitle.setText("Owner Dashboard");
        }

        // Display name
        if (name == null || name.trim().isEmpty()) {
            name = "GearLoop User";
        }

        txtWelcome.setText("Welcome, " + name + "!");

        // Display email
        txtEmail.setText(currentUser.getEmail());

        // Sign out button
        btnLogout.setOnClickListener(v -> {

            firebaseAuth.signOut();

            Toast.makeText(
                    DashboardActivity.this,
                    "Signed out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            openLogin();
        });
    }

    private void openLogin() {

        Intent intent = new Intent(
                DashboardActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}

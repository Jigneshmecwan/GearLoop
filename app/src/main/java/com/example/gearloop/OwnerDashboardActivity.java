
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;

public class OwnerDashboardActivity extends AppCompatActivity {

    private TextView navHome;
    private TextView navEquipment;
    private TextView navRentals;
    private TextView navProfile;

    private String ownerName = "";
    private String currentTab = "home";

    private static final int ACTIVE = 0xFF1976D2;
    private static final int INACTIVE = 0xFF64748B;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_owner_dashboard);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {
            openLogin();
            return;
        }

        if (!"Owner".equals(
                getIntent().getStringExtra("userRole"))) {
            openLogin();
            return;
        }

        ownerName = getIntent().getStringExtra("userName");

        if (ownerName == null) {
            ownerName = "";
        }

        navHome = findViewById(R.id.navOwnerHome);
        navEquipment = findViewById(R.id.navOwnerEquipment);
        navRentals = findViewById(R.id.navOwnerRentals);
        navProfile = findViewById(R.id.navOwnerProfile);

        navHome.setOnClickListener(v -> showTab("home"));

        navEquipment.setOnClickListener(
                v -> showTab("equipment"));

        navRentals.setOnClickListener(
                v -> showTab("rentals"));

        navProfile.setOnClickListener(
                v -> showTab("profile"));

        if (savedInstanceState == null) {
            showTab("home");
        } else {
            currentTab = savedInstanceState.getString(
                    "ownerTab", "home");
            updateNavigation();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("ownerTab", currentTab);
        super.onSaveInstanceState(outState);
    }

    public void showTab(String tab) {

        Fragment fragment;

        switch (tab) {

            case "equipment":
                fragment = new OwnerEquipmentFragment();
                break;

            case "rentals":
                fragment = new OwnerRentalsFragment();
                break;

            case "profile":
                fragment = new OwnerProfileFragment();
                break;

            default:
                tab = "home";
                fragment = new OwnerHomeFragment();
                break;
        }

        Bundle args = new Bundle();
        args.putString("userName", ownerName);
        fragment.setArguments(args);

        currentTab = tab;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.ownerFragmentContainer,
                        fragment)
                .commit();

        updateNavigation();
    }

    private void updateNavigation() {

        navHome.setTextColor(
                currentTab.equals("home")
                        ? ACTIVE : INACTIVE);

        navEquipment.setTextColor(
                currentTab.equals("equipment")
                        ? ACTIVE : INACTIVE);

        navRentals.setTextColor(
                currentTab.equals("rentals")
                        ? ACTIVE : INACTIVE);

        navProfile.setTextColor(
                currentTab.equals("profile")
                        ? ACTIVE : INACTIVE);

        navHome.setTypeface(null,
                currentTab.equals("home") ? 1 : 0);

        navEquipment.setTypeface(null,
                currentTab.equals("equipment") ? 1 : 0);

        navRentals.setTypeface(null,
                currentTab.equals("rentals") ? 1 : 0);

        navProfile.setTypeface(null,
                currentTab.equals("profile") ? 1 : 0);
    }

    private void openLogin() {

        Intent intent = new Intent(
                OwnerDashboardActivity.this,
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

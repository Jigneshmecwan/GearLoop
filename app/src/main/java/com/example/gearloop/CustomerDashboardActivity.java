
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CustomerDashboardActivity extends AppCompatActivity {

    private TextView navHome, navSearch, navRentals, navProfile;
    private String customerName = "";
    private String currentTab = "home";

    private static final int ACTIVE_COLOR = 0xFF1976D2;
    private static final int INACTIVE_COLOR = 0xFF64748B;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                        android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            openLogin();
            return;
        }

        customerName = getIntent().getStringExtra("userName");
        if (customerName == null) {
            customerName = "";
        }

        navHome = findViewById(R.id.navHome);
        navSearch = findViewById(R.id.navSearch);
        navRentals = findViewById(R.id.navRentals);
        navProfile = findViewById(R.id.navProfile);

        navHome.setOnClickListener(v -> showTab("home"));
        navSearch.setOnClickListener(v -> showTab("search"));
        navRentals.setOnClickListener(v -> showTab("rentals"));
        navProfile.setOnClickListener(v -> showTab("profile"));

        if (savedInstanceState == null) {
            showTab("home");
        } else {
            currentTab = savedInstanceState.getString("tab", "home");
            updateNavigation();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("tab", currentTab);
        super.onSaveInstanceState(outState);
    }

    public void showTab(String tab) {

        Fragment fragment;

        switch (tab) {

            case "search":
                fragment = new CustomerSearchFragment();
                break;

            case "rentals":
                fragment = new CustomerRentalsFragment();
                break;

            case "profile":
                fragment = new CustomerProfileFragment();
                break;

            default:
                tab = "home";
                fragment = new CustomerHomeFragment();
                break;
        }

        Bundle args = new Bundle();
        args.putString("userName", customerName);
        fragment.setArguments(args);

        currentTab = tab;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.customerFragmentContainer, fragment)
                .commit();

        updateNavigation();
    }

    private void updateNavigation() {
        navHome.setTextColor(
                currentTab.equals("home") ? ACTIVE_COLOR : INACTIVE_COLOR
        );
        navSearch.setTextColor(
                currentTab.equals("search") ? ACTIVE_COLOR : INACTIVE_COLOR
        );
        navRentals.setTextColor(
                currentTab.equals("rentals") ? ACTIVE_COLOR : INACTIVE_COLOR
        );
        navProfile.setTextColor(
                currentTab.equals("profile") ? ACTIVE_COLOR : INACTIVE_COLOR
        );

        navHome.setTypeface(null,
                currentTab.equals("home") ? 1 : 0);
        navSearch.setTypeface(null,
                currentTab.equals("search") ? 1 : 0);
        navRentals.setTypeface(null,
                currentTab.equals("rentals") ? 1 : 0);
        navProfile.setTypeface(null,
                currentTab.equals("profile") ? 1 : 0);
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );
        startActivity(intent);
        finish();
    }
}

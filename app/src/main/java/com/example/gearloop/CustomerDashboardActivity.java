
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CustomerDashboardActivity extends AppCompatActivity {

    private TextView navHome, navSearch, navRentals, navProfile;

    private String customerName = "";
    private String currentTab = "home";

    private static final int ACTIVE = 0xFF2563EB;
    private static final int INACTIVE = 0xFF64748B;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_customer_dashboard);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        customerName = getIntent().getStringExtra("userName");
        if (customerName == null) customerName = "";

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

    public void showCategory(String category) {
        openTab("search", category);
    }

    public void showTab(String tab) {
        openTab(tab, "");
    }

    private void openTab(String tab, String category) {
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
        args.putString("selectedCategory", category);
        fragment.setArguments(args);

        currentTab = tab;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.customerFragmentContainer, fragment)
                .commit();

        updateNavigation();
    }

    private void updateNavigation() {
        updateItem(navHome, "home");
        updateItem(navSearch, "search");
        updateItem(navRentals, "rentals");
        updateItem(navProfile, "profile");
    }

    private void updateItem(TextView view, String tab) {
        boolean active = currentTab.equals(tab);
        view.setTextColor(active ? ACTIVE : INACTIVE);
        view.setTypeface(null, active ? 1 : 0);
        view.setSelected(active);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("tab", currentTab);
        super.onSaveInstanceState(outState);
    }
}


package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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

    private static final int ACTIVE = 0xFF2563EB;
    private static final int INACTIVE = 0xFF64748B;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_owner_dashboard);

        getWindow().setStatusBarColor(0xFFF6F8FC);
        getWindow().setNavigationBarColor(0xFFFFFFFF);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            openLogin();
            return;
        }

        ownerName = getIntent().getStringExtra("userName");

        if (ownerName == null) {
            ownerName = "";
        }

        navHome = findViewById(R.id.navOwnerHome);

        navEquipment = findViewById(
                R.id.navOwnerEquipment);

        navRentals = findViewById(
                R.id.navOwnerRentals);

        navProfile = findViewById(
                R.id.navOwnerProfile);

        navHome.setOnClickListener(
                v -> showTab("home"));

        navEquipment.setOnClickListener(
                v -> showTab("equipment"));

        navRentals.setOnClickListener(
                v -> showTab("rentals"));

        navProfile.setOnClickListener(
                v -> showTab("profile"));

        if (savedInstanceState == null) {

            showTab("home");

        } else {

            currentTab = savedInstanceState
                    .getString("ownerTab", "home");

            updateNavigation();

            // Restore the fragment if Android has not
            // already restored it automatically.
            if (getSupportFragmentManager()
                    .findFragmentById(
                            R.id.ownerFragmentContainer) == null) {

                showTab(currentTab);
            }
        }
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

        Bundle arguments = new Bundle();

        arguments.putString(
                "userName",
                ownerName
        );

        fragment.setArguments(arguments);

        currentTab = tab;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.ownerFragmentContainer,
                        fragment
                )
                .commit();

        updateNavigation();
    }

    private void updateNavigation() {

        updateItem(
                navHome,
                currentTab.equals("home")
        );

        updateItem(
                navEquipment,
                currentTab.equals("equipment")
        );

        updateItem(
                navRentals,
                currentTab.equals("rentals")
        );

        updateItem(
                navProfile,
                currentTab.equals("profile")
        );
    }

    private void updateItem(
            TextView item,
            boolean selected) {

        item.setTextColor(
                selected ? ACTIVE : INACTIVE);

        item.setTypeface(
                null,
                selected ? 1 : 0
        );

        item.setSelected(selected);
    }

    @Override
    protected void onSaveInstanceState(
            Bundle outState) {

        outState.putString(
                "ownerTab",
                currentTab
        );

        super.onSaveInstanceState(outState);
    }

    private void openLogin() {

        Intent intent = new Intent(
                this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}

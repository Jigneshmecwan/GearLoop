
package com.example.gearloop;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Locale;

public class CustomerSearchFragment extends Fragment {

    private EditText edtSearch;
    private TextView txtResultCount;
    private TextView txtEmpty;
    private LinearLayout equipmentContainer;
    private View progressSearch;

    private DatabaseReference equipmentReference;
    private ValueEventListener equipmentListener;

    private final ArrayList<EquipmentItem> equipmentList =
            new ArrayList<>();

    private boolean dataLoaded = false;

    private static class EquipmentItem {
        String id;
        String name;
        String category;
        String city;
        String description;
        double pricePerDay;
        double deposit;
    }

    public CustomerSearchFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_customer_search,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Connect XML views
        edtSearch = view.findViewById(R.id.edtSearch);

        txtResultCount = view.findViewById(
                R.id.txtSearchResultCount);

        txtEmpty = view.findViewById(
                R.id.txtSearchEmpty);

        progressSearch = view.findViewById(
                R.id.progressSearch);

        equipmentContainer = view.findViewById(
                R.id.customerEquipmentContainer);

        // Check Firebase login
        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            txtEmpty.setText("Please sign in first.");
            txtEmpty.setVisibility(View.VISIBLE);
            edtSearch.setEnabled(false);
            return;
        }

        // Search while typing
        edtSearch.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        if (dataLoaded) {
                            displayEquipment(s.toString());
                        }
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                });

        // Firebase Realtime Database
        equipmentReference = FirebaseDatabase
                .getInstance()
                .getReference("equipment");

        loadEquipment();
    }

    private void loadEquipment() {

        progressSearch.setVisibility(View.VISIBLE);
        txtEmpty.setVisibility(View.GONE);

        equipmentListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isAdded() || getView() == null) {
                    return;
                }

                equipmentList.clear();

                // Read available equipment
                for (DataSnapshot child
                        : snapshot.getChildren()) {

                    Boolean available = child
                            .child("available")
                            .getValue(Boolean.class);

                    if (!Boolean.TRUE.equals(available)) {
                        continue;
                    }

                    String id = child.getKey();

                    if (id == null) {
                        continue;
                    }

                    EquipmentItem item =
                            new EquipmentItem();

                    item.id = id;

                    item.name = getStringValue(
                            child, "name");

                    item.category = getStringValue(
                            child, "category");

                    item.city = getStringValue(
                            child, "city");

                    item.description = getStringValue(
                            child, "description");

                    item.pricePerDay = getNumberValue(
                            child, "pricePerDay");

                    item.deposit = getNumberValue(
                            child, "deposit");

                    // Skip listings with invalid prices
                    if (item.name.isEmpty()
                            || !Double.isFinite(item.pricePerDay)
                            || item.pricePerDay <= 0
                            || !Double.isFinite(item.deposit)
                            || item.deposit < 0) {
                        continue;
                    }

                    equipmentList.add(item);
                }

                dataLoaded = true;

                progressSearch.setVisibility(View.GONE);

                displayEquipment(
                        edtSearch.getText().toString());
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isAdded() || getView() == null) {
                    return;
                }

                dataLoaded = false;

                progressSearch.setVisibility(View.GONE);

                equipmentContainer.removeAllViews();

                txtResultCount.setText(
                        "Equipment unavailable");

                txtEmpty.setText(
                        "Could not load equipment.\n"
                                + error.getMessage());

                txtEmpty.setVisibility(View.VISIBLE);

                Toast.makeText(
                        requireContext(),
                        error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        equipmentReference.addValueEventListener(
                equipmentListener);
    }

    private void displayEquipment(String searchText) {

        if (!isAdded()
                || equipmentContainer == null) {
            return;
        }

        equipmentContainer.removeAllViews();

        String query = searchText
                .toLowerCase(Locale.ROOT)
                .trim();

        int resultCount = 0;

        for (EquipmentItem item : equipmentList) {

            String searchable = (
                    item.name + " " +
                            item.category + " " +
                            item.city + " " +
                            item.description
            ).toLowerCase(Locale.ROOT);

            if (!query.isEmpty()
                    && !searchable.contains(query)) {
                continue;
            }

            addEquipmentCard(item);

            resultCount++;
        }

        if (resultCount == 1) {
            txtResultCount.setText(
                    "1 Equipment Result");
        } else {
            txtResultCount.setText(
                    resultCount + " Equipment Results");
        }

        if (resultCount == 0) {

            txtEmpty.setVisibility(View.VISIBLE);

            if (query.isEmpty()) {
                txtEmpty.setText(
                        "No equipment available yet.\n"
                                + "Owners can add equipment "
                                + "from their dashboard.");
            } else {
                txtEmpty.setText(
                        "No equipment matches your search.");
            }

        } else {
            txtEmpty.setVisibility(View.GONE);
        }
    }

    private void addEquipmentCard(
            EquipmentItem item) {

        if (!isAdded()) {
            return;
        }

        // Create equipment card
        LinearLayout card =
                new LinearLayout(requireContext());

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
        );

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(
                0,
                dp(8),
                0,
                dp(12)
        );

        equipmentContainer.addView(
                card, cardParams);

        // Equipment name
        TextView txtName = createText(
                item.name,
                19,
                "#14213D"
        );

        txtName.setTypeface(
                null, Typeface.BOLD);

        card.addView(txtName);

        // Category and city
        TextView txtCategory = createText(
                item.category + " · " + item.city,
                14,
                "#64748B"
        );

        card.addView(txtCategory);

        // Daily rental price
        TextView txtPrice = createText(
                String.format(
                        Locale.CANADA,
                        "CAD $%.2f / day",
                        item.pricePerDay
                ),
                19,
                "#1976D2"
        );

        txtPrice.setTypeface(
                null, Typeface.BOLD);

        card.addView(txtPrice);

        // Refundable deposit
        TextView txtDeposit = createText(
                String.format(
                        Locale.CANADA,
                        "Refundable deposit: CAD $%.2f",
                        item.deposit
                ),
                13,
                "#64748B"
        );

        card.addView(txtDeposit);

        // Availability status
        TextView txtStatus = createText(
                "● Available for rent",
                13,
                "#17804A"
        );

        card.addView(txtStatus);

        // View Details button
        Button btnDetails =
                new Button(requireContext());

        btnDetails.setText("View Details");
        btnDetails.setAllCaps(false);
        btnDetails.setTextColor(Color.WHITE);

        btnDetails.setBackgroundTintList(
                ColorStateList.valueOf(
                        Color.parseColor("#1976D2")
                )
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                );

        buttonParams.topMargin = dp(12);

        card.addView(
                btnDetails,
                buttonParams
        );

        btnDetails.setOnClickListener(
                v -> showEquipmentDetails(item)
        );
    }

    private void showEquipmentDetails(
            EquipmentItem item) {

        if (!isAdded()) {
            return;
        }

        String message =
                "Category: " + item.category
                        + "\n\nLocation: " + item.city
                        + "\n\nDescription:\n"
                        + item.description
                        + "\n\nDaily Rental Price: "
                        + String.format(
                        Locale.CANADA,
                        "CAD $%.2f",
                        item.pricePerDay
                )
                        + "\n\nRefundable Deposit: "
                        + String.format(
                        Locale.CANADA,
                        "CAD $%.2f",
                        item.deposit
                );

        new AlertDialog.Builder(requireContext())
                .setTitle(item.name)
                .setMessage(message)

                // Close popup
                .setNegativeButton(
                        "Close",
                        (dialog, which) -> dialog.dismiss()
                )

                // Open rental booking Activity
                .setPositiveButton(
                        "Request Rental",
                        (dialog, which) -> {

                            Intent intent = new Intent(
                                    requireActivity(),
                                    RentalBookingActivity.class
                            );

                            intent.putExtra(
                                    "equipmentId",
                                    item.id
                            );

                            startActivity(intent);
                        }
                )
                .show();
    }

    private String getStringValue(
            DataSnapshot snapshot,
            String field) {

        String value = snapshot
                .child(field)
                .getValue(String.class);

        return value == null ? "" : value;
    }

    // Firebase numeric crash fix:
    // Never use getValue(Number.class).
    private double getNumberValue(
            DataSnapshot snapshot,
            String field) {

        Object value = snapshot
                .child(field)
                .getValue();

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        if (value instanceof String) {
            try {
                return Double.parseDouble(
                        (String) value);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }

        return 0.0;
    }

    private TextView createText(
            String value,
            int textSize,
            String color) {

        TextView textView =
                new TextView(requireContext());

        textView.setText(value);
        textView.setTextSize(textSize);

        textView.setTextColor(
                Color.parseColor(color));

        textView.setPadding(
                0,
                dp(4),
                0,
                dp(5)
        );

        return textView;
    }

    private int dp(int value) {

        return (int) (
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density
                        + 0.5f
        );
    }

    @Override
    public void onDestroyView() {

        // Remove Firebase listener
        if (equipmentReference != null
                && equipmentListener != null) {

            equipmentReference.removeEventListener(
                    equipmentListener);
        }

        equipmentListener = null;
        equipmentReference = null;

        equipmentContainer = null;
        edtSearch = null;
        txtResultCount = null;
        txtEmpty = null;
        progressSearch = null;

        equipmentList.clear();
        dataLoaded = false;

        super.onDestroyView();
    }
}


package com.example.gearloop;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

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
    private TextView txtResultCount, txtEmpty;
    private LinearLayout equipmentContainer;
    private View progressSearch;

    private DatabaseReference equipmentReference;
    private ValueEventListener equipmentListener;

    private String selectedCategory = "";
    private boolean dataLoaded = false;

    private final ArrayList<EquipmentItem> equipmentList =
            new ArrayList<>();

    private static class EquipmentItem {
        String id, name, category, city, description;
        double pricePerDay, deposit;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(
                R.layout.fragment_customer_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        edtSearch = view.findViewById(R.id.edtSearch);
        txtResultCount = view.findViewById(R.id.txtSearchResultCount);
        txtEmpty = view.findViewById(R.id.txtSearchEmpty);
        progressSearch = view.findViewById(R.id.progressSearch);
        equipmentContainer = view.findViewById(
                R.id.customerEquipmentContainer);

        if (getArguments() != null) {
            selectedCategory = getArguments()
                    .getString("selectedCategory", "");
        }

        // Tapping Explore again in bottom navigation
        // clears the category and shows all equipment.
        if (!selectedCategory.isEmpty()) {
            edtSearch.setHint("Search within " + selectedCategory);
            txtResultCount.setText(selectedCategory + " listings");
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            txtEmpty.setText("Please sign in first.");
            txtEmpty.setVisibility(View.VISIBLE);
            edtSearch.setEnabled(false);
            return;
        }

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                                          int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s,
                                      int start, int before, int count) {
                if (dataLoaded) displayEquipment();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        equipmentReference = FirebaseDatabase.getInstance()
                .getReference("equipment");

        loadEquipment();
    }

    private void loadEquipment() {
        progressSearch.setVisibility(View.VISIBLE);

        equipmentListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || equipmentContainer == null) return;

                equipmentList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    if (!Boolean.TRUE.equals(
                            child.child("available")
                                    .getValue(Boolean.class))) continue;

                    String id = child.getKey();
                    if (id == null) continue;

                    EquipmentItem item = new EquipmentItem();
                    item.id = id;
                    item.name = text(child, "name");
                    item.category = text(child, "category");
                    item.city = text(child, "city");
                    item.description = text(child, "description");
                    item.pricePerDay = number(child, "pricePerDay");
                    item.deposit = number(child, "deposit");

                    if (item.name.isEmpty()
                            || !Double.isFinite(item.pricePerDay)
                            || item.pricePerDay <= 0
                            || !Double.isFinite(item.deposit)
                            || item.deposit < 0) continue;

                    equipmentList.add(item);
                }

                dataLoaded = true;
                progressSearch.setVisibility(View.GONE);
                displayEquipment();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded() || equipmentContainer == null) return;

                progressSearch.setVisibility(View.GONE);
                equipmentContainer.removeAllViews();
                txtResultCount.setText("Unable to load equipment");
                txtEmpty.setText(error.getMessage());
                txtEmpty.setVisibility(View.VISIBLE);
            }
        };

        equipmentReference.addValueEventListener(equipmentListener);
    }

    private void displayEquipment() {
        if (!isAdded() || equipmentContainer == null) return;

        equipmentContainer.removeAllViews();

        String query = edtSearch.getText().toString()
                .toLowerCase(Locale.ROOT).trim();

        int count = 0;

        for (EquipmentItem item : equipmentList) {

            // Exact category match, case-insensitive.
            if (!selectedCategory.isEmpty()
                    && !item.category.equalsIgnoreCase(selectedCategory)) {
                continue;
            }

            String searchable = (
                    item.name + " " + item.category + " "
                            + item.city + " " + item.description
            ).toLowerCase(Locale.ROOT);

            if (!query.isEmpty() && !searchable.contains(query)) {
                continue;
            }

            addEquipmentCard(item);
            count++;
        }

        txtResultCount.setText(
                selectedCategory.isEmpty()
                        ? count + " listings"
                        : selectedCategory + " · " + count + " listings"
        );

        if (count == 0) {
            txtEmpty.setText(
                    selectedCategory.isEmpty()
                            ? "No matching equipment found."
                            : "No available " + selectedCategory
                            + " equipment found.");
            txtEmpty.setVisibility(View.VISIBLE);
        } else {
            txtEmpty.setVisibility(View.GONE);
        }
    }

    private void addEquipmentCard(EquipmentItem item) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackgroundResource(R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(14);
        equipmentContainer.addView(card, params);

        TextView category = textView(
                item.category.toUpperCase(Locale.ROOT),
                11, 0xFF2563EB);
        category.setTypeface(null, Typeface.BOLD);
        card.addView(category);

        TextView name = textView(item.name, 20, 0xFF102342);
        name.setTypeface(null, Typeface.BOLD);
        card.addView(name);

        card.addView(textView("Location · " + item.city,
                13, 0xFF697C96));

        if (!item.description.isEmpty()) {
            TextView description = textView(
                    item.description, 13, 0xFF64748B);
            description.setMaxLines(2);
            card.addView(description);
        }

        TextView price = textView(
                money(item.pricePerDay) + " / day",
                19, 0xFF1D4ED8);
        price.setTypeface(null, Typeface.BOLD);
        card.addView(price);

        Button details = new Button(requireContext());
        details.setText("View Details & Rent");
        details.setAllCaps(false);
        details.setTextColor(Color.WHITE);
        details.setBackgroundTintList(
                ColorStateList.valueOf(0xFF2563EB));

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, dp(52));
        buttonParams.topMargin = dp(12);
        card.addView(details, buttonParams);

        details.setOnClickListener(v -> showDetails(item));
    }

    private void showDetails(EquipmentItem item) {
        String details =
                "Category: " + item.category
                        + "\nLocation: " + item.city
                        + "\n\n" + item.description
                        + "\n\nDaily rate: " + money(item.pricePerDay)
                        + "\nRefundable deposit: " + money(item.deposit)
                        + "\n\nChoose your dates to check availability.";

        new AlertDialog.Builder(requireContext())
                .setTitle(item.name)
                .setMessage(details)
                .setNegativeButton("Close", null)
                .setPositiveButton("Choose Dates", (dialog, which) -> {
                    Intent intent = new Intent(
                            requireActivity(), RentalBookingActivity.class);
                    intent.putExtra("equipmentId", item.id);
                    startActivity(intent);
                })
                .show();
    }

    private TextView textView(String value, int size, int color) {
        TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private String text(DataSnapshot item, String key) {
        Object value = item.child(key).getValue();
        return value instanceof String ? (String) value : "";
    }

    private double number(DataSnapshot item, String key) {
        Object value = item.child(key).getValue();
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private String money(double value) {
        return String.format(Locale.CANADA, "CAD $%.2f", value);
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroyView() {
        if (equipmentReference != null && equipmentListener != null) {
            equipmentReference.removeEventListener(equipmentListener);
        }

        equipmentReference = null;
        equipmentListener = null;
        edtSearch = null;
        txtResultCount = null;
        txtEmpty = null;
        equipmentContainer = null;
        progressSearch = null;

        super.onDestroyView();
    }
}

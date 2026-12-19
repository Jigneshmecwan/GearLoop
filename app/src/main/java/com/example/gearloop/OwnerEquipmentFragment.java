
package com.example.gearloop;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class OwnerEquipmentFragment extends Fragment {

    private LinearLayout listContainer;
    private TextView txtEmpty;
    private View progressEquipment;

    private DatabaseReference equipmentReference;
    private Query ownerQuery;
    private ValueEventListener equipmentListener;
    private FirebaseUser currentUser;

    private static final int NAVY = 0xFF102342;
    private static final int BLUE = 0xFF2563EB;
    private static final int MUTED = 0xFF697C96;

    public OwnerEquipmentFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_owner_equipment,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        listContainer = view.findViewById(
                R.id.equipmentListContainer);

        txtEmpty = view.findViewById(
                R.id.txtEquipmentEmpty);

        progressEquipment = view.findViewById(
                R.id.progressEquipment);

        Button btnAdd = view.findViewById(
                R.id.btnAddEquipment);

        currentUser = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (currentUser == null) {
            btnAdd.setEnabled(false);
            txtEmpty.setText("Please sign in again.");
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }

        equipmentReference = FirebaseDatabase
                .getInstance()
                .getReference("equipment");

        btnAdd.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireActivity(),
                    EquipmentFormActivity.class
            );
            startActivity(intent);
        });

        loadEquipment();
    }

    private void loadEquipment() {

        progressEquipment.setVisibility(View.VISIBLE);

        ownerQuery = equipmentReference
                .orderByChild("ownerId")
                .equalTo(currentUser.getUid());

        equipmentListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isAdded() || listContainer == null) {
                    return;
                }

                progressEquipment.setVisibility(View.GONE);
                listContainer.removeAllViews();

                if (!snapshot.hasChildren()) {
                    txtEmpty.setVisibility(View.VISIBLE);
                    txtEmpty.setText(
                            "No equipment listed yet.\n"
                                    + "Add your first listing to begin.");
                    return;
                }

                txtEmpty.setVisibility(View.GONE);

                for (DataSnapshot item
                        : snapshot.getChildren()) {
                    addEquipmentCard(item);
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isAdded() || listContainer == null) {
                    return;
                }

                progressEquipment.setVisibility(View.GONE);
                listContainer.removeAllViews();

                txtEmpty.setVisibility(View.VISIBLE);
                txtEmpty.setText(
                        "Could not load equipment: "
                                + error.getMessage());
            }
        };

        ownerQuery.addValueEventListener(
                equipmentListener);
    }

    private void addEquipmentCard(DataSnapshot item) {

        String id = item.getKey();
        if (id == null) return;

        String name = getText(item, "name");
        String category = getText(item, "category");
        String city = getText(item, "city");

        double price = getNumber(item, "pricePerDay");
        double deposit = getNumber(item, "deposit");

        boolean available = Boolean.TRUE.equals(
                item.child("available")
                        .getValue(Boolean.class)
        );

        LinearLayout card =
                new LinearLayout(requireContext());

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(16);
        listContainer.addView(card, cardParams);

        LinearLayout header =
                new LinearLayout(requireContext());

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView categoryView = createText(
                category.toUpperCase(Locale.ROOT),
                11,
                BLUE
        );

        categoryView.setTypeface(null, Typeface.BOLD);
        categoryView.setLetterSpacing(0.08f);

        header.addView(
                categoryView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView status = createText(
                available ? "● AVAILABLE" : "● UNAVAILABLE",
                11,
                available ? 0xFF16814A : 0xFFBE4545
        );

        status.setTypeface(null, Typeface.BOLD);
        header.addView(status);
        card.addView(header);

        TextView title = createText(name, 20, NAVY);
        title.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        titleParams.topMargin = dp(12);
        card.addView(title, titleParams);

        TextView location = createText(
                "Location  ·  " + city,
                13,
                MUTED
        );

        card.addView(location);

        View divider = new View(requireContext());
        divider.setBackgroundColor(0xFFE8EEF6);

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        dividerParams.topMargin = dp(15);
        dividerParams.bottomMargin = dp(13);
        card.addView(divider, dividerParams);

        TextView priceView = createText(
                money(price) + " / day",
                21,
                BLUE
        );

        priceView.setTypeface(null, Typeface.BOLD);
        card.addView(priceView);

        card.addView(createText(
                "Refundable deposit  ·  " + money(deposit),
                13,
                MUTED
        ));

        LinearLayout actions =
                new LinearLayout(requireContext());

        actions.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        actionsParams.topMargin = dp(18);
        card.addView(actions, actionsParams);

        Button btnEdit = new Button(requireContext());
        btnEdit.setText("Edit Listing");
        btnEdit.setAllCaps(false);
        btnEdit.setTextSize(13);
        btnEdit.setTextColor(Color.WHITE);
        btnEdit.setBackgroundTintList(
                ColorStateList.valueOf(BLUE));

        Button btnDelete = new Button(requireContext());
        btnDelete.setText("Delete");
        btnDelete.setAllCaps(false);
        btnDelete.setTextSize(13);
        btnDelete.setTextColor(0xFFB42335);
        btnDelete.setBackgroundTintList(
                ColorStateList.valueOf(0xFFFFE8EC));

        LinearLayout.LayoutParams editParams =
                new LinearLayout.LayoutParams(0, dp(50), 1);

        editParams.rightMargin = dp(7);

        LinearLayout.LayoutParams deleteParams =
                new LinearLayout.LayoutParams(0, dp(50), 1);

        deleteParams.leftMargin = dp(7);

        actions.addView(btnEdit, editParams);
        actions.addView(btnDelete, deleteParams);

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireActivity(),
                    EquipmentFormActivity.class
            );

            intent.putExtra("equipmentId", id);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete Equipment?")
                    .setMessage(
                            "Delete \"" + name
                                    + "\" permanently?\n"
                                    + "This cannot be undone.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton(
                            "Delete",
                            (dialog, which) ->
                                    deleteEquipment(id)
                    )
                    .show();
        });
    }

    private void deleteEquipment(String id) {

        if (currentUser == null
                || equipmentReference == null) {
            return;
        }

        FirebaseDatabase.getInstance()
                .getReference("rentals")
                .orderByChild("ownerId")
                .equalTo(currentUser.getUid())
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (!isAdded()) return;

                                for (DataSnapshot rental
                                        : snapshot.getChildren()) {

                                    String bookedId =
                                            getText(
                                                    rental,
                                                    "equipmentId"
                                            );

                                    String status =
                                            getText(
                                                    rental,
                                                    "status"
                                            );

                                    if (id.equals(bookedId)
                                            && (
                                            "Pending".equals(status)
                                                    || "Approved".equals(status)
                                    )) {

                                        showMessage(
                                                "Cannot delete equipment "
                                                        + "with pending or approved rentals.");
                                        return;
                                    }
                                }

                                verifyOwnershipAndDelete(id);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                showMessage(
                                        "Could not check rentals: "
                                                + error.getMessage());
                            }
                        });
    }

    private void verifyOwnershipAndDelete(String id) {

        DatabaseReference reference =
                equipmentReference.child(id);

        reference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!isAdded()) return;

                        String ownerId = snapshot
                                .child("ownerId")
                                .getValue(String.class);

                        FirebaseUser signedIn =
                                FirebaseAuth.getInstance()
                                        .getCurrentUser();

                        if (!snapshot.exists()
                                || signedIn == null
                                || !signedIn.getUid()
                                .equals(ownerId)) {

                            showMessage(
                                    "You cannot delete this listing.");
                            return;
                        }

                        reference.removeValue()
                                .addOnCompleteListener(task -> {
                                    if (!isAdded()) return;

                                    showMessage(
                                            task.isSuccessful()
                                                    ? "Equipment deleted"
                                                    : "Delete failed. Check Firebase."
                                    );
                                });
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        showMessage(error.getMessage());
                    }
                });
    }

    private String getText(
            DataSnapshot item,
            String field) {

        Object value = item.child(field).getValue();

        return value instanceof String
                ? (String) value
                : "";
    }

    private double getNumber(
            DataSnapshot item,
            String field) {

        Object value = item.child(field).getValue();

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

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

        return String.format(
                Locale.CANADA,
                "CAD $%.2f",
                value
        );
    }

    private TextView createText(
            String value,
            int size,
            int color) {

        TextView text = new TextView(requireContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, dp(3), 0, dp(3));

        return text;
    }

    private int dp(int value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics()
                        .density
                        + 0.5f
        );
    }

    private void showMessage(String message) {

        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onDestroyView() {

        if (ownerQuery != null
                && equipmentListener != null) {

            ownerQuery.removeEventListener(
                    equipmentListener);
        }

        ownerQuery = null;
        equipmentListener = null;

        listContainer = null;
        txtEmpty = null;
        progressEquipment = null;

        super.onDestroyView();
    }
}

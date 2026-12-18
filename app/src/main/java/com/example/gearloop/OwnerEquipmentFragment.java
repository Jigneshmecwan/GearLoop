
package com.example.gearloop;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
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

                if (getView() == null) return;

                progressEquipment.setVisibility(View.GONE);
                listContainer.removeAllViews();

                if (!snapshot.hasChildren()) {
                    txtEmpty.setVisibility(View.VISIBLE);
                    txtEmpty.setText(
                            "No equipment listed yet.\n"
                                    + "Tap Add New Equipment to begin.");
                    return;
                }

                txtEmpty.setVisibility(View.GONE);

                for (DataSnapshot item : snapshot.getChildren()) {
                    addEquipmentCard(item);
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (getView() == null) return;

                progressEquipment.setVisibility(View.GONE);
                txtEmpty.setVisibility(View.VISIBLE);
                txtEmpty.setText(
                        "Could not load equipment: "
                                + error.getMessage());
            }
        };

        ownerQuery.addValueEventListener(equipmentListener);
    }

    private void addEquipmentCard(DataSnapshot item) {

        String id = item.getKey();
        if (id == null) return;

        String name = getText(item, "name");
        String category = getText(item, "category");
        String city = getText(item, "city");

        Double priceValue = item.child("pricePerDay")
                .getValue(Double.class);

        Double depositValue = item.child("deposit")
                .getValue(Double.class);

        Boolean available = item.child("available")
                .getValue(Boolean.class);

        double price = priceValue == null ? 0 : priceValue;
        double deposit = depositValue == null ? 0 : depositValue;

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);

        int padding = dp(16);
        card.setPadding(padding, padding, padding, padding);

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        cardParams.setMargins(0, dp(8), 0, dp(12));
        listContainer.addView(card, cardParams);

        TextView title = createText(name, 19,
                Color.rgb(20, 33, 61));
        title.setTypeface(null, 1);
        card.addView(title);

        TextView details = createText(
                category + " · " + city,
                14,
                Color.rgb(100, 116, 139)
        );
        card.addView(details);

        TextView priceText = createText(
                String.format(Locale.CANADA,
                        "CAD $%.2f/day", price),
                18,
                Color.rgb(13, 71, 161)
        );
        priceText.setTypeface(null, 1);
        card.addView(priceText);

        card.addView(createText(
                String.format(Locale.CANADA,
                        "Refundable deposit: CAD $%.2f", deposit),
                13,
                Color.rgb(100, 116, 139)));

        TextView status = createText(
                Boolean.TRUE.equals(available)
                        ? "Available" : "Unavailable",
                14,
                Boolean.TRUE.equals(available)
                        ? Color.rgb(27, 128, 70)
                        : Color.rgb(170, 75, 40)
        );
        card.addView(status);

        LinearLayout actions =
                new LinearLayout(requireContext());

        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button btnEdit = new Button(requireContext());
        btnEdit.setText("Edit");
        btnEdit.setAllCaps(false);
        btnEdit.setTextColor(Color.WHITE);
        btnEdit.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(25, 118, 210)));

        Button btnDelete = new Button(requireContext());
        btnDelete.setText("Delete");
        btnDelete.setAllCaps(false);
        btnDelete.setTextColor(Color.WHITE);
        btnDelete.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(190, 58, 65)));

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        0, dp(50), 1);

        actions.addView(btnEdit,
                new LinearLayout.LayoutParams(
                        0, dp(50), 1));

        actions.addView(btnDelete, buttonParams);

        card.addView(actions);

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
                    .setPositiveButton("Delete",
                            (dialog, which) -> deleteEquipment(id))
                    .show();
        });
    }

    private void deleteEquipment(String id) {

        if (currentUser == null) return;

        DatabaseReference ref = equipmentReference.child(id);

        ref.addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        String ownerId = snapshot.child("ownerId")
                                .getValue(String.class);

                        if (!currentUser.getUid()
                                .equals(ownerId)) {

                            showMessage(
                                    "You cannot delete this listing");
                            return;
                        }

                        ref.removeValue()
                                .addOnCompleteListener(task -> {
                                    if (task.isSuccessful()) {
                                        showMessage("Equipment deleted");
                                    } else {
                                        showMessage(
                                                "Delete failed. Check Firebase.");
                                    }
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
            DataSnapshot item, String field) {

        String value = item.child(field)
                .getValue(String.class);

        return value == null ? "" : value;
    }

    private TextView createText(
            String value, int size, int color) {

        TextView text = new TextView(requireContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, dp(4), 0, dp(5));
        return text;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showMessage(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(),
                    message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        if (ownerQuery != null && equipmentListener != null) {
            ownerQuery.removeEventListener(equipmentListener);
        }
        equipmentListener = null;
        ownerQuery = null;
        super.onDestroyView();
    }
}

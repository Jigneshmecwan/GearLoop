
package com.example.gearloop;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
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
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Query;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class OwnerRentalsFragment extends Fragment {

    private TextView txtCount;
    private TextView txtEmpty;
    private View progressBar;
    private LinearLayout rentalContainer;

    private DatabaseReference rentalsReference;
    private Query ownerQuery;
    private ValueEventListener rentalListener;

    private String ownerUid;
    private boolean updating = false;

    private final ArrayList<RentalItem> rentals =
            new ArrayList<>();

    private static class RentalItem {
        String id;
        String equipmentId;
        String equipmentName;
        String customerId;
        String startDate;
        String endDate;
        String status;

        long startDay;
        long endDay;
        long totalDays;
        long createdAt;

        double rentTotal;
        double deposit;
        double grandTotal;
    }

    public OwnerRentalsFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_owner_rentals,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        txtCount = view.findViewById(
                R.id.txtOwnerRentalCount);

        txtEmpty = view.findViewById(
                R.id.txtOwnerRentalEmpty);

        progressBar = view.findViewById(
                R.id.progressOwnerRentals);

        rentalContainer = view.findViewById(
                R.id.ownerRentalContainer);

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            showEmpty("Please sign in first.");
            return;
        }

        ownerUid = user.getUid();

        rentalsReference = FirebaseDatabase
                .getInstance()
                .getReference("rentals");

        loadRentals();
    }

    private void loadRentals() {

        progressBar.setVisibility(View.VISIBLE);

        ownerQuery = rentalsReference
                .orderByChild("ownerId")
                .equalTo(ownerUid);

        rentalListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isAdded()
                        || rentalContainer == null) {
                    return;
                }

                rentals.clear();

                for (DataSnapshot child
                        : snapshot.getChildren()) {

                    RentalItem rental = new RentalItem();

                    rental.id = child.getKey();

                    rental.equipmentId = text(
                            child, "equipmentId");

                    rental.equipmentName = text(
                            child, "equipmentName");

                    rental.customerId = text(
                            child, "customerId");

                    rental.startDate = text(
                            child, "startDate");

                    rental.endDate = text(
                            child, "endDate");

                    rental.status = text(
                            child, "status");

                    rental.startDay = number(
                            child, "startDay").longValue();

                    rental.endDay = number(
                            child, "endDay").longValue();

                    rental.totalDays = number(
                            child, "totalDays").longValue();

                    rental.createdAt = number(
                            child, "createdAt").longValue();

                    rental.rentTotal = number(
                            child, "rentTotal").doubleValue();

                    rental.deposit = number(
                            child, "deposit").doubleValue();

                    rental.grandTotal = number(
                            child, "grandTotal").doubleValue();

                    if (rental.id != null
                            && !rental.equipmentId.isEmpty()) {
                        rentals.add(rental);
                    }
                }

                Collections.sort(
                        rentals,
                        (a, b) -> Long.compare(
                                b.createdAt, a.createdAt)
                );

                progressBar.setVisibility(View.GONE);

                displayRentals();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isAdded()) {
                    return;
                }

                progressBar.setVisibility(View.GONE);
                showEmpty(error.getMessage());
            }
        };

        ownerQuery.addValueEventListener(rentalListener);
    }

    private void displayRentals() {

        if (!isAdded() || rentalContainer == null) {
            return;
        }

        rentalContainer.removeAllViews();

        txtCount.setText(
                rentals.size() == 1
                        ? "1 Rental Request"
                        : rentals.size() + " Rental Requests"
        );

        if (rentals.isEmpty()) {
            showEmpty(
                    "No rental requests yet.\n"
                            + "Customer requests will appear here."
            );
            return;
        }

        txtEmpty.setVisibility(View.GONE);

        for (RentalItem item : rentals) {
            addRentalCard(item);
        }
    }

    private void addRentalCard(RentalItem item) {

        LinearLayout card = new LinearLayout(
                requireContext());

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(17), dp(17), dp(17), dp(17));

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        cardParams.bottomMargin = dp(15);

        rentalContainer.addView(card, cardParams);

        TextView name = createText(
                item.equipmentName, 19, "#14213D");

        name.setTypeface(null, Typeface.BOLD);
        card.addView(name);

        TextView status = createText(
                "● " + item.status,
                15,
                statusColor(item.status));

        status.setTypeface(null, Typeface.BOLD);
        card.addView(status);

        card.addView(createText(
                "Dates: " + item.startDate
                        + " to " + item.endDate,
                14,
                "#536983"));

        card.addView(createText(
                "Duration: " + item.totalDays + " day(s)",
                14,
                "#536983"));

        card.addView(createText(
                "Rental cost: " + money(item.rentTotal),
                14,
                "#536983"));

        card.addView(createText(
                "Refundable deposit: " + money(item.deposit),
                14,
                "#536983"));

        TextView total = createText(
                "Estimated total: " + money(item.grandTotal),
                17,
                "#1976D2");

        total.setTypeface(null, Typeface.BOLD);
        card.addView(total);

        card.addView(createText(
                "Customer ID: " + item.customerId,
                12,
                "#64748B"));

        if ("Pending".equals(item.status)) {

            LinearLayout actions =
                    new LinearLayout(requireContext());

            actions.setOrientation(LinearLayout.HORIZONTAL);

            LinearLayout.LayoutParams actionParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);

            actionParams.topMargin = dp(13);
            card.addView(actions, actionParams);

            Button btnApprove = createButton(
                    "Approve", "#17804A");

            Button btnReject = createButton(
                    "Reject", "#C62828");

            LinearLayout.LayoutParams leftParams =
                    new LinearLayout.LayoutParams(
                            0, dp(50), 1);

            leftParams.rightMargin = dp(6);

            LinearLayout.LayoutParams rightParams =
                    new LinearLayout.LayoutParams(
                            0, dp(50), 1);

            rightParams.leftMargin = dp(6);

            actions.addView(btnApprove, leftParams);
            actions.addView(btnReject, rightParams);

            btnApprove.setEnabled(!updating);
            btnReject.setEnabled(!updating);

            btnApprove.setOnClickListener(
                    v -> confirmDecision(item, "Approved"));

            btnReject.setOnClickListener(
                    v -> confirmDecision(item, "Rejected"));
        }
    }

    private void confirmDecision(
            RentalItem item, String newStatus) {

        if (updating || !isAdded()) {
            return;
        }

        String message = "Approved".equals(newStatus)
                ? "Approve the rental of "
                + item.equipmentName + "?"
                : "Reject the rental of "
                + item.equipmentName + "?";

        new AlertDialog.Builder(requireContext())
                .setTitle(newStatus + " Rental")
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Confirm",
                        (dialog, which) -> {

                            if ("Approved".equals(newStatus)) {
                                checkForConflicts(item);
                            } else {
                                updateRentalStatus(
                                        item.id, newStatus);
                            }
                        }
                )
                .show();
    }

    // A client-side check for existing approved dates.
    // Production apps should enforce availability server-side.
    private void checkForConflicts(RentalItem selected) {

        if (updating) {
            return;
        }

        updating = true;
        displayRentals();

        ownerQuery.addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!isAdded()) {
                            return;
                        }

                        boolean conflict = false;

                        for (DataSnapshot child
                                : snapshot.getChildren()) {

                            if (selected.id.equals(child.getKey())) {
                                continue;
                            }

                            String equipmentId = text(
                                    child, "equipmentId");

                            String status = text(
                                    child, "status");

                            if (!selected.equipmentId.equals(
                                    equipmentId)) {
                                continue;
                            }

                            if (!"Approved".equals(status)) {
                                continue;
                            }

                            long existingStart = number(
                                    child, "startDay").longValue();

                            long existingEnd = number(
                                    child, "endDay").longValue();

                            if (selected.startDay <= existingEnd
                                    && existingStart <= selected.endDay) {
                                conflict = true;
                                break;
                            }
                        }

                        if (conflict) {
                            updating = false;
                            displayRentals();

                            Toast.makeText(
                                    requireContext(),
                                    "Conflicting approved rental dates.",
                                    Toast.LENGTH_LONG
                            ).show();

                        } else {
                            updating = false;
                            updateRentalStatus(
                                    selected.id, "Approved");
                        }
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (!isAdded()) {
                            return;
                        }

                        updating = false;
                        displayRentals();

                        Toast.makeText(
                                requireContext(),
                                error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void updateRentalStatus(
            String rentalId,
            String newStatus) {

        if (updating || rentalsReference == null) {
            return;
        }

        updating = true;
        displayRentals();

        DatabaseReference statusRef = rentalsReference
                .child(rentalId)
                .child("status");

        statusRef.runTransaction(
                new Transaction.Handler() {

                    @NonNull
                    @Override
                    public Transaction.Result doTransaction(
                            @NonNull MutableData currentData) {

                        String oldStatus =
                                currentData.getValue(String.class);

                        if (!"Pending".equals(oldStatus)) {
                            return Transaction.abort();
                        }

                        currentData.setValue(newStatus);

                        return Transaction.success(currentData);
                    }

                    @Override
                    public void onComplete(
                            @Nullable DatabaseError error,
                            boolean committed,
                            @Nullable DataSnapshot snapshot) {

                        if (!isAdded()) {
                            return;
                        }

                        updating = false;
                        displayRentals();

                        if (error != null) {

                            Toast.makeText(
                                    requireContext(),
                                    error.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();

                        } else if (committed) {

                            Toast.makeText(
                                    requireContext(),
                                    "Rental " + newStatus.toLowerCase(
                                            Locale.ROOT),
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            Toast.makeText(
                                    requireContext(),
                                    "Request already processed.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                });
    }

    private String text(
            DataSnapshot snapshot, String field) {

        String result = snapshot.child(field)
                .getValue(String.class);

        return result == null ? "" : result;
    }

    private Number number(
            DataSnapshot snapshot, String field) {

        Object value = snapshot.child(field).getValue();

        if (value instanceof Number) {
            return (Number) value;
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

    private TextView createText(
            String value, int size, String color) {

        TextView view = new TextView(requireContext());

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.parseColor(color));
        view.setPadding(0, dp(4), 0, dp(5));

        return view;
    }

    private Button createButton(
            String label, String color) {

        Button button = new Button(requireContext());

        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                ColorStateList.valueOf(
                        Color.parseColor(color)));

        return button;
    }

    private String statusColor(String status) {

        if ("Approved".equals(status)) {
            return "#17804A";
        }

        if ("Rejected".equals(status)) {
            return "#C62828";
        }

        return "#C47A0B";
    }

    private String money(double value) {

        return String.format(
                Locale.CANADA,
                "CAD $%.2f", value);
    }

    private void showEmpty(String message) {

        if (txtEmpty != null) {
            txtEmpty.setText(message);
            txtEmpty.setVisibility(View.VISIBLE);
        }

        if (txtCount != null) {
            txtCount.setText("0 Rental Requests");
        }

        if (rentalContainer != null) {
            rentalContainer.removeAllViews();
        }
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroyView() {

        if (ownerQuery != null
                && rentalListener != null) {
            ownerQuery.removeEventListener(rentalListener);
        }

        ownerQuery = null;
        rentalListener = null;
        rentalsReference = null;

        txtCount = null;
        txtEmpty = null;
        progressBar = null;
        rentalContainer = null;

        rentals.clear();

        super.onDestroyView();
    }
}

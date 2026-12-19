
package com.example.gearloop;

import android.app.AlertDialog;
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
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Query;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class OwnerRentalsFragment extends Fragment {

    private TextView txtCount;
    private TextView txtEmpty;
    private View progressBar;
    private LinearLayout rentalContainer;

    private DatabaseReference rootReference;
    private Query ownerQuery;
    private ValueEventListener rentalListener;

    private String ownerUid;
    private boolean updating = false;

    private final ArrayList<RentalItem> rentals =
            new ArrayList<>();

    private static final int NAVY = 0xFF102342;
    private static final int BLUE = 0xFF2563EB;
    private static final int MUTED = 0xFF697C96;

    private static class RentalItem {
        String id;
        String equipmentId;
        String equipmentName;
        String customerId;
        String startDate;
        String endDate;
        String status;
        String paymentStatus;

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
                false);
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
            showEmpty("Please sign in again.");
            return;
        }

        ownerUid = user.getUid();

        rootReference = FirebaseDatabase.getInstance()
                .getReference();

        ownerQuery = rootReference.child("rentals")
                .orderByChild("ownerId")
                .equalTo(ownerUid);

        loadRentals();
    }

    private void loadRentals() {
        progressBar.setVisibility(View.VISIBLE);

        rentalListener = new ValueEventListener() {
            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!ready()) return;

                rentals.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    RentalItem item = new RentalItem();

                    item.id = child.getKey();
                    item.equipmentId = text(child, "equipmentId");
                    item.equipmentName = text(child, "equipmentName");
                    item.customerId = text(child, "customerId");
                    item.startDate = text(child, "startDate");
                    item.endDate = text(child, "endDate");
                    item.status = text(child, "status");

                    item.paymentStatus = text(
                            child.child("demoPayment"), "status");

                    item.startDay = number(
                            child, "startDay").longValue();

                    item.endDay = number(
                            child, "endDay").longValue();

                    item.totalDays = number(
                            child, "totalDays").longValue();

                    item.createdAt = number(
                            child, "createdAt").longValue();

                    item.rentTotal = number(
                            child, "rentTotal").doubleValue();

                    item.deposit = number(
                            child, "deposit").doubleValue();

                    item.grandTotal = number(
                            child, "grandTotal").doubleValue();

                    if (item.id != null
                            && !item.equipmentId.isEmpty()) {
                        rentals.add(item);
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

                if (!ready()) return;

                progressBar.setVisibility(View.GONE);
                showEmpty(error.getMessage());
            }
        };

        ownerQuery.addValueEventListener(rentalListener);
    }

    private void displayRentals() {
        if (!ready()) return;

        rentalContainer.removeAllViews();

        int pending = 0;

        for (RentalItem item : rentals) {
            if ("Pending".equals(item.status)) {
                pending++;
            }
        }

        txtCount.setText(
                rentals.size() + " requests · "
                        + pending + " pending"
        );

        if (rentals.isEmpty()) {
            showEmpty(
                    "No rental requests yet.\n"
                            + "Customer bookings will appear here.");
            return;
        }

        txtEmpty.setVisibility(View.GONE);

        for (RentalItem item : rentals) {
            addRentalCard(item);
        }
    }

    private void addRentalCard(RentalItem item) {
        LinearLayout card =
                new LinearLayout(requireContext());

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(
                dp(18), dp(18), dp(18), dp(18));

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(15);
        rentalContainer.addView(card, cardParams);

        LinearLayout header =
                new LinearLayout(requireContext());

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = createText(
                item.equipmentName, 19, NAVY);

        title.setTypeface(null, Typeface.BOLD);

        header.addView(
                title,
                new LinearLayout.LayoutParams(
                        0, -2, 1)
        );

        TextView status = createText(
                "● " + item.status,
                12,
                statusColor(item.status)
        );

        status.setTypeface(null, Typeface.BOLD);
        header.addView(status);
        card.addView(header);

        TextView dateLabel = createText(
                "BOOKING DATES", 11, BLUE);

        dateLabel.setTypeface(null, Typeface.BOLD);
        card.addView(dateLabel);

        TextView dates = createText(
                item.startDate + "  →  " + item.endDate,
                15,
                NAVY
        );

        dates.setTypeface(null, Typeface.BOLD);
        card.addView(dates);

        card.addView(createText(
                item.totalDays + " rental day(s)",
                13, MUTED
        ));

        View divider = new View(requireContext());
        divider.setBackgroundColor(0xFFE8EEF6);

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));

        dividerParams.topMargin = dp(13);
        dividerParams.bottomMargin = dp(13);
        card.addView(divider, dividerParams);

        addAmountRow(card, "Rental fee",
                money(item.rentTotal));

        addAmountRow(card, "Refundable deposit",
                money(item.deposit));

        TextView total = createText(
                "Total  " + money(item.grandTotal),
                19, BLUE);

        total.setTypeface(null, Typeface.BOLD);
        card.addView(total);

        if ("Paid (Demo)".equals(item.paymentStatus)) {
            TextView paid = createText(
                    "✓ Paid (Demo)",
                    13, 0xFF17804A);

            paid.setTypeface(null, Typeface.BOLD);
            card.addView(paid);
        }

        card.addView(createText(
                "Customer ID: " + item.customerId,
                11, MUTED
        ));

        if ("Pending".equals(item.status)) {
            LinearLayout actions =
                    new LinearLayout(requireContext());

            actions.setOrientation(
                    LinearLayout.HORIZONTAL);

            LinearLayout.LayoutParams actionsParams =
                    new LinearLayout.LayoutParams(-1, -2);

            actionsParams.topMargin = dp(16);
            card.addView(actions, actionsParams);

            Button approve = makeButton(
                    "Approve", 0xFF17804A, Color.WHITE);

            Button reject = makeButton(
                    "Reject", 0xFFFFE8EC, 0xFFB42335);

            LinearLayout.LayoutParams left =
                    new LinearLayout.LayoutParams(
                            0, dp(50), 1);

            left.rightMargin = dp(6);

            LinearLayout.LayoutParams right =
                    new LinearLayout.LayoutParams(
                            0, dp(50), 1);

            right.leftMargin = dp(6);

            actions.addView(approve, left);
            actions.addView(reject, right);

            approve.setEnabled(!updating);
            reject.setEnabled(!updating);

            approve.setOnClickListener(
                    v -> confirmDecision(item, "Approved"));

            reject.setOnClickListener(
                    v -> confirmDecision(item, "Rejected"));
        }
    }

    private void addAmountRow(
            LinearLayout card,
            String label,
            String amount) {

        LinearLayout row =
                new LinearLayout(requireContext());

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.addView(
                createText(label, 14, MUTED),
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView value = createText(
                amount, 14, NAVY);

        value.setTypeface(null, Typeface.BOLD);
        row.addView(value);

        card.addView(row);
    }

    private void confirmDecision(
            RentalItem rental,
            String newStatus) {

        if (updating || !ready()) return;

        String explanation;

        if ("Approved".equals(newStatus)) {
            explanation = "Approve " + rental.equipmentName
                    + " from " + rental.startDate
                    + " to " + rental.endDate + "?";
        } else {
            explanation = "Reject this rental request?";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(newStatus + " Rental")
                .setMessage(explanation)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    if ("Approved".equals(newStatus)) {
                        checkForConflicts(rental);
                    } else {
                        updateStatus(rental, "Rejected");
                    }
                })
                .show();
    }

    private void checkForConflicts(RentalItem selected) {
        if (updating || !ready()) return;

        if (selected.startDay <= 0
                || selected.endDay < selected.startDay) {
            message("Invalid booking dates.");
            return;
        }

        updating = true;
        displayRentals();

        // Read the complete availability index for
        // this one equipment item.
        rootReference.child("equipmentAvailability")
                .child(selected.equipmentId)
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (!ready()) return;

                                for (DataSnapshot reservation :
                                        snapshot.getChildren()) {

                                    if (selected.id.equals(
                                            reservation.getKey())) {
                                        continue;
                                    }

                                    Object first = reservation
                                            .child("startDay").getValue();

                                    Object last = reservation
                                            .child("endDay").getValue();

                                    if (!(first instanceof Number)
                                            || !(last instanceof Number)) {
                                        updating = false;
                                        displayRentals();
                                        message("Invalid reservation data.");
                                        return;
                                    }

                                    long from =
                                            ((Number) first).longValue();

                                    long to =
                                            ((Number) last).longValue();

                                    if (selected.startDay <= to
                                            && from <= selected.endDay) {
                                        updating = false;
                                        displayRentals();

                                        message(
                                                "These dates are already booked.");
                                        return;
                                    }
                                }

                                // Also inspect existing Approved rentals.
                                // This detects older approved bookings
                                // that haven't been copied to the index.
                                checkExistingApprovedRentals(selected);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (!ready()) return;

                                updating = false;
                                displayRentals();
                                message(error.getMessage());
                            }
                        });
    }

    private void checkExistingApprovedRentals(
            RentalItem selected) {

        ownerQuery.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!ready()) return;

                        for (DataSnapshot other :
                                snapshot.getChildren()) {

                            if (selected.id.equals(other.getKey())) {
                                continue;
                            }

                            if (!selected.equipmentId.equals(
                                    text(other, "equipmentId"))) {
                                continue;
                            }

                            if (!"Approved".equals(
                                    text(other, "status"))) {
                                continue;
                            }

                            long from = number(
                                    other, "startDay").longValue();

                            long to = number(
                                    other, "endDay").longValue();

                            if (from <= 0 || to < from) {
                                updating = false;
                                displayRentals();
                                message("Invalid approved booking dates.");
                                return;
                            }

                            if (selected.startDay <= to
                                    && from <= selected.endDay) {

                                updating = false;
                                displayRentals();

                                message(
                                        "Another approved rental "
                                                + "already uses these dates.");
                                return;
                            }
                        }

                        updating = false;
                        updateStatus(selected, "Approved");
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (!ready()) return;

                        updating = false;
                        displayRentals();
                        message(error.getMessage());
                    }
                });
    }

    private void updateStatus(
            RentalItem rental,
            String newStatus) {

        if (updating || !ready()) return;

        updating = true;
        displayRentals();

        DatabaseReference statusRef = rootReference
                .child("rentals")
                .child(rental.id)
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

                        if (!ready()) return;

                        if (error != null) {
                            updating = false;
                            displayRentals();
                            message(error.getMessage());
                            return;
                        }

                        if (!committed) {
                            updating = false;
                            displayRentals();
                            message("This request was already processed.");
                            return;
                        }

                        if ("Approved".equals(newStatus)) {
                            publishReservedDates(rental);
                        } else {
                            updating = false;
                            displayRentals();
                            message("Rental rejected.");
                        }
                    }
                });
    }

    private void publishReservedDates(RentalItem rental) {
        Map<String, Object> dates = new HashMap<>();

        dates.put("startDay", rental.startDay);
        dates.put("endDay", rental.endDay);

        DatabaseReference reservationRef = rootReference
                .child("equipmentAvailability")
                .child(rental.equipmentId)
                .child(rental.id);

        reservationRef.setValue(dates)
                .addOnCompleteListener(task -> {
                    if (!ready()) return;

                    updating = false;
                    displayRentals();

                    if (task.isSuccessful()) {
                        message(
                                "Rental approved. Dates are now reserved.");
                    } else {
                        message(
                                "Rental was approved but its dates "
                                        + "were NOT reserved. "
                                        + "Check Firebase immediately.");
                    }
                });
    }

    private String text(
            DataSnapshot snapshot,
            String field) {

        Object value =
                snapshot.child(field).getValue();

        return value instanceof String
                ? (String) value
                : "";
    }

    private Number number(
            DataSnapshot snapshot,
            String field) {

        Object value =
                snapshot.child(field).getValue();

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
            String value,
            int size,
            int color) {

        TextView text = new TextView(requireContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, dp(4), 0, dp(5));

        return text;
    }

    private Button makeButton(
            String value,
            int background,
            int foreground) {

        Button button = new Button(requireContext());

        button.setText(value);
        button.setAllCaps(false);
        button.setTextColor(foreground);

        button.setBackgroundTintList(
                ColorStateList.valueOf(background));

        return button;
    }

    private int statusColor(String status) {
        if ("Approved".equals(status)) {
            return 0xFF17804A;
        }

        if ("Rejected".equals(status)) {
            return 0xFFBE4545;
        }

        return 0xFFC47A0B;
    }

    private String money(double value) {
        return String.format(
                Locale.CANADA, "CAD $%.2f", value);
    }

    private void showEmpty(String value) {
        if (txtEmpty != null) {
            txtEmpty.setText(value);
            txtEmpty.setVisibility(View.VISIBLE);
        }

        if (rentalContainer != null) {
            rentalContainer.removeAllViews();
        }
    }

    private void message(String value) {
        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    value,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private boolean ready() {
        return isAdded() && rentalContainer != null;
    }

    @Override
    public void onDestroyView() {
        if (ownerQuery != null && rentalListener != null) {
            ownerQuery.removeEventListener(rentalListener);
        }

        ownerQuery = null;
        rentalListener = null;
        rootReference = null;

        txtCount = null;
        txtEmpty = null;
        progressBar = null;
        rentalContainer = null;

        rentals.clear();

        super.onDestroyView();
    }
}

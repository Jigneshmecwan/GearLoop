
package com.example.gearloop;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class CustomerRentalsFragment extends Fragment {

    private static final String TAG = "GearLoopRentals";

    private TextView txtCount;
    private TextView txtEmpty;
    private View progressBar;
    private LinearLayout rentalContainer;

    private Query customerQuery;
    private ValueEventListener rentalListener;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private Runnable loadingTimeout;
    private boolean firstResponseReceived = false;

    private final ArrayList<RentalItem> rentals =
            new ArrayList<>();

    private static class RentalItem {

        String id;
        String equipmentName;
        String startDate;
        String endDate;
        String status;

        long totalDays;
        long createdAt;

        double rentTotal;
        double deposit;
        double grandTotal;

        boolean demoPaid;
        String transactionId;
        double paidAmount;
    }

    public CustomerRentalsFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_customer_rentals,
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
        txtCount = view.findViewById(
                R.id.txtCustomerRentalCount);

        txtEmpty = view.findViewById(
                R.id.txtCustomerRentalEmpty);

        progressBar = view.findViewById(
                R.id.progressCustomerRentals);

        rentalContainer = view.findViewById(
                R.id.customerRentalContainer);

        // Check logged-in Customer
        FirebaseUser user = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        if (user == null) {
            showMessage(
                    "Please sign in to see your rentals.");
            return;
        }

        // Firebase Realtime Database
        DatabaseReference reference =
                FirebaseDatabase.getInstance()
                        .getReference("rentals");

        customerQuery = reference
                .orderByChild("customerId")
                .equalTo(user.getUid());

        loadRentals();
    }

    private void loadRentals() {

        txtCount.setText("Loading rentals...");
        txtEmpty.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        firstResponseReceived = false;

        // Display a message if Firebase takes too long
        loadingTimeout = () -> {

            if (!firstResponseReceived
                    && isAdded()
                    && txtCount != null) {

                progressBar.setVisibility(View.GONE);

                txtCount.setText(
                        "Still waiting for Firebase");

                txtEmpty.setText(
                        "Firebase has not returned rental data.\n"
                                + "Check your internet connection "
                                + "and Realtime Database rules.");

                txtEmpty.setVisibility(View.VISIBLE);

                Log.w(
                        TAG,
                        "Rental query has not returned yet.");
            }
        };

        handler.postDelayed(
                loadingTimeout, 12000);

        rentalListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isAdded()
                        || rentalContainer == null) {
                    return;
                }

                firstResponseReceived = true;
                stopTimeout();

                progressBar.setVisibility(View.GONE);

                rentals.clear();

                // Read Customer rentals
                for (DataSnapshot child
                        : snapshot.getChildren()) {

                    RentalItem item = new RentalItem();

                    item.id = child.getKey();

                    item.equipmentName = readText(
                            child, "equipmentName");

                    item.startDate = readText(
                            child, "startDate");

                    item.endDate = readText(
                            child, "endDate");

                    item.status = readText(
                            child, "status");

                    item.totalDays = (long) readNumber(
                            child, "totalDays");

                    item.createdAt = (long) readNumber(
                            child, "createdAt");

                    item.rentTotal = readNumber(
                            child, "rentTotal");

                    item.deposit = readNumber(
                            child, "deposit");

                    item.grandTotal = readNumber(
                            child, "grandTotal");

                    // Check demo payment record
                    DataSnapshot payment = child
                            .child("demoPayment");

                    item.demoPaid = "Paid (Demo)".equals(
                            readText(payment, "status"));

                    item.transactionId = readText(
                            payment, "transactionId");

                    item.paidAmount = readNumber(
                            payment, "amount");

                    if (item.id != null) {
                        rentals.add(item);
                    }
                }

                // Newest rental first
                Collections.sort(
                        rentals,
                        (a, b) -> Long.compare(
                                b.createdAt,
                                a.createdAt)
                );

                Log.d(
                        TAG,
                        "Customer rentals found: "
                                + rentals.size());

                displayRentals();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isAdded()
                        || txtCount == null) {
                    return;
                }

                firstResponseReceived = true;
                stopTimeout();

                progressBar.setVisibility(View.GONE);

                Log.e(
                        TAG,
                        "Firebase rental error: "
                                + error.getMessage());

                txtCount.setText(
                        "Unable to load rentals");

                txtEmpty.setText(
                        "Firebase error:\n"
                                + error.getMessage()
                                + "\n\nCheck your Realtime Database rules.");

                txtEmpty.setVisibility(View.VISIBLE);

                rentalContainer.removeAllViews();
            }
        };

        customerQuery.addValueEventListener(
                rentalListener);
    }

    private void displayRentals() {

        if (!isAdded()
                || rentalContainer == null) {
            return;
        }

        rentalContainer.removeAllViews();

        int count = rentals.size();

        txtCount.setText(
                count == 1
                        ? "1 Rental Request"
                        : count + " Rental Requests"
        );

        if (count == 0) {

            txtEmpty.setText(
                    "You have no rental requests yet.\n"
                            + "Go to Search to rent equipment.");

            txtEmpty.setVisibility(View.VISIBLE);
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

        card.setOrientation(
                LinearLayout.VERTICAL);

        card.setPadding(
                dp(17),
                dp(17),
                dp(17),
                dp(17)
        );

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(15);

        rentalContainer.addView(
                card, params);

        // Equipment name
        TextView name = createText(
                item.equipmentName.isEmpty()
                        ? "Equipment Rental"
                        : item.equipmentName,
                19,
                "#14213D"
        );

        name.setTypeface(
                null, Typeface.BOLD);

        card.addView(name);

        // Rental status
        TextView status = createText(
                "● " + item.status,
                15,
                statusColor(item.status)
        );

        status.setTypeface(
                null, Typeface.BOLD);

        card.addView(status);

        // Rental dates
        card.addView(createText(
                "Start Date: " + item.startDate,
                14,
                "#536983"
        ));

        card.addView(createText(
                "End Date: " + item.endDate,
                14,
                "#536983"
        ));

        card.addView(createText(
                "Duration: "
                        + item.totalDays + " day(s)",
                14,
                "#536983"
        ));

        // Rental cost
        card.addView(createText(
                "Rental cost: "
                        + money(item.rentTotal),
                14,
                "#536983"
        ));

        // Refundable deposit
        card.addView(createText(
                "Refundable deposit: "
                        + money(item.deposit),
                14,
                "#536983"
        ));

        // Total
        TextView total = createText(
                "Estimated total: "
                        + money(item.grandTotal),
                18,
                "#1976D2"
        );

        total.setTypeface(
                null, Typeface.BOLD);

        card.addView(total);

        // Case 1: Already paid using demo checkout
        if (item.demoPaid) {

            TextView paid = createText(
                    "✓ Paid (Demo)",
                    16,
                    "#17804A"
            );

            paid.setTypeface(
                    null, Typeface.BOLD);

            card.addView(paid);

            card.addView(createText(
                    "Transaction: "
                            + item.transactionId,
                    12,
                    "#536983"
            ));

            card.addView(createText(
                    "Demo payment amount: "
                            + money(item.paidAmount),
                    14,
                    "#536983"
            ));

            card.addView(createText(
                    "Simulated payment only. "
                            + "No real money was charged.",
                    12,
                    "#64748B"
            ));

            return;
        }

        // Case 2: Approved rental can make demo payment
        if ("Approved".equals(item.status)) {

            card.addView(createText(
                    "Your rental is approved. "
                            + "Demo payment is available.",
                    13,
                    "#17804A"
            ));

            Button payButton =
                    new Button(requireContext());

            payButton.setText(
                    "Pay Now (Demo)");

            payButton.setAllCaps(false);

            payButton.setTextColor(
                    Color.WHITE);

            payButton.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#1976D2")
                    )
            );

            LinearLayout.LayoutParams buttonParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(50)
                    );

            buttonParams.topMargin = dp(14);

            card.addView(
                    payButton,
                    buttonParams);

            // Open Demo Checkout Activity
            payButton.setOnClickListener(v -> {

                if (!isAdded()) {
                    return;
                }

                Intent intent = new Intent(
                        requireActivity(),
                        DemoCheckoutActivity.class
                );

                intent.putExtra(
                        "rentalId",
                        item.id
                );

                startActivity(intent);
            });

        } else if ("Pending".equals(item.status)) {

            // Case 3: Waiting for Owner
            card.addView(createText(
                    "Waiting for Owner approval.",
                    13,
                    "#64748B"
            ));

        } else if ("Rejected".equals(item.status)) {

            // Case 4: Rejected rental
            card.addView(createText(
                    "The Owner rejected this request. "
                            + "You can search for other equipment.",
                    13,
                    "#C62828"
            ));

        } else {

            card.addView(createText(
                    "Rental status: "
                            + item.status,
                    13,
                    "#64748B"
            ));
        }
    }

    private String readText(
            DataSnapshot snapshot,
            String field) {

        Object value = snapshot
                .child(field)
                .getValue();

        return value instanceof String
                ? (String) value
                : "";
    }

    // Safe Firebase number reading
    private double readNumber(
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
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }

        return 0;
    }

    private TextView createText(
            String value,
            int size,
            String color) {

        TextView textView =
                new TextView(requireContext());

        textView.setText(value);
        textView.setTextSize(size);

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

    private String statusColor(
            String status) {

        if ("Approved".equals(status)) {
            return "#17804A";
        }

        if ("Rejected".equals(status)) {
            return "#C62828";
        }

        if ("Pending".equals(status)) {
            return "#C47A0B";
        }

        return "#64748B";
    }

    private String money(
            double amount) {

        return String.format(
                Locale.CANADA,
                "CAD $%.2f",
                amount
        );
    }

    private void showMessage(
            String message) {

        if (progressBar != null) {
            progressBar.setVisibility(
                    View.GONE);
        }

        if (txtCount != null) {
            txtCount.setText("My Rentals");
        }

        if (txtEmpty != null) {
            txtEmpty.setText(message);
            txtEmpty.setVisibility(
                    View.VISIBLE);
        }
    }

    private void stopTimeout() {

        if (loadingTimeout != null) {

            handler.removeCallbacks(
                    loadingTimeout);

            loadingTimeout = null;
        }
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
                        + 0.5f
        );
    }

    @Override
    public void onDestroyView() {

        stopTimeout();

        if (customerQuery != null
                && rentalListener != null) {

            customerQuery.removeEventListener(
                    rentalListener);
        }

        customerQuery = null;
        rentalListener = null;

        rentalContainer = null;
        txtCount = null;
        txtEmpty = null;
        progressBar = null;

        rentals.clear();

        super.onDestroyView();
    }
}

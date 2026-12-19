
package com.example.gearloop;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class DemoCheckoutActivity extends AppCompatActivity {

    private TextView txtEquipment;
    private TextView txtDates;
    private TextView txtDays;
    private TextView txtRentalCost;
    private TextView txtDeposit;
    private TextView txtTotal;
    private TextView txtReceiptId;
    private TextView txtReceiptAmount;

    private Button btnPay;
    private Button btnDone;
    private ProgressBar progressBar;
    private LinearLayout successLayout;

    private DatabaseReference rentalReference;
    private FirebaseUser currentUser;

    private String rentalId;
    private double rentalCost;
    private double deposit;
    private double total;

    private boolean rentalReady = false;
    private boolean processing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_demo_checkout);

        currentUser = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Please sign in first",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rentalId = getIntent()
                .getStringExtra("rentalId");

        if (rentalId == null || rentalId.isEmpty()) {
            Toast.makeText(this,
                    "Rental not found",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        txtEquipment = findViewById(
                R.id.txtCheckoutEquipment);

        txtDates = findViewById(
                R.id.txtCheckoutDates);

        txtDays = findViewById(
                R.id.txtCheckoutDays);

        txtRentalCost = findViewById(
                R.id.txtCheckoutRentalCost);

        txtDeposit = findViewById(
                R.id.txtCheckoutDeposit);

        txtTotal = findViewById(
                R.id.txtCheckoutTotal);

        txtReceiptId = findViewById(
                R.id.txtDemoReceiptId);

        txtReceiptAmount = findViewById(
                R.id.txtDemoReceiptAmount);

        btnPay = findViewById(R.id.btnDemoPay);
        btnDone = findViewById(R.id.btnCheckoutDone);

        progressBar = findViewById(
                R.id.progressDemoCheckout);

        successLayout = findViewById(
                R.id.layoutPaymentSuccess);

        rentalReference = FirebaseDatabase
                .getInstance()
                .getReference("rentals")
                .child(rentalId);

        findViewById(R.id.txtCheckoutBack)
                .setOnClickListener(v -> finish());

        btnDone.setOnClickListener(v -> finish());

        btnPay.setEnabled(false);

        btnPay.setOnClickListener(
                v -> confirmPayment());

        loadRental();
    }

    private void loadRental() {

        setLoading(true);

        rentalReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!snapshot.exists()) {
                            setLoading(false);
                            showError("Rental no longer exists.");
                            finish();
                            return;
                        }

                        String customerId = readText(
                                snapshot, "customerId");

                        if (!currentUser.getUid()
                                .equals(customerId)) {

                            setLoading(false);
                            showError("This is not your rental.");
                            finish();
                            return;
                        }

                        String status = readText(
                                snapshot, "status");

                        if (!"Approved".equals(status)) {
                            setLoading(false);
                            showError(
                                    "Only approved rentals can be paid.");
                            finish();
                            return;
                        }

                        String name = readText(
                                snapshot, "equipmentName");

                        String startDate = readText(
                                snapshot, "startDate");

                        String endDate = readText(
                                snapshot, "endDate");

                        long days = (long) readNumber(
                                snapshot, "totalDays");

                        rentalCost = readNumber(
                                snapshot, "rentTotal");

                        deposit = readNumber(
                                snapshot, "deposit");

                        total = readNumber(
                                snapshot, "grandTotal");

                        if (!Double.isFinite(total)
                                || total <= 0
                                || !Double.isFinite(rentalCost)
                                || rentalCost < 0
                                || !Double.isFinite(deposit)
                                || deposit < 0
                                || Math.abs(total -
                                (rentalCost + deposit)) > 0.01) {

                            setLoading(false);
                            showError(
                                    "The rental payment details are invalid.");
                            finish();
                            return;
                        }

                        txtEquipment.setText(name);

                        txtDates.setText(
                                startDate + " to " + endDate);

                        txtDays.setText(
                                "Rental duration: "
                                        + days + " day(s)");

                        txtRentalCost.setText(
                                "Rental cost: "
                                        + money(rentalCost));

                        txtDeposit.setText(
                                "Refundable deposit: "
                                        + money(deposit));

                        txtTotal.setText(
                                "Demo Total: " + money(total));

                        if (snapshot.child("demoPayment")
                                .exists()) {

                            displayReceipt(
                                    snapshot.child("demoPayment"));

                        } else {
                            rentalReady = true;
                        }

                        setLoading(false);
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        setLoading(false);
                        showError(error.getMessage());
                    }
                });
    }

    private void confirmPayment() {

        if (!rentalReady || processing) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirm Demo Payment")
                .setMessage(
                        "Simulate a payment of "
                                + money(total)
                                + "?\n\nNo real money will be charged.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Pay (Demo)",
                        (dialog, which) -> submitDemoPayment()
                )
                .show();
    }

    private void submitDemoPayment() {

        if (!rentalReady || processing) {
            return;
        }

        setLoading(true);

        // Recheck the live rental before submitting.
        rentalReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!snapshot.exists()
                                || !"Approved".equals(
                                readText(snapshot, "status"))
                                || !currentUser.getUid().equals(
                                readText(snapshot, "customerId"))) {

                            setLoading(false);
                            showError(
                                    "This rental cannot be paid.");
                            return;
                        }

                        if (snapshot.child("demoPayment").exists()) {

                            setLoading(false);

                            displayReceipt(
                                    snapshot.child("demoPayment"));

                            Toast.makeText(
                                    DemoCheckoutActivity.this,
                                    "This rental is already marked paid.",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        double latestTotal = readNumber(
                                snapshot, "grandTotal");

                        if (!Double.isFinite(latestTotal)
                                || latestTotal <= 0) {

                            setLoading(false);
                            showError("Invalid payment amount.");
                            return;
                        }

                        total = latestTotal;
                        saveDemoPayment();
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        setLoading(false);
                        showError(error.getMessage());
                    }
                });
    }

    private void saveDemoPayment() {

        String transactionId = "DEMO-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase(Locale.ROOT);

        Map<String, Object> payment = new HashMap<>();

        payment.put(
                "transactionId", transactionId);

        payment.put(
                "customerId", currentUser.getUid());

        payment.put(
                "amount", total);

        payment.put(
                "currency", "CAD");

        payment.put(
                "method", "Demo");

        payment.put(
                "status", "Paid (Demo)");

        payment.put(
                "paidAt", ServerValue.TIMESTAMP);

        rentalReference.child("demoPayment")
                .setValue(payment)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    if (task.isSuccessful()) {

                        rentalReady = false;

                        txtReceiptId.setText(
                                "Transaction: " + transactionId);

                        txtReceiptAmount.setText(
                                "Amount: " + money(total));

                        showSuccess();

                        Toast.makeText(
                                this,
                                "Demo payment successful!",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        String message = task.getException() == null
                                ? "Demo payment failed."
                                : task.getException().getMessage();

                        showError(message);
                    }
                });
    }

    private void displayReceipt(
            DataSnapshot paymentSnapshot) {

        rentalReady = false;

        String transactionId = readText(
                paymentSnapshot, "transactionId");

        double amount = readNumber(
                paymentSnapshot, "amount");

        txtReceiptId.setText(
                "Transaction: " + transactionId);

        txtReceiptAmount.setText(
                "Amount: " + money(amount));

        showSuccess();
    }

    private void showSuccess() {

        btnPay.setVisibility(View.GONE);
        successLayout.setVisibility(View.VISIBLE);
        btnDone.setVisibility(View.VISIBLE);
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
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }

        return 0;
    }

    private String money(double amount) {

        return String.format(
                Locale.CANADA,
                "CAD $%.2f",
                amount);
    }

    private void setLoading(boolean loading) {

        processing = loading;

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE);

        btnPay.setEnabled(
                !loading && rentalReady);
    }

    private void showError(String message) {

        if (!isFinishing() && !isDestroyed()) {

            Toast.makeText(
                    this,
                    message == null
                            ? "Something went wrong."
                            : message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}

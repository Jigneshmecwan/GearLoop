
package com.example.gearloop;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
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
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class RentalBookingActivity extends AppCompatActivity {

    private TextView txtEquipmentName;
    private TextView txtEquipmentInfo;
    private TextView txtDescription;
    private TextView txtDailyPrice;
    private TextView txtDays;
    private TextView txtRentTotal;
    private TextView txtDeposit;
    private TextView txtGrandTotal;

    private Button btnStartDate;
    private Button btnEndDate;
    private Button btnSubmit;
    private ProgressBar progressBooking;

    private DatabaseReference equipmentReference;
    private DatabaseReference rentalsReference;
    private DatabaseReference usersReference;

    private FirebaseUser currentUser;

    private String equipmentId;
    private String ownerId;
    private String equipmentName;
    private String category;
    private String city;

    private double pricePerDay;
    private double deposit;

    private boolean equipmentLoaded = false;
    private boolean loading = false;

    private Long startDay = null;
    private Long endDay = null;

    private static final long DAY_MS = 86400000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_rental_booking);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        currentUser = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(
                    this,
                    "Please sign in first",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
            return;
        }

        equipmentId = getIntent()
                .getStringExtra("equipmentId");

        if (equipmentId == null
                || equipmentId.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "Equipment not found",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
            return;
        }

        equipmentReference = FirebaseDatabase
                .getInstance()
                .getReference("equipment")
                .child(equipmentId);

        rentalsReference = FirebaseDatabase
                .getInstance()
                .getReference("rentals");

        usersReference = FirebaseDatabase
                .getInstance()
                .getReference("users");

        // Connect XML views
        txtEquipmentName = findViewById(
                R.id.txtBookingEquipmentName);

        txtEquipmentInfo = findViewById(
                R.id.txtBookingEquipmentInfo);

        txtDescription = findViewById(
                R.id.txtBookingDescription);

        txtDailyPrice = findViewById(
                R.id.txtBookingDailyPrice);

        txtDays = findViewById(
                R.id.txtBookingDays);

        txtRentTotal = findViewById(
                R.id.txtBookingRentTotal);

        txtDeposit = findViewById(
                R.id.txtBookingDeposit);

        txtGrandTotal = findViewById(
                R.id.txtBookingGrandTotal);

        btnStartDate = findViewById(
                R.id.btnBookingStartDate);

        btnEndDate = findViewById(
                R.id.btnBookingEndDate);

        btnSubmit = findViewById(
                R.id.btnSubmitRental);

        progressBooking = findViewById(
                R.id.progressBooking);

        findViewById(R.id.txtBookingBack)
                .setOnClickListener(v -> finish());

        btnStartDate.setEnabled(false);
        btnEndDate.setEnabled(false);
        btnSubmit.setEnabled(false);

        btnStartDate.setOnClickListener(
                v -> openDatePicker(true));

        btnEndDate.setOnClickListener(
                v -> openDatePicker(false));

        btnSubmit.setOnClickListener(
                v -> checkCustomerAndSubmit());

        // Restore selected dates after rotation
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey("startDay")) {
                startDay = savedInstanceState
                        .getLong("startDay");
            }

            if (savedInstanceState.containsKey("endDay")) {
                endDay = savedInstanceState
                        .getLong("endDay");
            }
        }

        loadEquipment();
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState) {

        if (startDay != null) {
            outState.putLong("startDay", startDay);
        }

        if (endDay != null) {
            outState.putLong("endDay", endDay);
        }

        super.onSaveInstanceState(outState);
    }

    private void loadEquipment() {

        equipmentReference
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                if (!readEquipment(snapshot)) {
                                    showError(
                                            "Equipment is unavailable or cannot be rented.");
                                    finish();
                                    return;
                                }

                                equipmentLoaded = true;

                                txtEquipmentName.setText(
                                        equipmentName);

                                txtEquipmentInfo.setText(
                                        category + " · " + city);

                                String description = readText(
                                        snapshot, "description");

                                txtDescription.setText(
                                        description);

                                txtDailyPrice.setText(
                                        money(pricePerDay)
                                                + " / day");

                                btnStartDate.setEnabled(true);
                                btnEndDate.setEnabled(true);

                                updateSummary();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                showError(error.getMessage());
                                finish();
                            }
                        });
    }

    private boolean readEquipment(
            DataSnapshot snapshot) {

        if (!snapshot.exists()) {
            return false;
        }

        Boolean available = snapshot
                .child("available")
                .getValue(Boolean.class);

        if (!Boolean.TRUE.equals(available)) {
            return false;
        }

        String fetchedOwner = readText(
                snapshot, "ownerId");

        if (fetchedOwner.isEmpty()
                || fetchedOwner.equals(currentUser.getUid())) {
            return false;
        }

        double fetchedPrice = readNumber(
                snapshot, "pricePerDay");

        double fetchedDeposit = readNumber(
                snapshot, "deposit");

        if (!Double.isFinite(fetchedPrice)
                || fetchedPrice <= 0
                || !Double.isFinite(fetchedDeposit)
                || fetchedDeposit < 0) {
            return false;
        }

        String fetchedName = readText(
                snapshot, "name");

        if (fetchedName.isEmpty()) {
            return false;
        }

        ownerId = fetchedOwner;
        equipmentName = fetchedName;
        category = readText(snapshot, "category");
        city = readText(snapshot, "city");

        pricePerDay = fetchedPrice;
        deposit = fetchedDeposit;

        return true;
    }

    private void openDatePicker(boolean selectingStart) {

        if (loading || !equipmentLoaded) {
            return;
        }

        Calendar selection = Calendar.getInstance();

        Long previouslySelected =
                selectingStart ? startDay : endDay;

        if (previouslySelected != null) {
            Calendar utcCalendar = Calendar.getInstance(
                    TimeZone.getTimeZone("UTC"));

            utcCalendar.setTimeInMillis(previouslySelected);

            selection.set(
                    utcCalendar.get(Calendar.YEAR),
                    utcCalendar.get(Calendar.MONTH),
                    utcCalendar.get(Calendar.DAY_OF_MONTH)
            );
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (picker, year, month, dayOfMonth) -> {

                    long day = toUtcDay(
                            year, month, dayOfMonth);

                    if (selectingStart) {
                        startDay = day;

                        if (endDay != null
                                && endDay < startDay) {
                            endDay = null;
                        }

                    } else {
                        endDay = day;
                    }

                    updateSummary();
                },
                selection.get(Calendar.YEAR),
                selection.get(Calendar.MONTH),
                selection.get(Calendar.DAY_OF_MONTH)
        );

        long minimumDate = todayStartUtc();

        if (!selectingStart && startDay != null) {
            minimumDate = Math.max(
                    minimumDate, startDay);
        }

        // A small offset helps avoid device timezone
        // differences at the midnight boundary.
        dialog.getDatePicker().setMinDate(
                minimumDate + (12L * 60 * 60 * 1000)
        );

        dialog.show();
    }

    private long toUtcDay(
            int year,
            int month,
            int day) {

        Calendar calendar = Calendar.getInstance(
                TimeZone.getTimeZone("UTC"));

        calendar.clear();

        calendar.set(year, month, day);

        return calendar.getTimeInMillis();
    }

    private long todayStartUtc() {

        Calendar localToday = Calendar.getInstance();

        return toUtcDay(
                localToday.get(Calendar.YEAR),
                localToday.get(Calendar.MONTH),
                localToday.get(Calendar.DAY_OF_MONTH)
        );
    }

    private String formatDate(long day) {

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.CANADA);

        format.setTimeZone(
                TimeZone.getTimeZone("UTC"));

        return format.format(day);
    }

    private long calculateDays() {

        if (startDay == null
                || endDay == null
                || endDay < startDay) {
            return 0;
        }

        // Both the start and end dates are included.
        return ((endDay - startDay) / DAY_MS) + 1;
    }

    private boolean validDates() {

        long days = calculateDays();

        return startDay != null
                && endDay != null
                && startDay >= todayStartUtc()
                && days >= 1
                && days <= 30;
    }

    private void updateSummary() {

        btnStartDate.setText(
                startDay == null
                        ? "Select Start Date"
                        : formatDate(startDay));

        btnEndDate.setText(
                endDay == null
                        ? "Select End Date"
                        : formatDate(endDay));

        if (!equipmentLoaded || !validDates()) {

            txtDays.setText("Rental days: —");
            txtRentTotal.setText("Rental cost: —");
            txtDeposit.setText("Refundable deposit: —");
            txtGrandTotal.setText("Estimated total: —");

            btnSubmit.setEnabled(false);
            return;
        }

        long days = calculateDays();

        double rentalTotal = pricePerDay * days;
        double grandTotal = rentalTotal + deposit;

        txtDays.setText(
                "Rental days: " + days);

        txtRentTotal.setText(
                "Rental cost: " + money(rentalTotal));

        txtDeposit.setText(
                "Refundable deposit: " + money(deposit));

        txtGrandTotal.setText(
                "Estimated total: " + money(grandTotal));

        btnSubmit.setEnabled(!loading);
    }

    private void checkCustomerAndSubmit() {

        if (loading || !equipmentLoaded || !validDates()) {

            showError(
                    "Choose valid rental dates (1 to 30 days).");
            return;
        }

        FirebaseUser activeUser = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        if (activeUser == null
                || !activeUser.getUid()
                .equals(currentUser.getUid())) {

            showError("Please sign in again.");
            return;
        }

        setLoading(true);

        usersReference
                .child(activeUser.getUid())
                .child("role")
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                String role = snapshot
                                        .getValue(String.class);

                                if (!"Customer".equals(role)) {
                                    setLoading(false);

                                    showError(
                                            "Only Customers can request rentals.");
                                    return;
                                }

                                verifyEquipmentAndSave();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                setLoading(false);
                                showError(error.getMessage());
                            }
                        });
    }

    private void verifyEquipmentAndSave() {

        equipmentReference
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                if (!readEquipment(snapshot)) {

                                    setLoading(false);

                                    showError(
                                            "Equipment is no longer available.");
                                    return;
                                }

                                if (!validDates()) {

                                    setLoading(false);

                                    showError(
                                            "Your rental dates are no longer valid.");
                                    return;
                                }

                                updateSummary();
                                saveRental();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                setLoading(false);
                                showError(error.getMessage());
                            }
                        });
    }

    private void saveRental() {

        if (!validDates()) {
            setLoading(false);
            showError("Please select valid dates.");
            return;
        }

        DatabaseReference newRental =
                rentalsReference.push();

        String rentalId = newRental.getKey();

        if (rentalId == null) {
            setLoading(false);
            showError("Could not generate rental ID.");
            return;
        }

        long days = calculateDays();

        double rentTotal = pricePerDay * days;

        Map<String, Object> rental = new HashMap<>();

        rental.put("rentalId", rentalId);
        rental.put("equipmentId", equipmentId);
        rental.put("equipmentName", equipmentName);

        rental.put("customerId",
                currentUser.getUid());

        rental.put("ownerId", ownerId);

        rental.put("startDate",
                formatDate(startDay));

        rental.put("endDate",
                formatDate(endDay));

        rental.put("startDay", startDay);
        rental.put("endDay", endDay);
        rental.put("totalDays", days);

        rental.put("pricePerDay", pricePerDay);
        rental.put("deposit", deposit);
        rental.put("rentTotal", rentTotal);

        rental.put("grandTotal",
                rentTotal + deposit);

        rental.put("status", "Pending");

        rental.put("createdAt",
                com.google.firebase.database.ServerValue.TIMESTAMP);

        newRental.setValue(rental)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Rental request submitted successfully!",
                                Toast.LENGTH_LONG
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        String message =
                                task.getException() == null
                                        ? "Could not submit rental request."
                                        : task.getException().getMessage();

                        showError(message);
                    }
                });
    }

    private String readText(
            DataSnapshot snapshot,
            String field) {

        String value = snapshot.child(field)
                .getValue(String.class);

        return value == null ? "" : value;
    }

    // Important: never use getValue(Number.class).
    // Firebase supports Long/Double and raw Object values.
    private double readNumber(
            DataSnapshot snapshot,
            String field) {

        Object value = snapshot.child(field).getValue();

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        if (value instanceof String) {
            try {
                return Double.parseDouble(
                        (String) value);
            } catch (NumberFormatException ignored) {
                return 0.0;
            }
        }

        return 0.0;
    }

    private String money(double amount) {

        return String.format(
                Locale.CANADA,
                "CAD $%.2f",
                amount);
    }

    private void setLoading(boolean value) {

        loading = value;

        progressBooking.setVisibility(
                loading ? View.VISIBLE : View.GONE);

        btnStartDate.setEnabled(
                !loading && equipmentLoaded);

        btnEndDate.setEnabled(
                !loading && equipmentLoaded);

        btnSubmit.setEnabled(
                !loading && equipmentLoaded && validDates());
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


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
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
    private TextView txtNotice;

    private Button btnStartDate;
    private Button btnEndDate;
    private Button btnSubmit;
    private ProgressBar progressBooking;

    private DatabaseReference equipmentRef;
    private DatabaseReference availabilityRef;
    private DatabaseReference rentalsRef;
    private DatabaseReference usersRef;

    private ValueEventListener availabilityListener;

    private String equipmentId;
    private String ownerId;
    private String equipmentName;
    private String category;
    private String city;

    private double pricePerDay;
    private double deposit;

    private Long startDay;
    private Long endDay;

    private boolean equipmentLoaded = false;
    private boolean availabilityLoaded = false;
    private boolean loading = false;

    private final ArrayList<long[]> bookedRanges =
            new ArrayList<>();

    private static final long DAY_MS = 86400000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_rental_booking);

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            message("Please sign in first.");
            finish();
            return;
        }

        equipmentId = getIntent().getStringExtra("equipmentId");

        if (equipmentId == null || equipmentId.trim().isEmpty()) {
            message("Equipment ID is missing.");
            finish();
            return;
        }

        FirebaseDatabase db = FirebaseDatabase.getInstance();

        equipmentRef = db.getReference("equipment")
                .child(equipmentId);

        availabilityRef = db.getReference("equipmentAvailability")
                .child(equipmentId);

        rentalsRef = db.getReference("rentals");
        usersRef = db.getReference("users");

        connectViews();

        findViewById(R.id.txtBookingBack)
                .setOnClickListener(v -> finish());

        btnStartDate.setOnClickListener(v -> openDatePicker(true));
        btnEndDate.setOnClickListener(v -> openDatePicker(false));
        btnSubmit.setOnClickListener(v -> submitRental());

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey("startDay")) {
                startDay = savedInstanceState.getLong("startDay");
            }

            if (savedInstanceState.containsKey("endDay")) {
                endDay = savedInstanceState.getLong("endDay");
            }
        }

        updateSummary();
        loadEquipment();
    }

    private void connectViews() {
        txtEquipmentName = findViewById(
                R.id.txtBookingEquipmentName);

        txtEquipmentInfo = findViewById(
                R.id.txtBookingEquipmentInfo);

        txtDescription = findViewById(
                R.id.txtBookingDescription);

        txtDailyPrice = findViewById(
                R.id.txtBookingDailyPrice);

        txtDays = findViewById(R.id.txtBookingDays);
        txtRentTotal = findViewById(R.id.txtBookingRentTotal);
        txtDeposit = findViewById(R.id.txtBookingDeposit);
        txtGrandTotal = findViewById(R.id.txtBookingGrandTotal);
        txtNotice = findViewById(R.id.txtBookingNotice);

        btnStartDate = findViewById(R.id.btnBookingStartDate);
        btnEndDate = findViewById(R.id.btnBookingEndDate);
        btnSubmit = findViewById(R.id.btnSubmitRental);

        progressBooking = findViewById(R.id.progressBooking);
    }

    private void loadEquipment() {
        txtNotice.setText("Loading equipment...");

        equipmentRef.addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!active()) return;

                        if (!applyEquipment(snapshot)) {
                            message("This equipment is unavailable.");
                            finish();
                            return;
                        }

                        equipmentLoaded = true;

                        txtEquipmentName.setText(equipmentName);
                        txtEquipmentInfo.setText(category + " · " + city);
                        txtDescription.setText(
                                text(snapshot, "description"));

                        txtDailyPrice.setText(
                                money(pricePerDay) + " / day");

                        updateSummary();
                        listenForAvailability();
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (!active()) return;
                        txtNotice.setText(error.getMessage());
                        updateSummary();
                    }
                });
    }

    private boolean applyEquipment(DataSnapshot snapshot) {
        if (!snapshot.exists()) return false;

        if (!Boolean.TRUE.equals(snapshot.child("available")
                .getValue(Boolean.class))) {
            return false;
        }

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) return false;

        String foundOwner = text(snapshot, "ownerId");
        String foundName = text(snapshot, "name");

        double foundPrice = number(snapshot, "pricePerDay");
        double foundDeposit = number(snapshot, "deposit");

        if (foundOwner.isEmpty()
                || foundOwner.equals(user.getUid())
                || foundName.isEmpty()
                || !Double.isFinite(foundPrice)
                || foundPrice <= 0
                || !Double.isFinite(foundDeposit)
                || foundDeposit < 0) {
            return false;
        }

        ownerId = foundOwner;
        equipmentName = foundName;
        category = text(snapshot, "category");
        city = text(snapshot, "city");
        pricePerDay = foundPrice;
        deposit = foundDeposit;

        return true;
    }

    private void listenForAvailability() {
        availabilityLoaded = false;
        txtNotice.setText("Checking reserved dates...");
        updateSummary();

        availabilityListener = new ValueEventListener() {
            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!active()) return;

                ArrayList<long[]> freshRanges = new ArrayList<>();

                for (DataSnapshot booking : snapshot.getChildren()) {
                    Object fromValue = booking.child("startDay")
                            .getValue();

                    Object toValue = booking.child("endDay")
                            .getValue();

                    if (!(fromValue instanceof Number)
                            || !(toValue instanceof Number)) {
                        availabilityLoaded = false;
                        txtNotice.setText(
                                "Invalid availability data in Firebase.");
                        updateSummary();
                        return;
                    }

                    long from = ((Number) fromValue).longValue();
                    long to = ((Number) toValue).longValue();

                    if (from <= 0 || to < from) {
                        availabilityLoaded = false;
                        txtNotice.setText(
                                "Invalid reserved date range.");
                        updateSummary();
                        return;
                    }

                    freshRanges.add(new long[]{from, to});
                }

                bookedRanges.clear();
                bookedRanges.addAll(freshRanges);
                availabilityLoaded = true;

                showBookedDates();
                updateSummary();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!active()) return;

                availabilityLoaded = false;
                bookedRanges.clear();

                txtNotice.setText(
                        "Unable to check availability: "
                                + error.getMessage());

                updateSummary();
            }
        };

        availabilityRef.addValueEventListener(
                availabilityListener);
    }

    private void showBookedDates() {
        if (bookedRanges.isEmpty()) {
            txtNotice.setText(
                    "No reserved dates found. "
                            + "Choose your preferred dates.");
            return;
        }

        StringBuilder builder = new StringBuilder(
                "Already booked:");

        for (long[] range : bookedRanges) {
            builder.append("\n")
                    .append(formatDate(range[0]))
                    .append(" to ")
                    .append(formatDate(range[1]));
        }

        txtNotice.setText(builder.toString());
    }

    private void openDatePicker(boolean selectingStart) {
        if (!equipmentLoaded || loading) return;

        if (!selectingStart && startDay == null) {
            message("Select a start date first.");
            return;
        }

        Calendar initial = Calendar.getInstance();
        Long existing = selectingStart ? startDay : endDay;

        if (existing != null) {
            Calendar utc = Calendar.getInstance(
                    TimeZone.getTimeZone("UTC"));

            utc.setTimeInMillis(existing);

            initial.set(
                    utc.get(Calendar.YEAR),
                    utc.get(Calendar.MONTH),
                    utc.get(Calendar.DAY_OF_MONTH)
            );
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (picker, year, month, day) -> {

                    long chosen = toUtcDay(year, month, day);

                    if (chosen < todayUtc()) {
                        message("Past dates are not allowed.");
                        return;
                    }

                    if (selectingStart) {
                        if (availabilityLoaded && isBooked(chosen)) {
                            message("This date is already booked.");
                            return;
                        }

                        startDay = chosen;

                        // Avoid leaving an outdated end date.
                        if (endDay != null) {
                            if (endDay < chosen
                                    || (availabilityLoaded
                                    && hasConflict(chosen, endDay))) {
                                endDay = null;
                            }
                        }
                    } else {
                        if (startDay == null || chosen < startDay) {
                            message("End date must be after start date.");
                            return;
                        }

                        if (availabilityLoaded
                                && hasConflict(startDay, chosen)) {
                            message("These dates overlap a reservation.");
                            return;
                        }

                        endDay = chosen;
                    }

                    updateSummary();
                },
                initial.get(Calendar.YEAR),
                initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH)
        );

        Calendar minimum = Calendar.getInstance();
        minimum.set(Calendar.HOUR_OF_DAY, 0);
        minimum.set(Calendar.MINUTE, 0);
        minimum.set(Calendar.SECOND, 0);
        minimum.set(Calendar.MILLISECOND, 0);

        if (!selectingStart && startDay != null) {
            Calendar utc = Calendar.getInstance(
                    TimeZone.getTimeZone("UTC"));

            utc.setTimeInMillis(startDay);

            minimum.set(
                    utc.get(Calendar.YEAR),
                    utc.get(Calendar.MONTH),
                    utc.get(Calendar.DAY_OF_MONTH)
            );
        }

        dialog.getDatePicker().setMinDate(
                minimum.getTimeInMillis());

        dialog.show();
    }

    private boolean isBooked(long day) {
        for (long[] range : bookedRanges) {
            if (range[0] <= day && day <= range[1]) {
                return true;
            }
        }
        return false;
    }

    private boolean hasConflict(long from, long to) {
        for (long[] range : bookedRanges) {
            if (from <= range[1] && range[0] <= to) {
                return true;
            }
        }
        return false;
    }

    private boolean validDates() {
        if (startDay == null || endDay == null) return false;

        if (startDay < todayUtc() || endDay < startDay) {
            return false;
        }

        long totalDays = (endDay - startDay) / DAY_MS + 1;

        return totalDays >= 1 && totalDays <= 30;
    }

    private void updateSummary() {
        if (btnStartDate == null) return;

        // Date pickers still work if the availability
        // query is loading. Submission does not.
        btnStartDate.setEnabled(equipmentLoaded && !loading);

        btnEndDate.setEnabled(
                equipmentLoaded
                        && startDay != null
                        && !loading);

        btnStartDate.setText(startDay == null
                ? "Select Start Date"
                : formatDate(startDay));

        btnEndDate.setText(endDay == null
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

        long days = (endDay - startDay) / DAY_MS + 1;

        double rentalCost = pricePerDay * days;

        txtDays.setText("Rental days: " + days);
        txtRentTotal.setText(
                "Rental cost: " + money(rentalCost));

        txtDeposit.setText(
                "Refundable deposit: " + money(deposit));

        txtGrandTotal.setText(
                "Estimated total: " + money(rentalCost + deposit));

        boolean blocked = availabilityLoaded
                && hasConflict(startDay, endDay);

        btnSubmit.setEnabled(
                availabilityLoaded && !blocked && !loading);

        if (blocked) {
            txtNotice.setText(
                    "Selected dates are already reserved. "
                            + "Choose different dates.");
        }
    }

    private void submitRental() {
        if (loading || !equipmentLoaded || !availabilityLoaded
                || !validDates()
                || hasConflict(startDay, endDay)) {

            message("Choose available dates first.");
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            message("Please sign in again.");
            return;
        }

        String customerUid = user.getUid();

        setLoading(true);

        usersRef.child(customerUid).child("role")
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {
                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (!active()) return;

                                if (!"Customer".equals(
                                        snapshot.getValue(String.class))) {

                                    setLoading(false);
                                    message("Only Customers can rent.");
                                    return;
                                }

                                verifyEquipment(customerUid);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (!active()) return;

                                setLoading(false);
                                message(error.getMessage());
                            }
                        });
    }

    private void verifyEquipment(String customerUid) {
        equipmentRef.addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!active()) return;

                        if (!applyEquipment(snapshot) || !validDates()) {
                            setLoading(false);
                            message("Equipment or dates are unavailable.");
                            return;
                        }

                        verifyDatesAndSave(customerUid);
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (!active()) return;

                        setLoading(false);
                        message(error.getMessage());
                    }
                });
    }

    private void verifyDatesAndSave(String customerUid) {
        availabilityRef.addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (!active()) return;

                        for (DataSnapshot booking :
                                snapshot.getChildren()) {

                            Object a = booking.child("startDay").getValue();
                            Object b = booking.child("endDay").getValue();

                            if (!(a instanceof Number)
                                    || !(b instanceof Number)) {

                                setLoading(false);
                                message("Invalid availability data.");
                                return;
                            }

                            long from = ((Number) a).longValue();
                            long to = ((Number) b).longValue();

                            if (from <= 0 || to < from) {
                                setLoading(false);
                                message("Invalid reserved dates.");
                                return;
                            }

                            if (startDay <= to && from <= endDay) {
                                setLoading(false);
                                message("These dates are already booked.");
                                return;
                            }
                        }

                        saveRental(customerUid);
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (!active()) return;

                        setLoading(false);
                        message("Availability error: "
                                + error.getMessage());
                    }
                });
    }

    private void saveRental(String customerUid) {
        DatabaseReference newRental = rentalsRef.push();
        String rentalId = newRental.getKey();

        if (rentalId == null) {
            setLoading(false);
            message("Could not create a rental ID.");
            return;
        }

        long days = (endDay - startDay) / DAY_MS + 1;

        double rentTotal = pricePerDay * days;
        double grandTotal = rentTotal + deposit;

        Map<String, Object> data = new HashMap<>();

        data.put("rentalId", rentalId);
        data.put("equipmentId", equipmentId);
        data.put("equipmentName", equipmentName);
        data.put("customerId", customerUid);
        data.put("ownerId", ownerId);

        data.put("startDate", formatDate(startDay));
        data.put("endDate", formatDate(endDay));
        data.put("startDay", startDay);
        data.put("endDay", endDay);

        data.put("totalDays", days);
        data.put("pricePerDay", pricePerDay);
        data.put("deposit", deposit);
        data.put("rentTotal", rentTotal);
        data.put("grandTotal", grandTotal);

        data.put("status", "Pending");
        data.put("createdAt", ServerValue.TIMESTAMP);

        newRental.setValue(data)
                .addOnCompleteListener(task -> {
                    if (!active()) return;

                    setLoading(false);

                    if (task.isSuccessful()) {
                        Toast.makeText(
                                this,
                                "Rental request submitted!",
                                Toast.LENGTH_LONG
                        ).show();

                        setResult(RESULT_OK);
                        finish();
                    } else {
                        message(task.getException() == null
                                ? "Rental request failed."
                                : task.getException().getMessage());
                    }
                });
    }

    private String text(DataSnapshot snapshot, String field) {
        Object value = snapshot.child(field).getValue();

        return value instanceof String ? (String) value : "";
    }

    private double number(DataSnapshot snapshot, String field) {
        Object value = snapshot.child(field).getValue();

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

    private long toUtcDay(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance(
                TimeZone.getTimeZone("UTC"));

        calendar.clear();
        calendar.set(year, month, day);

        return calendar.getTimeInMillis();
    }

    private long todayUtc() {
        Calendar now = Calendar.getInstance();

        return toUtcDay(
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH));
    }

    private String formatDate(long value) {
        SimpleDateFormat formatter =
                new SimpleDateFormat("yyyy-MM-dd", Locale.CANADA);

        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));

        return formatter.format(value);
    }

    private String money(double value) {
        return String.format(
                Locale.CANADA, "CAD $%.2f", value);
    }

    private void setLoading(boolean value) {
        loading = value;

        progressBooking.setVisibility(
                value ? View.VISIBLE : View.GONE);

        updateSummary();
    }

    private boolean active() {
        return !isFinishing() && !isDestroyed();
    }

    private void message(String value) {
        if (active()) {
            Toast.makeText(
                    this, value, Toast.LENGTH_LONG).show();
        }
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

    @Override
    protected void onDestroy() {
        if (availabilityRef != null
                && availabilityListener != null) {

            availabilityRef.removeEventListener(
                    availabilityListener);
        }

        super.onDestroy();
    }
}

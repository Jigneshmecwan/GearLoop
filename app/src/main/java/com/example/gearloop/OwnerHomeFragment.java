
package com.example.gearloop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

import java.util.Locale;

public class OwnerHomeFragment extends Fragment {

    private TextView txtEquipmentCount;
    private TextView txtApprovedCount;
    private TextView txtPendingCount;
    private TextView txtEarnings;
    private TextView txtDemoPaid;
    private TextView txtMessage;

    private Query equipmentQuery;
    private Query rentalQuery;

    private ValueEventListener equipmentListener;
    private ValueEventListener rentalListener;

    private boolean equipmentLoaded;
    private boolean rentalsLoaded;

    private boolean equipmentError;
    private boolean rentalsError;

    public OwnerHomeFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_owner_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        TextView txtWelcome =
                view.findViewById(R.id.txtOwnerWelcome);

        txtEquipmentCount =
                view.findViewById(R.id.txtOwnerEquipmentCount);

        txtApprovedCount =
                view.findViewById(R.id.txtOwnerApprovedCount);

        txtPendingCount =
                view.findViewById(R.id.txtOwnerPendingCount);

        txtEarnings =
                view.findViewById(R.id.txtOwnerEarnings);

        txtDemoPaid =
                view.findViewById(R.id.txtOwnerDemoPaid);

        txtMessage =
                view.findViewById(R.id.txtOwnerHomeMessage);

        String name = "";

        if (getArguments() != null) {
            name = getArguments()
                    .getString("userName", "");
        }

        if (!name.trim().isEmpty()) {
            txtWelcome.setText(
                    "Welcome, " + name + "!");
        }

        // Equipment shortcut

        view.findViewById(R.id.btnViewEquipment)
                .setOnClickListener(v -> {

                    if (getActivity()
                            instanceof OwnerDashboardActivity) {

                        ((OwnerDashboardActivity) getActivity())
                                .showTab("equipment");
                    }
                });

        // Rental requests shortcut

        view.findViewById(R.id.btnViewOwnerRentals)
                .setOnClickListener(v -> {

                    if (getActivity()
                            instanceof OwnerDashboardActivity) {

                        ((OwnerDashboardActivity) getActivity())
                                .showTab("rentals");
                    }
                });

        FirebaseUser user = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        if (user == null) {

            txtMessage.setText(
                    "Please sign in to view your dashboard.");

            return;
        }

        String uid = user.getUid();

        DatabaseReference root = FirebaseDatabase
                .getInstance()
                .getReference();

        equipmentQuery = root
                .child("equipment")
                .orderByChild("ownerId")
                .equalTo(uid);

        rentalQuery = root
                .child("rentals")
                .orderByChild("ownerId")
                .equalTo(uid);

        loadDashboard();
    }

    private void loadDashboard() {

        equipmentLoaded = false;
        rentalsLoaded = false;

        equipmentError = false;
        rentalsError = false;

        txtMessage.setText("Loading dashboard...");

        equipmentListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isViewReady()) {
                    return;
                }

                equipmentLoaded = true;
                equipmentError = false;

                long count = snapshot.getChildrenCount();

                txtEquipmentCount.setText(
                        count + "\nMy Equipment"
                );

                updateStatusMessage();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isViewReady()) {
                    return;
                }

                equipmentLoaded = true;
                equipmentError = true;

                txtEquipmentCount.setText(
                        "—\nMy Equipment");

                updateStatusMessage();
            }
        };

        equipmentQuery.addValueEventListener(
                equipmentListener
        );

        rentalListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!isViewReady()) {
                    return;
                }

                rentalsLoaded = true;
                rentalsError = false;

                long pendingCount = 0;
                long approvedCount = 0;

                double approvedRentalValue = 0;
                double demoPaidRentalFees = 0;

                for (DataSnapshot rental
                        : snapshot.getChildren()) {

                    String status = readString(
                            rental, "status");

                    if ("Pending".equals(status)) {

                        pendingCount++;
                    }

                    if ("Approved".equals(status)) {

                        approvedCount++;

                        double fee = readAmount(
                                rental, "rentTotal");

                        approvedRentalValue += fee;

                        DataSnapshot payment = rental
                                .child("demoPayment");

                        String paymentStatus = readString(
                                payment, "status");

                        if ("Paid (Demo)".equals(paymentStatus)) {

                            demoPaidRentalFees += fee;
                        }
                    }
                }

                txtApprovedCount.setText(
                        approvedCount
                                + "\nApproved Rentals");

                txtPendingCount.setText(
                        "Pending requests: "
                                + pendingCount);

                txtEarnings.setText(
                        formatMoney(approvedRentalValue));

                txtDemoPaid.setText(
                        "Demo-paid rental fees: "
                                + formatMoney(
                                demoPaidRentalFees));

                updateStatusMessage();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!isViewReady()) {
                    return;
                }

                rentalsLoaded = true;
                rentalsError = true;

                txtApprovedCount.setText(
                        "—\nApproved Rentals");

                txtPendingCount.setText(
                        "Pending requests: —");

                txtEarnings.setText("—");

                txtDemoPaid.setText(
                        "Demo-paid rental fees: —");

                updateStatusMessage();
            }
        };

        rentalQuery.addValueEventListener(
                rentalListener
        );
    }

    private void updateStatusMessage() {

        if (!isViewReady()) {
            return;
        }

        if (equipmentError || rentalsError) {

            txtMessage.setText(
                    "Some dashboard data could not be loaded. "
                            + "Check your connection or Firebase permissions.");

        } else if (equipmentLoaded && rentalsLoaded) {

            txtMessage.setText(
                    "Dashboard updated from Firebase.");

        } else {

            txtMessage.setText(
                    "Loading dashboard...");
        }
    }

    private boolean isViewReady() {

        return isAdded()
                && txtMessage != null;
    }

    private String readString(
            DataSnapshot snapshot,
            String key) {

        Object value = snapshot
                .child(key)
                .getValue();

        if (value instanceof String) {
            return (String) value;
        }

        return "";
    }

    private double readAmount(
            DataSnapshot snapshot,
            String key) {

        Object value = snapshot
                .child(key)
                .getValue();

        double result = 0;

        if (value instanceof Number) {

            result = ((Number) value)
                    .doubleValue();

        } else if (value instanceof String) {

            try {

                result = Double.parseDouble(
                        (String) value);

            } catch (NumberFormatException ignored) {

                return 0;
            }
        }

        if (!Double.isFinite(result)
                || result < 0) {

            return 0;
        }

        return result;
    }

    private String formatMoney(double value) {

        return String.format(
                Locale.CANADA,
                "CAD $%.2f",
                value
        );
    }

    @Override
    public void onDestroyView() {

        if (equipmentQuery != null
                && equipmentListener != null) {

            equipmentQuery.removeEventListener(
                    equipmentListener);
        }

        if (rentalQuery != null
                && rentalListener != null) {

            rentalQuery.removeEventListener(
                    rentalListener);
        }

        equipmentListener = null;
        rentalListener = null;

        equipmentQuery = null;
        rentalQuery = null;

        txtEquipmentCount = null;
        txtApprovedCount = null;
        txtPendingCount = null;
        txtEarnings = null;
        txtDemoPaid = null;
        txtMessage = null;

        super.onDestroyView();
    }
}

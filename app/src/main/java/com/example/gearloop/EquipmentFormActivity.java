
package com.example.gearloop;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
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
import java.util.Map;

public class EquipmentFormActivity extends AppCompatActivity {

    private EditText edtName;
    private EditText edtDescription;
    private EditText edtPrice;
    private EditText edtDeposit;
    private EditText edtCity;

    private Spinner spinnerCategory;
    private CheckBox checkAvailable;
    private Button btnSave;
    private ProgressBar progressSave;
    private TextView txtTitle;

    private DatabaseReference equipmentReference;
    private FirebaseUser currentUser;

    private String equipmentId;
    private boolean isEditing;
    private boolean recordLoaded;
    private boolean saving;

    private final String[] categories = {
            "Cameras",
            "Tools",
            "Gaming",
            "Camping",
            "Electronics",
            "Sports",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_equipment_form);

        currentUser = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (currentUser == null) {
            showErrorAndFinish("Please sign in first");
            return;
        }

        equipmentReference = FirebaseDatabase
                .getInstance()
                .getReference("equipment");

        edtName = findViewById(R.id.edtEquipmentName);

        edtDescription = findViewById(
                R.id.edtEquipmentDescription);

        edtPrice = findViewById(
                R.id.edtEquipmentPrice);

        edtDeposit = findViewById(
                R.id.edtEquipmentDeposit);

        edtCity = findViewById(
                R.id.edtEquipmentCity);

        spinnerCategory = findViewById(
                R.id.spinnerEquipmentCategory);

        checkAvailable = findViewById(
                R.id.checkEquipmentAvailable);

        btnSave = findViewById(
                R.id.btnSaveEquipment);

        progressSave = findViewById(
                R.id.progressSaveEquipment);

        txtTitle = findViewById(
                R.id.txtEquipmentFormTitle);

        findViewById(R.id.txtEquipmentBack)
                .setOnClickListener(v -> finish());

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categories
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(adapter);

        equipmentId = getIntent()
                .getStringExtra("equipmentId");

        isEditing = equipmentId != null
                && !equipmentId.isEmpty();

        if (isEditing) {
            txtTitle.setText("Edit equipment.");
            btnSave.setText("Save Changes");
            btnSave.setEnabled(false);
            loadEquipment();
        } else {
            recordLoaded = true;
            btnSave.setText("Publish Equipment");
        }

        btnSave.setOnClickListener(
                v -> saveEquipment());
    }

    private void loadEquipment() {

        equipmentReference.child(equipmentId)
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                if (!snapshot.exists()) {
                                    showErrorAndFinish(
                                            "Equipment not found");
                                    return;
                                }

                                String ownerId = snapshot
                                        .child("ownerId")
                                        .getValue(String.class);

                                if (!currentUser.getUid()
                                        .equals(ownerId)) {

                                    showErrorAndFinish(
                                            "You cannot edit this listing");
                                    return;
                                }

                                edtName.setText(readString(
                                        snapshot, "name"));

                                edtDescription.setText(
                                        readString(
                                                snapshot,
                                                "description"
                                        ));

                                edtCity.setText(readString(
                                        snapshot, "city"));

                                edtPrice.setText(
                                        String.valueOf(
                                                readNumber(
                                                        snapshot,
                                                        "pricePerDay"
                                                )
                                        ));

                                edtDeposit.setText(
                                        String.valueOf(
                                                readNumber(
                                                        snapshot,
                                                        "deposit"
                                                )
                                        ));

                                String category = readString(
                                        snapshot, "category");

                                for (int i = 0;
                                     i < categories.length; i++) {

                                    if (categories[i].equals(category)) {
                                        spinnerCategory.setSelection(i);
                                        break;
                                    }
                                }

                                Boolean available = snapshot
                                        .child("available")
                                        .getValue(Boolean.class);

                                checkAvailable.setChecked(
                                        Boolean.TRUE.equals(available));

                                recordLoaded = true;
                                btnSave.setEnabled(true);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (!isFinishing()) {
                                    showErrorAndFinish(
                                            "Could not load equipment: "
                                                    + error.getMessage());
                                }
                            }
                        });
    }

    private void saveEquipment() {

        if (!recordLoaded || saving) return;

        String name = edtName.getText()
                .toString().trim();

        String description = edtDescription
                .getText().toString().trim();

        String priceText = edtPrice.getText()
                .toString().trim();

        String depositText = edtDeposit.getText()
                .toString().trim();

        String city = edtCity.getText()
                .toString().trim();

        String category = spinnerCategory
                .getSelectedItem().toString();

        if (TextUtils.isEmpty(name)) {
            edtName.setError("Enter equipment name");
            edtName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(description)) {
            edtDescription.setError("Enter description");
            edtDescription.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(city)) {
            edtCity.setError("Enter city");
            edtCity.requestFocus();
            return;
        }

        double price;
        double deposit;

        try {
            price = Double.parseDouble(priceText);
            deposit = Double.parseDouble(depositText);
        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Enter valid price and deposit amounts",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (!Double.isFinite(price) || price <= 0) {
            edtPrice.setError(
                    "Price must be greater than 0");
            edtPrice.requestFocus();
            return;
        }

        if (!Double.isFinite(deposit) || deposit < 0) {
            edtDeposit.setError(
                    "Deposit cannot be negative");
            edtDeposit.requestFocus();
            return;
        }

        setLoading(true);

        Map<String, Object> data = new HashMap<>();

        data.put("name", name);
        data.put("description", description);
        data.put("category", category);
        data.put("pricePerDay", price);
        data.put("deposit", deposit);
        data.put("city", city);

        data.put("available",
                checkAvailable.isChecked());

        data.put("updatedAt",
                ServerValue.TIMESTAMP);

        if (isEditing) {
            updateEquipment(data);
        } else {
            createEquipment(data);
        }
    }

    private void updateEquipment(
            Map<String, Object> data) {

        DatabaseReference reference =
                equipmentReference.child(equipmentId);

        reference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        String ownerId = snapshot
                                .child("ownerId")
                                .getValue(String.class);

                        FirebaseUser signedIn =
                                FirebaseAuth.getInstance()
                                        .getCurrentUser();

                        if (!snapshot.exists()
                                || signedIn == null
                                || !signedIn.getUid().equals(ownerId)) {

                            setLoading(false);

                            Toast.makeText(
                                    EquipmentFormActivity.this,
                                    "Listing is unavailable",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        reference.updateChildren(data)
                                .addOnCompleteListener(task ->
                                        finishSave(
                                                task.isSuccessful(),
                                                "Equipment updated"
                                        )
                                );
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setLoading(false);

                        Toast.makeText(
                                EquipmentFormActivity.this,
                                error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void createEquipment(
            Map<String, Object> data) {

        DatabaseReference reference =
                equipmentReference.push();

        String newId = reference.getKey();

        if (newId == null) {
            setLoading(false);
            Toast.makeText(
                    this,
                    "Could not generate equipment ID",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        data.put("equipmentId", newId);
        data.put("ownerId", currentUser.getUid());
        data.put("createdAt", ServerValue.TIMESTAMP);

        reference.setValue(data)
                .addOnCompleteListener(task ->
                        finishSave(
                                task.isSuccessful(),
                                "Equipment added successfully"
                        )
                );
    }

    private String readString(
            DataSnapshot snapshot,
            String key) {

        Object value = snapshot.child(key).getValue();

        return value instanceof String
                ? (String) value
                : "";
    }

    private double readNumber(
            DataSnapshot snapshot,
            String key) {

        Object value = snapshot.child(key).getValue();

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

    private void finishSave(
            boolean success,
            String message) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        setLoading(false);

        if (success) {

            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();

            setResult(RESULT_OK);
            finish();

        } else {

            Toast.makeText(
                    this,
                    "Could not save equipment. Check Firebase.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void setLoading(boolean loading) {

        saving = loading;

        btnSave.setEnabled(!loading && recordLoaded);

        progressSave.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    private void showErrorAndFinish(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();

        finish();
    }
}

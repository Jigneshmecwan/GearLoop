
package com.example.gearloop;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText edtEmail;
    private Button btnReset;
    private TextView txtBack, txtBackToLogin;
    private ProgressBar progressReset;

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        getWindow().setStatusBarColor(0xFFF7FAFF);
        getWindow().setNavigationBarColor(0xFFF7FAFF);

        edtEmail = findViewById(R.id.edtEmail);
        btnReset = findViewById(R.id.btnReset);
        txtBack = findViewById(R.id.txtBack);
        txtBackToLogin = findViewById(R.id.txtBackToLogin);
        progressReset = findViewById(R.id.progressReset);

        firebaseAuth = FirebaseAuth.getInstance();

        txtBack.setOnClickListener(v -> finish());

        txtBackToLogin.setOnClickListener(v -> finish());

        btnReset.setOnClickListener(v -> resetPassword());
    }

    private void resetPassword() {

        String email = edtEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            edtEmail.setError("Please enter your email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Enter a valid email address");
            edtEmail.requestFocus();
            return;
        }

        btnReset.setEnabled(false);
        btnReset.setText("Sending...");
        progressReset.setVisibility(View.VISIBLE);

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(this, task -> {

                    btnReset.setEnabled(true);
                    btnReset.setText("Send Reset Link");
                    progressReset.setVisibility(View.GONE);

                    if (task.isSuccessful()) {
                        Toast.makeText(
                                ForgotPasswordActivity.this,
                                "If this email has an account, "
                                        + "check your inbox for a reset link.",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                    } else {
                        Toast.makeText(
                                ForgotPasswordActivity.this,
                                "Could not send the reset request. "
                                        + "Please try again.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}

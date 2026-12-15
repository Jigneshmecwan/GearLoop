
package com.example.gearloop;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        getWindow().setStatusBarColor(0xFF061A3C);
        getWindow().setNavigationBarColor(0xFF1976D2);

        // Connect splash animation views
        View content = findViewById(R.id.splashContent);
        View logo = findViewById(R.id.logoContainer);

        content.setAlpha(0f);

        logo.setScaleX(0.75f);
        logo.setScaleY(0.75f);

        // Fade-in animation
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(
                content,
                "alpha",
                0f,
                1f
        );

        // Scale animations
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(
                logo,
                "scaleX",
                0.75f,
                1f
        );

        ObjectAnimator scaleY = ObjectAnimator.ofFloat(
                logo,
                "scaleY",
                0.75f,
                1f
        );

        AnimatorSet animation = new AnimatorSet();

        animation.playTogether(
                fadeIn,
                scaleX,
                scaleY
        );

        animation.setDuration(950);

        animation.setInterpolator(
                new DecelerateInterpolator()
        );

        animation.start();

        // Keep splash screen visible for 3 seconds
        handler.postDelayed(
                this::checkLoginStatus,
                3000
        );
    }

    private void checkLoginStatus() {

        // Check Firebase Authentication session
        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {

            // User is not signed in
            // Open Welcome screen
            openScreen(MainActivity.class);
            return;
        }

        // User is already signed in
        // Read account role from Realtime Database
        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                String role = snapshot.child("role")
                                        .getValue(String.class);

                                String name = snapshot.child("name")
                                        .getValue(String.class);

                                Intent intent;

                                if ("Customer".equals(role)) {

                                    intent = new Intent(
                                            SplashActivity.this,
                                            CustomerDashboardActivity.class
                                    );

                                } else if ("Owner".equals(role)) {

                                    // New Owner Dashboard
                                    intent = new Intent(
                                            SplashActivity.this,
                                            OwnerDashboardActivity.class
                                    );

                                } else {

                                    FirebaseAuth.getInstance().signOut();

                                    Toast.makeText(
                                            SplashActivity.this,
                                            "Account profile unavailable. Please sign in.",
                                            Toast.LENGTH_LONG
                                    ).show();

                                    openScreen(LoginActivity.class);
                                    return;
                                }

                                // Pass user information
                                intent.putExtra("userRole", role);
                                intent.putExtra("userName", name);

                                // Clear Splash from back stack
                                intent.setFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK |
                                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                                );

                                startActivity(intent);
                                finish();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                Toast.makeText(
                                        SplashActivity.this,
                                        "Could not load profile. Please try again.",
                                        Toast.LENGTH_LONG
                                ).show();

                                // Keep Firebase session intact
                                // User can try again through Login
                                openScreen(LoginActivity.class);
                            }
                        }
                );
    }

    private void openScreen(Class<?> destination) {

        Intent intent = new Intent(
                SplashActivity.this,
                destination
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

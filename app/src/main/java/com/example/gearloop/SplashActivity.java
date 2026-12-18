
package com.example.gearloop;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersReference;

    private boolean navigationStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        getWindow().setStatusBarColor(0xFF061A3C);
        getWindow().setNavigationBarColor(0xFF1976D2);

        firebaseAuth = FirebaseAuth.getInstance();

        usersReference = FirebaseDatabase
                .getInstance()
                .getReference("users");

        // Connect existing splash XML views
        View content = findViewById(R.id.splashContent);
        View logo = findViewById(R.id.logoContainer);

        content.setAlpha(0f);
        logo.setScaleX(0.75f);
        logo.setScaleY(0.75f);

        // Fade animation
        ObjectAnimator fadeIn =
                ObjectAnimator.ofFloat(
                        content, "alpha", 0f, 1f);

        // Logo scale animation
        ObjectAnimator scaleX =
                ObjectAnimator.ofFloat(
                        logo, "scaleX", 0.75f, 1f);

        ObjectAnimator scaleY =
                ObjectAnimator.ofFloat(
                        logo, "scaleY", 0.75f, 1f);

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

        // Display splash for 3 seconds
        handler.postDelayed(
                this::checkUserSession,
                3000
        );
    }

    private void checkUserSession() {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        // No saved login session
        if (currentUser == null) {
            openScreen(MainActivity.class);
            return;
        }

        // User is signed in: retrieve saved role
        String uid = currentUser.getUid();

        usersReference.child(uid)
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                // Make sure session did not change
                                FirebaseUser latestUser =
                                        firebaseAuth.getCurrentUser();

                                if (latestUser == null
                                        || !uid.equals(
                                        latestUser.getUid())) {
                                    openScreen(LoginActivity.class);
                                    return;
                                }

                                if (!snapshot.exists()) {
                                    firebaseAuth.signOut();
                                    openScreen(LoginActivity.class);
                                    return;
                                }

                                String role = snapshot
                                        .child("role")
                                        .getValue(String.class);

                                String name = snapshot
                                        .child("name")
                                        .getValue(String.class);

                                if (!"Owner".equals(role)
                                        && !"Customer".equals(role)) {

                                    firebaseAuth.signOut();
                                    openScreen(LoginActivity.class);
                                    return;
                                }

                                // Open the correct dashboard
                                Class<?> destination;

                                if ("Owner".equals(role)) {
                                    destination =
                                            OwnerDashboardActivity.class;
                                } else {
                                    destination =
                                            CustomerDashboardActivity.class;
                                }

                                Intent intent = new Intent(
                                        SplashActivity.this,
                                        destination
                                );

                                intent.putExtra("userRole", role);
                                intent.putExtra(
                                        "userName",
                                        name == null ? "" : name
                                );

                                navigate(intent);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                // Database unavailable or permission denied
                                // Leave the existing Auth session intact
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

        navigate(intent);
    }

    private void navigate(Intent intent) {

        if (navigationStarted
                || isFinishing()
                || isDestroyed()) {
            return;
        }

        navigationStarted = true;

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

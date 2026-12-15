
package com.example.gearloop;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CustomerProfileFragment extends Fragment {

    public CustomerProfileFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_customer_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView txtProfileName =
                view.findViewById(R.id.txtProfileName);

        TextView txtProfileEmail =
                view.findViewById(R.id.txtProfileEmail);

        Button btnSignOut =
                view.findViewById(R.id.btnSignOut);

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (getArguments() != null) {
            String name = getArguments().getString("userName", "");
            if (!name.trim().isEmpty()) {
                txtProfileName.setText(name);
            }
        }

        if (user != null) {
            txtProfileEmail.setText(user.getEmail());
        }

        btnSignOut.setOnClickListener(v -> {

            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(
                    requireActivity(),
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            requireActivity().finish();
        });
    }
}

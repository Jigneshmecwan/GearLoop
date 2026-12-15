
package com.example.gearloop;

import android.content.Intent;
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

public class OwnerProfileFragment extends Fragment {

    public OwnerProfileFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_owner_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        TextView txtName =
                view.findViewById(R.id.txtOwnerName);

        TextView txtEmail =
                view.findViewById(R.id.txtOwnerEmail);

        String name = "";

        if (getArguments() != null) {
            name = getArguments()
                    .getString("userName", "");
        }

        if (!name.trim().isEmpty()) {
            txtName.setText(name);
        }

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            txtEmail.setText(user.getEmail());
        }

        view.findViewById(R.id.btnOwnerSignOut)
                .setOnClickListener(v -> {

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

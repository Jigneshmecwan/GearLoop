
package com.example.gearloop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class OwnerHomeFragment extends Fragment {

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

        String name = "";

        if (getArguments() != null) {
            name = getArguments()
                    .getString("userName", "");
        }

        if (!name.trim().isEmpty()) {
            txtWelcome.setText("Welcome, " + name + "!");
        }

        view.findViewById(R.id.btnViewEquipment)
                .setOnClickListener(v -> {

                    if (getActivity()
                            instanceof OwnerDashboardActivity) {

                        ((OwnerDashboardActivity) getActivity())
                                .showTab("equipment");
                    }
                });
    }
}

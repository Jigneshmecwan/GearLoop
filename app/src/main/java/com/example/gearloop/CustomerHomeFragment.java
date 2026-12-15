
package com.example.gearloop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class CustomerHomeFragment extends Fragment {

    public CustomerHomeFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_customer_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView txtGreeting = view.findViewById(R.id.txtGreeting);
        Button btnExplore = view.findViewById(R.id.btnExplore);

        String name = "";

        if (getArguments() != null) {
            name = getArguments().getString("userName", "");
        }

        if (!name.trim().isEmpty()) {
            txtGreeting.setText("Hello, " + name + "!");
        }

        btnExplore.setOnClickListener(v -> openSearch());

        view.findViewById(R.id.categoryCameras)
                .setOnClickListener(v -> openSearch());

        view.findViewById(R.id.categoryTools)
                .setOnClickListener(v -> openSearch());

        view.findViewById(R.id.categoryGaming)
                .setOnClickListener(v -> openSearch());

        view.findViewById(R.id.categoryCamping)
                .setOnClickListener(v -> openSearch());
    }

    private void openSearch() {
        if (getActivity() instanceof CustomerDashboardActivity) {
            ((CustomerDashboardActivity) getActivity()).showTab("search");
        }
    }
}

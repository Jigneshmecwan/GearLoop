
package com.example.gearloop;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class CustomerHomeFragment extends Fragment {

    private TextView txtFeaturedCount;
    private ProgressBar progressFeatured;
    private LinearLayout featuredContainer;

    private Button btnCheckWeather;
    private ProgressBar progressWeather;
    private LinearLayout layoutWeatherResult;
    private TextView txtWeatherCity;
    private TextView txtWeatherTemperature;
    private TextView txtWeatherCondition;
    private TextView txtWeatherWind;
    private TextView txtWeatherError;

    private DatabaseReference equipmentRef;
    private ValueEventListener equipmentListener;

    private String customerCity = "";
    private boolean weatherLoading = false;

    private static class WeatherResult {
        String location;
        String condition;
        double temperature;
        double windSpeed;
    }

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

        TextView txtGreeting =
                view.findViewById(R.id.txtGreeting);

        txtFeaturedCount =
                view.findViewById(R.id.txtFeaturedCount);

        progressFeatured =
                view.findViewById(
                        R.id.progressFeaturedEquipment);

        featuredContainer =
                view.findViewById(
                        R.id.featuredEquipmentContainer);

        btnCheckWeather =
                view.findViewById(R.id.btnCheckWeather);

        progressWeather =
                view.findViewById(R.id.progressWeather);

        layoutWeatherResult =
                view.findViewById(R.id.layoutWeatherResult);

        txtWeatherCity =
                view.findViewById(R.id.txtWeatherCity);

        txtWeatherTemperature =
                view.findViewById(R.id.txtWeatherTemperature);

        txtWeatherCondition =
                view.findViewById(R.id.txtWeatherCondition);

        txtWeatherWind =
                view.findViewById(R.id.txtWeatherWind);

        txtWeatherError =
                view.findViewById(R.id.txtWeatherError);

        String name = "";

        if (getArguments() != null) {
            name = getArguments().getString("userName", "");
        }

        if (!name.trim().isEmpty()) {
            txtGreeting.setText("Hello, " + name + "!");
        }

        // Navigate to all equipment.
        view.findViewById(R.id.btnExplore)
                .setOnClickListener(v -> openSearch());

        view.findViewById(R.id.btnViewAllEquipment)
                .setOnClickListener(v -> openSearch());

        // Category-specific search.
        view.findViewById(R.id.categoryCameras)
                .setOnClickListener(v -> openCategory("Cameras"));

        view.findViewById(R.id.categoryTools)
                .setOnClickListener(v -> openCategory("Tools"));

        view.findViewById(R.id.categoryGaming)
                .setOnClickListener(v -> openCategory("Gaming"));

        view.findViewById(R.id.categoryCamping)
                .setOnClickListener(v -> openCategory("Camping"));

        btnCheckWeather.setOnClickListener(
                v -> checkLocalWeather());

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            txtFeaturedCount.setText(
                    "Please sign in to explore equipment.");
            btnCheckWeather.setEnabled(false);
            return;
        }

        // Load registered city from Firebase.
        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("city")
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (!viewReady()) return;

                                String city =
                                        snapshot.getValue(String.class);

                                customerCity = city == null
                                        ? ""
                                        : city.trim();
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (!viewReady()) return;

                                customerCity = "";
                            }
                        });

        equipmentRef = FirebaseDatabase
                .getInstance()
                .getReference("equipment");

        loadFeaturedEquipment();
    }

    // ==========================================
    // REAL EXTERNAL API
    // ==========================================

    private void checkLocalWeather() {

        if (weatherLoading || !viewReady()) {
            return;
        }

        if (customerCity.isEmpty()) {

            showWeatherError(
                    "Your city could not be loaded. "
                            + "Check the city in your Firebase profile.");

            return;
        }

        setWeatherLoading(true);

        layoutWeatherResult.setVisibility(View.GONE);
        txtWeatherError.setVisibility(View.GONE);

        final String city = customerCity;

        new Thread(() -> {

            WeatherResult result = null;
            String error = null;

            try {

                // External API call #1:
                // Convert the city name to coordinates.
                String encodedCity = URLEncoder.encode(
                        city,
                        StandardCharsets.UTF_8.name()
                );

                String geocodingUrl =
                        "https://geocoding-api.open-meteo.com/"
                                + "v1/search?name="
                                + encodedCity
                                + "&count=1&language=en&format=json";

                JSONObject geoResponse =
                        fetchJson(geocodingUrl);

                JSONArray locations =
                        geoResponse.optJSONArray("results");

                if (locations == null
                        || locations.length() == 0) {

                    throw new Exception(
                            "No location was found for " + city);
                }

                JSONObject location =
                        locations.getJSONObject(0);

                double latitude =
                        location.getDouble("latitude");

                double longitude =
                        location.getDouble("longitude");

                String locationName =
                        location.optString("name", city);

                String country =
                        location.optString("country", "");

                String admin1 =
                        location.optString("admin1", "");

                String locationLabel = locationName;

                if (!admin1.isEmpty()) {
                    locationLabel += ", " + admin1;
                }

                if (!country.isEmpty()) {
                    locationLabel += ", " + country;
                }

                // External API call #2:
                // Get the current local weather.
                String weatherUrl =
                        "https://api.open-meteo.com/v1/forecast"
                                + "?latitude=" + latitude
                                + "&longitude=" + longitude
                                + "&current=temperature_2m,"
                                + "weather_code,wind_speed_10m"
                                + "&temperature_unit=celsius"
                                + "&wind_speed_unit=kmh"
                                + "&timezone=auto";

                JSONObject weatherResponse =
                        fetchJson(weatherUrl);

                JSONObject current =
                        weatherResponse.getJSONObject("current");

                double temperature =
                        current.getDouble("temperature_2m");

                double windSpeed =
                        current.getDouble("wind_speed_10m");

                int weatherCode =
                        current.getInt("weather_code");

                WeatherResult weather =
                        new WeatherResult();

                weather.location = locationLabel;
                weather.temperature = temperature;
                weather.windSpeed = windSpeed;
                weather.condition =
                        describeWeather(weatherCode);

                result = weather;

            } catch (Exception exception) {

                error = exception.getMessage();

                if (error == null || error.isEmpty()) {
                    error = "Unable to load live weather.";
                }
            }

            final WeatherResult finalResult = result;
            final String finalError = error;

            if (getActivity() != null) {

                getActivity().runOnUiThread(() -> {

                    if (!viewReady()) return;

                    setWeatherLoading(false);

                    if (finalError != null) {

                        showWeatherError(finalError);
                        return;
                    }

                    if (finalResult != null) {
                        displayWeather(finalResult);
                    }
                });
            }

        }).start();
    }

    private JSONObject fetchJson(String urlText)
            throws Exception {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(urlText);

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            connection.setRequestProperty(
                    "Accept",
                    "application/json");

            int responseCode =
                    connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {

                throw new Exception(
                        "API returned HTTP " + responseCode);
            }

            StringBuilder response =
                    new StringBuilder();

            try (InputStream stream =
                         connection.getInputStream();

                 BufferedReader reader =
                         new BufferedReader(
                                 new InputStreamReader(
                                         stream,
                                         StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            return new JSONObject(response.toString());

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void displayWeather(WeatherResult weather) {

        txtWeatherCity.setText(weather.location);

        txtWeatherTemperature.setText(
                String.format(
                        Locale.CANADA,
                        "%.1f°C",
                        weather.temperature));

        txtWeatherCondition.setText(
                "Conditions: " + weather.condition);

        txtWeatherWind.setText(
                String.format(
                        Locale.CANADA,
                        "Wind: %.1f km/h",
                        weather.windSpeed));

        txtWeatherError.setVisibility(View.GONE);
        layoutWeatherResult.setVisibility(View.VISIBLE);
    }

    private void showWeatherError(String error) {

        if (!viewReady()) return;

        txtWeatherError.setText(error);
        txtWeatherError.setVisibility(View.VISIBLE);
        layoutWeatherResult.setVisibility(View.GONE);
    }

    private void setWeatherLoading(boolean value) {

        weatherLoading = value;

        btnCheckWeather.setEnabled(!value);

        progressWeather.setVisibility(
                value ? View.VISIBLE : View.GONE);
    }

    private String describeWeather(int code) {

        if (code == 0) return "Clear sky";

        if (code == 1) return "Mainly clear";

        if (code == 2) return "Partly cloudy";

        if (code == 3) return "Cloudy";

        if (code == 45 || code == 48) {
            return "Fog";
        }

        if (code >= 51 && code <= 57) {
            return "Drizzle";
        }

        if (code >= 61 && code <= 67) {
            return "Rain";
        }

        if (code >= 71 && code <= 77) {
            return "Snow";
        }

        if (code >= 80 && code <= 82) {
            return "Rain showers";
        }

        if (code >= 85 && code <= 86) {
            return "Snow showers";
        }

        if (code >= 95 && code <= 99) {
            return "Thunderstorm";
        }

        return "Weather code " + code;
    }

    // ==========================================
    // FEATURED EQUIPMENT FROM FIREBASE
    // ==========================================

    private void loadFeaturedEquipment() {

        progressFeatured.setVisibility(View.VISIBLE);

        equipmentListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!viewReady()) return;

                progressFeatured.setVisibility(View.GONE);

                featuredContainer.removeAllViews();

                int availableCount = 0;
                int displayedCount = 0;

                for (DataSnapshot item : snapshot.getChildren()) {

                    if (!Boolean.TRUE.equals(
                            item.child("available")
                                    .getValue(Boolean.class))) {
                        continue;
                    }

                    String name = readText(item, "name");
                    String category = readText(item, "category");
                    String city = readText(item, "city");

                    double price = readNumber(
                            item, "pricePerDay");

                    if (name.isEmpty()
                            || !Double.isFinite(price)
                            || price <= 0) {
                        continue;
                    }

                    availableCount++;

                    if (displayedCount < 3) {

                        addEquipmentCard(
                                name, category, city, price);

                        displayedCount++;
                    }
                }

                if (availableCount == 0) {

                    txtFeaturedCount.setText(
                            "No available equipment yet.");

                } else {

                    txtFeaturedCount.setText(
                            availableCount + " available listings");
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!viewReady()) return;

                progressFeatured.setVisibility(View.GONE);

                featuredContainer.removeAllViews();

                txtFeaturedCount.setText(
                        "Cannot load equipment: "
                                + error.getMessage());
            }
        };

        equipmentRef.addValueEventListener(
                equipmentListener);
    }

    private void addEquipmentCard(
            String name,
            String category,
            String city,
            double price) {

        LinearLayout card =
                new LinearLayout(requireContext());

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(18), dp(18), dp(18), dp(18));

        card.setBackgroundResource(
                R.drawable.bg_role_unselected);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        params.bottomMargin = dp(12);

        featuredContainer.addView(card, params);

        TextView categoryView = createText(
                category.toUpperCase(Locale.ROOT),
                11,
                "#2563EB");

        categoryView.setTypeface(
                null, Typeface.BOLD);

        card.addView(categoryView);

        TextView title =
                createText(name, 19, "#102342");

        title.setTypeface(
                null, Typeface.BOLD);

        card.addView(title);

        card.addView(createText(
                "Location · " + city,
                13,
                "#64748B"));

        TextView priceView =
                createText(
                        String.format(
                                Locale.CANADA,
                                "CAD $%.2f / day",
                                price),
                        17,
                        "#1D4ED8");

        priceView.setTypeface(
                null, Typeface.BOLD);

        card.addView(priceView);

        TextView action = createText(
                "Explore equipment  ›",
                13,
                "#2563EB");

        card.addView(action);

        card.setClickable(true);
        card.setFocusable(true);

        card.setOnClickListener(
                v -> openCategory(category));
    }

    private TextView createText(
            String value,
            int size,
            String color) {

        TextView view =
                new TextView(requireContext());

        view.setText(value);
        view.setTextSize(size);

        view.setTextColor(
                Color.parseColor(color));

        view.setPadding(
                0, dp(4), 0, dp(4));

        return view;
    }

    private String readText(
            DataSnapshot snapshot,
            String key) {

        Object value =
                snapshot.child(key).getValue();

        return value instanceof String
                ? (String) value
                : "";
    }

    private double readNumber(
            DataSnapshot snapshot,
            String key) {

        Object value =
                snapshot.child(key).getValue();

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        if (value instanceof String) {

            try {
                return Double.parseDouble(
                        (String) value);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }

        return 0;
    }

    private int dp(int value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics()
                        .density
                        + 0.5f);
    }

    private boolean viewReady() {

        return isAdded()
                && getView() != null
                && txtWeatherCity != null;
    }

    private void openSearch() {

        if (getActivity()
                instanceof CustomerDashboardActivity) {

            ((CustomerDashboardActivity) getActivity())
                    .showTab("search");
        }
    }

    private void openCategory(String category) {

        if (getActivity()
                instanceof CustomerDashboardActivity) {

            ((CustomerDashboardActivity) getActivity())
                    .showCategory(category);
        }
    }

    @Override
    public void onDestroyView() {

        if (equipmentRef != null
                && equipmentListener != null) {

            equipmentRef.removeEventListener(
                    equipmentListener);
        }

        equipmentRef = null;
        equipmentListener = null;

        txtFeaturedCount = null;
        progressFeatured = null;
        featuredContainer = null;

        btnCheckWeather = null;
        progressWeather = null;
        layoutWeatherResult = null;
        txtWeatherCity = null;
        txtWeatherTemperature = null;
        txtWeatherCondition = null;
        txtWeatherWind = null;
        txtWeatherError = null;

        weatherLoading = false;

        super.onDestroyView();
    }
}

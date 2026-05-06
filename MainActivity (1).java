package com.example.locationfetch;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // ─── Constants ────────────────────────────────────────────────────────────
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    // ─── UI Components ────────────────────────────────────────────────────────
    private Button  btnGetLocation;
    private TextView tvStatus;

    // ─── Location Client ──────────────────────────────────────────────────────
    private FusedLocationProviderClient fusedLocationClient;

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Views
        btnGetLocation = findViewById(R.id.btnGetLocation);
        tvStatus       = findViewById(R.id.tvStatus);

        // Initialize FusedLocationProviderClient
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Button Click Listener
        btnGetLocation.setOnClickListener(v -> {
            tvStatus.setText("Fetching location...");
            checkPermissionAndFetchLocation();
        });
    }

    // ─── Step 1: Check Permission ──────────────────────────────────────────────
    private void checkPermissionAndFetchLocation() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            // Permission already granted → fetch location
            fetchCurrentLocation();

        } else {
            // Request permission from the user
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST_CODE
            );
        }
    }

    // ─── Step 2: Handle Permission Result ─────────────────────────────────────
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                // User granted permission → fetch location
                fetchCurrentLocation();

            } else {
                // User denied permission
                tvStatus.setText("Permission denied.");
                showAlertDialog(
                    "Permission Denied",
                    "Location permission is required to fetch your current location.\n" +
                    "Please grant it from Settings.",
                    false
                );
            }
        }
    }

    // ─── Step 3: Fetch Last Known Location ────────────────────────────────────
    @SuppressLint("MissingPermission")
    private void fetchCurrentLocation() {
        fusedLocationClient.getLastLocation()
            .addOnSuccessListener(this, location -> {
                if (location != null) {
                    // Location obtained successfully
                    displayLocationAlert(location);
                } else {
                    // Location is null (GPS off or no cached location)
                    tvStatus.setText("Unable to get location. Enable GPS.");
                    showAlertDialog(
                        "Location Unavailable",
                        "Could not retrieve location.\n\n" +
                        "✔ Make sure GPS / Location is enabled on your device.\n" +
                        "✔ Try moving to an open area.",
                        false
                    );
                }
            })
            .addOnFailureListener(e -> {
                tvStatus.setText("Error fetching location.");
                showAlertDialog(
                    "Error",
                    "Failed to fetch location:\n" + e.getMessage(),
                    false
                );
            });
    }

    // ─── Step 4: Build & Show Alert with Location Info ────────────────────────
    private void displayLocationAlert(Location location) {
        double latitude  = location.getLatitude();
        double longitude = location.getLongitude();
        float  accuracy  = location.getAccuracy();   // metres
        long   timestamp = location.getTime();

        // Try reverse geocoding for a human-readable address
        String addressText = getAddressFromLatLng(latitude, longitude);

        String message =
            "📍 Current Location Details\n\n" +
            "Latitude   : " + latitude  + "°\n" +
            "Longitude  : " + longitude + "°\n" +
            "Accuracy   : " + String.format(Locale.getDefault(), "%.1f", accuracy) + " m\n\n" +
            "Address    :\n" + addressText;

        tvStatus.setText("Location fetched successfully ✔");
        showAlertDialog("Location Info", message, true);
    }

    // ─── Helper: Reverse Geocoding ────────────────────────────────────────────
    private String getAddressFromLatLng(double lat, double lng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i <= addr.getMaxAddressLineIndex(); i++) {
                    sb.append(addr.getAddressLine(i));
                    if (i < addr.getMaxAddressLineIndex()) sb.append("\n");
                }
                return sb.toString();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "Address not available";
    }

    // ─── Helper: Generic AlertDialog ─────────────────────────────────────────
    private void showAlertDialog(String title, String message, boolean showCopy) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("OK", (dialog, which) -> dialog.dismiss());

        if (showCopy) {
            builder.setNeutralButton("Copy Coords", (dialog, which) -> {
                // Copy lat/lng to clipboard
                android.content.ClipboardManager clipboard =
                    (android.content.ClipboardManager)
                    getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip =
                    android.content.ClipData.newPlainText("Location", message);
                if (clipboard != null) clipboard.setPrimaryClip(clip);
                tvStatus.setText("Coordinates copied to clipboard ✔");
            });
        }

        builder.create().show();
    }
}

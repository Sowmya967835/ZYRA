package com.example.zyra;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

public class SafetyMapsActivity extends AppCompatActivity {

    private static final int REQUEST_LOCATION = 1001;
    private static final double DEFAULT_LAT = 12.9716;
    private static final double DEFAULT_LNG = 77.5946;

    private MapView mapView;
    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_safety_map);

        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        mapView = findViewById(R.id.map);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(true);
        mapView.getController().setZoom(15.0);

        startLiveLocation();
    }

    private void startLiveLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_LOCATION);
            centerMap(DEFAULT_LAT, DEFAULT_LNG, "Default Location (GPS permission needed)");
            return;
        }

        fusedClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                centerMap(location.getLatitude(), location.getLongitude(), "You are currently here");
            } else {
                centerMap(DEFAULT_LAT, DEFAULT_LNG, "Default Location (GPS unavailable)");
                Toast.makeText(this, "Unable to get current location. Ensure GPS is ON.", Toast.LENGTH_LONG).show();
            }
        });

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMinUpdateDistanceMeters(5f)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                if (result.getLastLocation() != null) {
                    centerMap(result.getLastLocation().getLatitude(),
                            result.getLastLocation().getLongitude(),
                            "Live Location");
                }
            }
        };

        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
    }

    private void centerMap(double lat, double lng, String title) {
        if (mapView == null) return;

        GeoPoint userPoint = new GeoPoint(lat, lng);
        mapView.getOverlays().clear();

        Marker marker = new Marker(mapView);
        marker.setPosition(userPoint);
        marker.setTitle(title);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlays().add(marker);

        addDangerZone(DEFAULT_LAT, DEFAULT_LNG);

        mapView.getController().animateTo(userPoint);
        mapView.invalidate();
    }

    private void addDangerZone(double lat, double lng) {
        Polygon dangerZone = new Polygon(mapView);
        dangerZone.setPoints(Polygon.pointsAsCircle(new GeoPoint(lat, lng), 500.0));
        dangerZone.getOutlinePaint().setColor(Color.RED);
        dangerZone.getOutlinePaint().setStrokeWidth(5f);
        dangerZone.getFillPaint().setColor(0x22FF0000);
        dangerZone.setTitle("Danger Zone");
        mapView.getOverlays().add(dangerZone);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLiveLocation();
            } else {
                Toast.makeText(this, "Location permission denied. Showing default map area.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        if (fusedClient != null && locationCallback == null
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            startLiveLocation();
        }
    }

    @Override
    protected void onPause() {
        if (fusedClient != null && locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
            locationCallback = null;
        }
        if (mapView != null) mapView.onPause();
        super.onPause();
    }
}

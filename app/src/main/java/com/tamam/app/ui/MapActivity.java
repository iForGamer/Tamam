package com.tamam.app.ui;

import android.Manifest;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import com.google.android.gms.location.LocationCallback;
import com.tamam.app.R;
import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.LocationHelper;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.IntentHelper;
import com.tamam.app.util.Permissions;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.Locale;

public class MapActivity extends BaseActivity {

    private static final String KEY_LATITUDE = "latitude";
    private static final String KEY_LONGITUDE = "longitude";
    private static final String KEY_CENTER_LATITUDE = "center_latitude";
    private static final String KEY_CENTER_LONGITUDE = "center_longitude";
    private static final String KEY_ZOOM = "zoom";
    private static final double CLOSE_ZOOM = 16;
    private static final double WORLD_ZOOM = 3;

    private MapView map;
    private Marker marker;
    private GeoPoint position;
    private boolean centered;
    private LocationCallback updates;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                        if (!results.containsValue(true) && !shouldShowRequestPermissionRationale(
                                Manifest.permission.ACCESS_FINE_LOCATION)) {
                            IntentHelper.openAppSettings(this);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureMapLibrary();
        setContentView(R.layout.activity_map);
        setUpToolbar(R.string.map_title);
        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(WORLD_ZOOM);
        if (savedInstanceState != null) {
            restore(savedInstanceState);
        }
        findViewById(R.id.hospital_button).setOnClickListener(view -> searchNearby("hospital"));
        findViewById(R.id.pharmacy_button).setOnClickListener(view -> searchNearby("pharmacy"));
        findViewById(R.id.share_button).setOnClickListener(view -> shareLocation());
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
        findViewById(R.id.offline_text)
                .setVisibility(isOnline() ? View.GONE : View.VISIBLE);
        startTracking();
    }

    @Override
    protected void onPause() {
        LocationHelper.stopUpdates(this, updates);
        updates = null;
        map.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        map.onDetach();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (position != null) {
            outState.putDouble(KEY_LATITUDE, position.getLatitude());
            outState.putDouble(KEY_LONGITUDE, position.getLongitude());
        }
        if (centered) {
            outState.putDouble(KEY_CENTER_LATITUDE, map.getMapCenter().getLatitude());
            outState.putDouble(KEY_CENTER_LONGITUDE, map.getMapCenter().getLongitude());
            outState.putDouble(KEY_ZOOM, map.getZoomLevelDouble());
        }
    }

    private void configureMapLibrary() {
        File folder = new File(getCacheDir(), "osmdroid");
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(folder);
        Configuration.getInstance().setOsmdroidTileCache(new File(folder, "tiles"));
    }

    private void restore(Bundle state) {
        if (state.containsKey(KEY_CENTER_LATITUDE)) {
            centered = true;
            map.getController().setZoom(state.getDouble(KEY_ZOOM));
            map.getController().setCenter(new GeoPoint(state.getDouble(KEY_CENTER_LATITUDE),
                    state.getDouble(KEY_CENTER_LONGITUDE)));
        }
        if (state.containsKey(KEY_LATITUDE)) {
            showPosition(new GeoPoint(state.getDouble(KEY_LATITUDE),
                    state.getDouble(KEY_LONGITUDE)));
        }
    }

    private void startTracking() {
        TextView text = findViewById(R.id.coordinates_text);
        Button fix = findViewById(R.id.fix_button);
        LocationManager manager = getSystemService(LocationManager.class);
        if (!Permissions.hasLocation(this)) {
            text.setText(R.string.map_need_permission);
            fix.setText(R.string.permission_allow);
            fix.setOnClickListener(view -> permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}));
            fix.setVisibility(View.VISIBLE);
        } else if (!LocationManagerCompat.isLocationEnabled(manager)) {
            text.setText(R.string.map_location_off);
            fix.setText(R.string.map_turn_on);
            fix.setOnClickListener(view -> IntentHelper.openSettings(this,
                    new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
            fix.setVisibility(View.VISIBLE);
        } else {
            fix.setVisibility(View.GONE);
            if (position == null) {
                text.setText(R.string.map_searching);
            }
            LocationHelper.getLocation(this, 5_000L, this::onLocation);
            updates = LocationHelper.startUpdates(this, this::onLocation);
        }
    }

    private void onLocation(Location location) {
        if (location != null && !isDestroyed()) {
            showPosition(new GeoPoint(location.getLatitude(), location.getLongitude()));
        }
    }

    private void showPosition(GeoPoint point) {
        position = point;
        if (marker == null) {
            marker = new Marker(map);
            marker.setTitle(getString(R.string.map_you_are_here));
            marker.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_map_marker));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            map.getOverlays().add(marker);
        }
        marker.setPosition(point);
        if (!centered) {
            centered = true;
            map.getController().setZoom(CLOSE_ZOOM);
            map.getController().setCenter(point);
            marker.showInfoWindow();
        }
        map.invalidate();
        String coordinates = String.format(Locale.US, "%.6f, %.6f", point.getLatitude(),
                point.getLongitude());
        ((TextView) findViewById(R.id.coordinates_text))
                .setText(getString(R.string.map_position, coordinates));
    }

    private void searchNearby(String place) {
        String origin = position == null ? "0,0" : String.format(Locale.US, "%.6f,%.6f",
                position.getLatitude(), position.getLongitude());
        IntentHelper.safeStart(this, new Intent(Intent.ACTION_VIEW,
                Uri.parse("geo:" + origin + "?q=" + place)));
    }

    private void shareLocation() {
        if (position == null) {
            Messages.show(map, R.string.map_not_ready);
            return;
        }
        String link = AlertMessages.mapLink(position.getLatitude(), position.getLongitude());
        IntentHelper.safeStart(this, new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.map_share_text, link)));
    }

    private boolean isOnline() {
        ConnectivityManager manager = getSystemService(ConnectivityManager.class);
        Network network = manager.getActiveNetwork();
        NetworkCapabilities capabilities = network == null ? null
                : manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}

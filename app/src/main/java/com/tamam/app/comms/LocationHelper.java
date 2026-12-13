package com.tamam.app.comms;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.tamam.app.util.Permissions;

import java.util.concurrent.atomic.AtomicBoolean;

public final class LocationHelper {

    public interface Listener {
        void onLocation(@Nullable Location location);
    }

    private static final String TAG = "LocationHelper";
    private static final long LAST_LOCATION_LIMIT = 1_000L;
    private static final long UPDATE_INTERVAL = 5_000L;

    private LocationHelper() {
    }

    @SuppressLint("MissingPermission")
    public static void getLocation(Context context, long timeoutMillis, Listener listener) {
        Handler handler = new Handler(Looper.getMainLooper());
        if (!Permissions.hasLocation(context)) {
            handler.post(() -> listener.onLocation(null));
            return;
        }
        FusedLocationProviderClient client =
                LocationServices.getFusedLocationProviderClient(context);
        AtomicBoolean delivered = new AtomicBoolean(false);
        AtomicBoolean fallbackStarted = new AtomicBoolean(false);
        CancellationTokenSource cancellation = new CancellationTokenSource();
        Runnable fallback = () -> {
            if (!fallbackStarted.compareAndSet(false, true)) {
                return;
            }
            cancellation.cancel();
            handler.postDelayed(() -> deliverOnce(delivered, listener, null),
                    LAST_LOCATION_LIMIT);
            try {
                client.getLastLocation().addOnCompleteListener(task ->
                        deliverOnce(delivered, listener,
                                task.isSuccessful() ? task.getResult() : null));
            } catch (SecurityException e) {
                Log.w(TAG, "Location permission was withdrawn", e);
                deliverOnce(delivered, listener, null);
            }
        };
        handler.postDelayed(fallback, timeoutMillis);
        try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                            cancellation.getToken())
                    .addOnSuccessListener(location -> {
                        if (location == null) {
                            fallback.run();
                        } else {
                            handler.removeCallbacks(fallback);
                            deliverOnce(delivered, listener, location);
                        }
                    })
                    .addOnFailureListener(error -> fallback.run());
        } catch (SecurityException e) {
            Log.w(TAG, "Location permission was withdrawn", e);
            fallback.run();
        }
    }

    @SuppressLint("MissingPermission")
    public static LocationCallback startUpdates(Context context, Listener listener) {
        if (!Permissions.hasLocation(context)) {
            return null;
        }
        LocationCallback callback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                listener.onLocation(result.getLastLocation());
            }
        };
        try {
            LocationServices.getFusedLocationProviderClient(context).requestLocationUpdates(
                    new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                            UPDATE_INTERVAL).build(), callback, Looper.getMainLooper());
        } catch (SecurityException e) {
            Log.w(TAG, "Location updates could not start", e);
            return null;
        }
        return callback;
    }

    public static void stopUpdates(Context context, @Nullable LocationCallback callback) {
        if (callback != null) {
            LocationServices.getFusedLocationProviderClient(context)
                    .removeLocationUpdates(callback);
        }
    }

    private static void deliverOnce(AtomicBoolean delivered, Listener listener,
                                    Location location) {
        if (delivered.compareAndSet(false, true)) {
            listener.onLocation(location);
        }
    }
}

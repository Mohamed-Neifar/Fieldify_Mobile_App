package com.example.fieldify.network;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.net.InetAddress;

public class BackendDiscoveryManager {

    private static final String TAG = "BackendDiscovery";
    private static final String SERVICE_TYPE = "_fieldify-api._tcp.";
    private static final String SERVICE_NAME_PREFIX = "Fieldify";

    public interface OnBackendDiscoveredListener {
        void onBackendDiscovered(String baseUrl);
        void onDiscoveryFailed(String error);
    }

    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.MODEL.contains("google_sdk")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.PRODUCT.contains("sdk")
                || Build.BOARD.contains("nox")
                || Build.DEVICE.contains("generic")
                || Build.FINGERPRINT.contains("generic")
                || Build.PRODUCT.contains("google_sdk");
    }

    public static void discoverBackend(Context context, OnBackendDiscoveredListener listener) {
        if (isEmulator()) {
            Log.d(TAG, "Running on Android Emulator. Using 10.0.2.2:8081");
            if (listener != null) {
                listener.onBackendDiscovered("http://10.0.2.2:8081/");
            }
            return;
        }

        if (context == null) {
            if (listener != null) {
                listener.onDiscoveryFailed("Context is null for NSD discovery");
            }
            return;
        }

        NsdManager nsdManager = (NsdManager) context.getSystemService(Context.NSD_SERVICE);
        if (nsdManager == null) {
            Log.w(TAG, "NsdManager service unavailable. Falling back to default IP.");
            if (listener != null) {
                // Remplacé par l'adresse IP de l'utilisateur (Wi-Fi)
                listener.onBackendDiscovered("http://192.168.1.97:8081/");
                //listener.onBackendDiscovered("http://192.168.1.97:8081/");
            }
            return;
        }

        final NsdManager.DiscoveryListener[] discoveryListenerHolder = new NsdManager.DiscoveryListener[1];
        final Handler timeoutHandler = new Handler(Looper.getMainLooper());
        final boolean[] resolved = {false};

        Runnable timeoutRunnable = () -> {
            if (!resolved[0]) {
                Log.w(TAG, "NSD discovery timed out. Stopping discovery and falling back.");
                try {
                    if (discoveryListenerHolder[0] != null) {
                        nsdManager.stopServiceDiscovery(discoveryListenerHolder[0]);
                    }
                } catch (Exception ignored) {}
                if (listener != null) {
                    // Fallback default network IP if mDNS times out (Remplacé par l'adresse IP de l'utilisateur)
                    listener.onBackendDiscovered("http://192.168.1.97:8081/");
                }
            }
        };

        timeoutHandler.postDelayed(timeoutRunnable, 5000); // 5 seconds timeout

        NsdManager.ResolveListener resolveListener = new NsdManager.ResolveListener() {
            @Override
            public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                Log.e(TAG, "Resolve failed: " + errorCode);
            }

            @Override
            public void onServiceResolved(NsdServiceInfo serviceInfo) {
                if (resolved[0]) return;
                resolved[0] = true;
                timeoutHandler.removeCallbacks(timeoutRunnable);

                InetAddress host = serviceInfo.getHost();
                int port = serviceInfo.getPort();
                if (host != null) {
                    String hostAddress = host.getHostAddress();
                    // Handle IPv6 bracket notation if present
                    if (hostAddress != null && hostAddress.contains("%")) {
                        hostAddress = hostAddress.substring(0, hostAddress.indexOf("%"));
                    }
                    String baseUrl = "http://" + hostAddress + ":" + (port > 0 ? port : 8081) + "/";
                    Log.i(TAG, "Discovered backend via mDNS: " + baseUrl);

                    try {
                        nsdManager.stopServiceDiscovery(discoveryListenerHolder[0]);
                    } catch (Exception ignored) {}

                    if (listener != null) {
                        listener.onBackendDiscovered(baseUrl);
                    }
                }
            }
        };

        NsdManager.DiscoveryListener discoveryListener = new NsdManager.DiscoveryListener() {
            @Override
            public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                Log.e(TAG, "Discovery start failed: " + errorCode);
                timeoutHandler.removeCallbacks(timeoutRunnable);
                try {
                    nsdManager.stopServiceDiscovery(this);
                } catch (Exception ignored) {}
                if (listener != null) {
                    listener.onDiscoveryFailed("Discovery start failed: " + errorCode);
                }
            }

            @Override
            public void onStopDiscoveryFailed(String serviceType, int errorCode) {
                Log.e(TAG, "Discovery stop failed: " + errorCode);
            }

            @Override
            public void onDiscoveryStarted(String serviceType) {
                Log.d(TAG, "Service discovery started for type: " + serviceType);
            }

            @Override
            public void onDiscoveryStopped(String serviceType) {
                Log.d(TAG, "Service discovery stopped: " + serviceType);
            }

            @Override
            public void onServiceFound(NsdServiceInfo serviceInfo) {
                Log.d(TAG, "Service found: " + serviceInfo.getServiceName());
                if (serviceInfo.getServiceType().contains(SERVICE_TYPE) ||
                        (serviceInfo.getServiceName() != null && serviceInfo.getServiceName().contains(SERVICE_NAME_PREFIX))) {
                    try {
                        nsdManager.resolveService(serviceInfo, resolveListener);
                    } catch (Exception e) {
                        Log.e(TAG, "Error resolving service", e);
                    }
                }
            }

            @Override
            public void onServiceLost(NsdServiceInfo serviceInfo) {
                Log.w(TAG, "Service lost: " + serviceInfo);
            }
        };

        discoveryListenerHolder[0] = discoveryListener;

        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener);
        } catch (Exception e) {
            Log.e(TAG, "Exception starting NSD discovery", e);
            timeoutHandler.removeCallbacks(timeoutRunnable);
            if (listener != null) {
                listener.onDiscoveryFailed(e.getMessage());
            }
        }
    }
}

package com.example.fieldify.network;

import android.content.Context;
import android.util.Log;

import com.example.fieldify.utils.SessionManager;

import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    private static final String TAG = "RetrofitClient";
    private static String dynamicBaseUrl = "http://10.0.2.2:8081/"; // default initial
    private static Retrofit retrofit = null;
    private static SessionManager sessionManager = null;
    private static boolean isInitialized = false;

    public static synchronized void init(Context context) {
        if (sessionManager == null && context != null) {
            sessionManager = new SessionManager(context.getApplicationContext());
        }

        if (!isInitialized && context != null) {
            isInitialized = true;
            if (BackendDiscoveryManager.isEmulator()) {
                setBaseUrl("http://10.0.2.2:8081/");
            } else {
                BackendDiscoveryManager.discoverBackend(context, new BackendDiscoveryManager.OnBackendDiscoveredListener() {
                    @Override
                    public void onBackendDiscovered(String baseUrl) {
                        Log.i(TAG, "Dynamic backend discovered: " + baseUrl);
                        setBaseUrl(baseUrl);
                    }

                    @Override
                    public void onDiscoveryFailed(String error) {
                        Log.w(TAG, "Backend discovery failed (" + error + "). Keeping base URL: " + dynamicBaseUrl);
                    }
                });
            }
        }
    }

    public static synchronized void setBaseUrl(String newBaseUrl) {
        if (newBaseUrl != null && !newBaseUrl.equals(dynamicBaseUrl)) {
            Log.i(TAG, "Updating Retrofit Base URL from " + dynamicBaseUrl + " to " + newBaseUrl);
            dynamicBaseUrl = newBaseUrl;
            retrofit = null; // force rebuild on next getRetrofitInstance
        }
    }

    public static Retrofit getRetrofitInstance(Context context) {
        init(context);
        if (retrofit == null) {
            Interceptor authHeaderInterceptor = chain -> {
                Request original = chain.request();
                Request.Builder builder = original.newBuilder();

                if (sessionManager != null && sessionManager.isLoggedIn()) {
                    long userId = sessionManager.getUserId();
                    String email = sessionManager.getUserEmail();
                    if (userId > 0) {
                        builder.header("X-User-Id", String.valueOf(userId));
                    }
                    if (email != null && !email.trim().isEmpty()) {
                        builder.header("X-User-Email", email);
                    }
                }
                return chain.proceed(builder.build());
            };

            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .addInterceptor(authHeaderInterceptor)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(dynamicBaseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static AuthApiService getAuthApiService() {
        return getRetrofitInstance(null).create(AuthApiService.class);
    }

    public static FieldifyApiService getFieldifyApiService() {
        return getRetrofitInstance(null).create(FieldifyApiService.class);
    }

    public static FieldifyApiService getFieldifyApiService(Context context) {
        return getRetrofitInstance(context).create(FieldifyApiService.class);
    }

    public static String getFullImageUrl(String relativeUrl) {
        if (relativeUrl == null || relativeUrl.trim().isEmpty()) {
            return "";
        }
        if (relativeUrl.startsWith("http://") || relativeUrl.startsWith("https://")) {
            return relativeUrl;
        }
        String base = dynamicBaseUrl.endsWith("/") ? dynamicBaseUrl.substring(0, dynamicBaseUrl.length() - 1) : dynamicBaseUrl;
        String path = relativeUrl.startsWith("/") ? relativeUrl : "/" + relativeUrl;
        return base + path;
    }
}

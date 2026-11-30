package com.example.fieldify;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;

import java.io.File;

public class LocationPickerActivity extends AppCompatActivity {

    private MapView map;
    private Button btnResetMap, btnConfirmLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Context ctx = getApplicationContext();
        Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue("FieldifySfaxApp/1.0");

        try {
            File cacheDir = Configuration.getInstance().getOsmdroidTileCache();
            if (cacheDir != null && cacheDir.exists()) {
                new File(cacheDir, "cache.db").delete();
                new File(cacheDir, "cache.db-shm").delete();
                new File(cacheDir, "cache.db-wal").delete();
            }
        } catch (Exception ignored) {
        }

        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_location_picker);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.layout_bottom_actions), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(16, 16, 16, systemBars.bottom + 16);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.toolbar_location_picker);
        toolbar.setNavigationOnClickListener(v -> finish());

        map = findViewById(R.id.map_view_picker);

        OnlineTileSourceBase esriStreetMap = new OnlineTileSourceBase(
                "EsriWorldStreetMap",
                0, 19, 256, ".jpg",
                new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"}
        ) {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                return getBaseUrl()
                        + MapTileIndex.getZoom(pMapTileIndex) + "/"
                        + MapTileIndex.getY(pMapTileIndex) + "/"
                        + MapTileIndex.getX(pMapTileIndex);
            }
        };
        map.setTileSource(esriStreetMap);
        map.setMultiTouchControls(true);
        map.getController().setZoom(14.0);

        GeoPoint sfaxPoint = new GeoPoint(34.7406, 10.7603);
        map.getController().setCenter(sfaxPoint);

        btnResetMap = findViewById(R.id.btn_reset_map);
        btnConfirmLocation = findViewById(R.id.btn_confirm_location);

        btnResetMap.setOnClickListener(v -> {
            map.getController().animateTo(sfaxPoint);
            map.getController().setZoom(14.0);
        });

        btnConfirmLocation.setOnClickListener(v -> {
            IGeoPoint center = map.getMapCenter();
            Intent resultIntent = new Intent();
            resultIntent.putExtra("EXTRA_LATITUDE", center.getLatitude());
            resultIntent.putExtra("EXTRA_LONGITUDE", center.getLongitude());
            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }
}
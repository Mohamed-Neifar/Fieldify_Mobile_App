package com.example.fieldify;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.model.Terrain;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;

import java.util.List;

public class TerrainsMapActivity extends AppCompatActivity {

    private MapView map;
    private CardView cvPreview;
    private TextView tvPreviewName, tvPreviewDesc;
    private Button btnPreviewBook;

    private String selectedTerrainId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Context ctx = getApplicationContext();
        Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue("FieldifySfaxApp/1.0");
        
        // Clear cached 403 tiles (delete cache.db)
        try {
            File cacheDir = Configuration.getInstance().getOsmdroidTileCache();
            if (cacheDir != null && cacheDir.exists()) {
                File cacheDb = new File(cacheDir, "cache.db");
                if (cacheDb.exists()) cacheDb.delete();
                File cacheDbShm = new File(cacheDir, "cache.db-shm");
                if (cacheDbShm.exists()) cacheDbShm.delete();
                File cacheDbWal = new File(cacheDir, "cache.db-wal");
                if (cacheDbWal.exists()) cacheDbWal.delete();
            }
        } catch (Exception ignored) {
        }
        
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        setContentView(R.layout.activity_terrains_map);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_map), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.toolbar_map);
        toolbar.setNavigationOnClickListener(v -> finish());

        map = findViewById(R.id.map_view);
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
        map.getController().setZoom(13.0);

        // Centered on Sfax
        GeoPoint sfaxPoint = new GeoPoint(34.7406, 10.7603);
        map.getController().setCenter(sfaxPoint);

        cvPreview = findViewById(R.id.cv_terrain_preview);
        tvPreviewName = findViewById(R.id.tv_preview_name);
        tvPreviewDesc = findViewById(R.id.tv_preview_desc);
        btnPreviewBook = findViewById(R.id.btn_preview_book);

        btnPreviewBook.setOnClickListener(v -> {
            if (selectedTerrainId != null) {
                Intent intent = new Intent(this, TerrainDetailActivity.class);
                intent.putExtra("TERRAIN_ID", selectedTerrainId);
                startActivity(intent);
            }
        });

        loadMarkers();
    }

    private void loadMarkers() {
        List<Terrain> terrains = FieldifyRepository.getInstance(this).getActiveTerrains(0); // 0 means don't check favorite specific
        for (Terrain t : terrains) {
            if (t.getLatitude() != 0.0 && t.getLongitude() != 0.0) {
                Marker marker = new Marker(map);
                marker.setPosition(new GeoPoint(t.getLatitude(), t.getLongitude()));
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                marker.setTitle(t.getName());

                marker.setOnMarkerClickListener((m, mapView) -> {
                    selectedTerrainId = t.getId();
                    tvPreviewName.setText(t.getName());
                    tvPreviewDesc.setText(t.getCategory() + " • " + (int)t.getPricePerHour() + " DT/h");
                    cvPreview.setVisibility(View.VISIBLE);
                    mapView.getController().animateTo(m.getPosition());
                    return true;
                });

                map.getOverlays().add(marker);
            }
        }
        map.invalidate();
    }
    
    private boolean deleteDir(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) {
                    boolean success = deleteDir(new File(dir, child));
                    if (!success) {
                        return false;
                    }
                }
            }
        }
        return dir != null && dir.delete();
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
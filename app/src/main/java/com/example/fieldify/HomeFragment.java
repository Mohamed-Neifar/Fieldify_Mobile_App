package com.example.fieldify;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fieldify.adapter.CategoryAdapter;
import com.example.fieldify.adapter.TerrainAdapter;
import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.model.Terrain;
import com.example.fieldify.utils.SessionManager;
import com.example.fieldify.adapter.NotificationAdapter;
import com.example.fieldify.model.Notification;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.slider.Slider;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private RecyclerView rvCategories;
    private RecyclerView rvTerrains;
    private EditText etSearch;
    private ImageButton btnFilter;
    private TextView tvEmpty;
    private ImageButton btnNotifications;
    private ImageButton btnMoreHub;
    private TextView tvNotificationBadge;

    private TerrainAdapter terrainAdapter;
    private SessionManager sessionManager;

    private String selectedCategory = "Tous";
    private String searchQuery = "";
    private double maxPriceFilter = 200.0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        sessionManager = new SessionManager(requireContext());

        initViews(view);
        setupCategories();
        setupTerrains();
        setupSearchAndFilter();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        FieldifyRepository.getInstance(requireContext()).syncTerrainsFromBackend(requireContext());
        refreshTerrainsList();
        updateNotificationBadge();
    }
    
    private void updateNotificationBadge() {
        int unread = FieldifyRepository.getInstance(requireContext()).getUnreadNotificationCount(sessionManager.getUserId());
        if (unread > 0) {
            tvNotificationBadge.setVisibility(View.VISIBLE);
            tvNotificationBadge.setText(String.valueOf(unread));
        } else {
            tvNotificationBadge.setVisibility(View.GONE);
        }
    }
    
    private void showNotificationsDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        
        RecyclerView rv = new RecyclerView(requireContext());
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setPadding(0, 32, 0, 32);
        
        List<Notification> notifs = FieldifyRepository.getInstance(requireContext()).getNotifications(sessionManager.getUserId());
        if (notifs.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Aucune notification.");
            empty.setPadding(64, 64, 64, 64);
            dialog.setContentView(empty);
        } else {
            NotificationAdapter adapter = new NotificationAdapter(requireContext(), notifs);
            rv.setAdapter(adapter);
            dialog.setContentView(rv);
            
            // Mark as read
            FieldifyRepository.getInstance(requireContext()).markNotificationsAsRead(sessionManager.getUserId());
            tvNotificationBadge.setVisibility(View.GONE);
        }
        
        dialog.show();
    }

    private void initViews(View view) {
        rvCategories = view.findViewById(R.id.rv_categories);
        rvTerrains = view.findViewById(R.id.rv_terrains);
        etSearch = view.findViewById(R.id.et_search_query);
        btnFilter = view.findViewById(R.id.btn_open_filter);
        tvEmpty = view.findViewById(R.id.tv_empty_terrains);
        btnNotifications = view.findViewById(R.id.btn_notifications);
        btnMoreHub = view.findViewById(R.id.btn_more_hub);
        tvNotificationBadge = view.findViewById(R.id.tv_notification_badge);
        
        btnNotifications.setOnClickListener(v -> showNotificationsDialog());
        btnMoreHub.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), MoreActivity.class);
            startActivity(intent);
        });
    }

    private void setupCategories() {
        List<String> categories = new ArrayList<>();
        categories.add("🌐 Tous");
        
        List<com.example.fieldify.model.Sport> sports = FieldifyRepository.getInstance(requireContext()).getSports();
        for (com.example.fieldify.model.Sport sport : sports) {
            categories.add(sport.getIcon() + " " + sport.getName());
        }
        
        bindCategories(categories);
    }



    private void bindCategories(List<String> categories) {
        if (!isAdded()) return;
        CategoryAdapter categoryAdapter = new CategoryAdapter(requireContext(), categories, cleanCategory -> {
            selectedCategory = cleanCategory;
            refreshTerrainsList();
        });
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);
    }

    private void setupTerrains() {
        List<Terrain> initialTerrains = FieldifyRepository.getInstance(requireContext()).getActiveTerrains(sessionManager.getUserId());

        terrainAdapter = new TerrainAdapter(requireContext(), initialTerrains, new TerrainAdapter.OnTerrainClickListener() {
            @Override
            public void onTerrainClick(Terrain terrain) {
                Intent intent = new Intent(requireContext(), TerrainDetailActivity.class);
                intent.putExtra("TERRAIN_ID", terrain.getId());
                startActivity(intent);
            }

            @Override
            public void onFavoriteClick(Terrain terrain) {
                FieldifyRepository.getInstance(requireContext()).toggleFavorite(sessionManager.getUserId(), Long.parseLong(terrain.getId()));
                refreshTerrainsList();
            }
        });

        rvTerrains.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTerrains.setAdapter(terrainAdapter);
    }

    private void setupSearchAndFilter() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                refreshTerrainsList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
    }

    private void refreshTerrainsList() {
        String sportQuery = ("Tous".equalsIgnoreCase(selectedCategory) || "🌐 Tous".equalsIgnoreCase(selectedCategory)) ? null : selectedCategory; 
        
        List<Terrain> filtered = FieldifyRepository.getInstance(requireContext()).filterTerrains(sportQuery, searchQuery, maxPriceFilter, null, sessionManager.getUserId());
        
        if (terrainAdapter != null) {
            terrainAdapter.updateData(filtered);
        }
        if (tvEmpty != null) {
            tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showFilterBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_filter, null);

        TextView tvPriceVal = sheetView.findViewById(R.id.tv_filter_price_val);
        Slider sliderPrice = sheetView.findViewById(R.id.slider_max_price);
        View btnApply = sheetView.findViewById(R.id.btn_apply_filter);

        if (sliderPrice != null) {
            sliderPrice.setValue((float) maxPriceFilter);
            sliderPrice.addOnChangeListener((slider, value, fromUser) -> {
                maxPriceFilter = value;
                if (tvPriceVal != null) {
                    tvPriceVal.setText((int) value + " DT / h");
                }
            });
        }

        if (btnApply != null) {
            btnApply.setOnClickListener(v -> {
                refreshTerrainsList();
                dialog.dismiss();
            });
        }

        dialog.setContentView(sheetView);
        dialog.show();
    }
}
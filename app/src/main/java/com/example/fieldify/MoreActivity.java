package com.example.fieldify;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MoreActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_more);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_more), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.toolbar_more);
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView rvGrid = findViewById(R.id.rv_more_grid);
        rvGrid.setLayoutManager(new GridLayoutManager(this, 2));

        List<MoreItem> items = new ArrayList<>();
        items.add(new MoreItem("Carte des Stades", "Voir les terrains sur la carte", android.R.drawable.ic_dialog_map, () -> {
            startActivity(new Intent(MoreActivity.this, TerrainsMapActivity.class));
        }));
        items.add(new MoreItem("Mes Statistiques", "Matchs joués & dépenses", android.R.drawable.ic_menu_sort_by_size, () -> {
            Toast.makeText(this, "Statistiques : Fonctionnalité à venir.", Toast.LENGTH_SHORT).show();
        }));
        items.add(new MoreItem("Communauté Joueurs", "Liste des joueurs inscrits", android.R.drawable.ic_menu_myplaces, () -> {
            Toast.makeText(this, "Communauté : Fonctionnalité à venir.", Toast.LENGTH_SHORT).show();
        }));
        items.add(new MoreItem("Notifications", "Toutes mes alertes", android.R.drawable.ic_dialog_info, () -> {
            Toast.makeText(this, "Notifications : Fonctionnalité à venir.", Toast.LENGTH_SHORT).show();
        }));
        items.add(new MoreItem("Historique Matchs", "Matchs passés et terminés", android.R.drawable.ic_menu_recent_history, () -> {
            Toast.makeText(this, "Veuillez vous rendre dans Mes Matchs.", Toast.LENGTH_SHORT).show();
        }));
        items.add(new MoreItem("À propos & Aide", "Informations Fieldify", android.R.drawable.ic_menu_help, () -> {
            Toast.makeText(this, "Fieldify Local Version 1.0", Toast.LENGTH_SHORT).show();
        }));

        rvGrid.setAdapter(new MoreAdapter(items));
    }

    static class MoreItem {
        String title, subtitle;
        int iconRes;
        Runnable action;

        MoreItem(String title, String subtitle, int iconRes, Runnable action) {
            this.title = title;
            this.subtitle = subtitle;
            this.iconRes = iconRes;
            this.action = action;
        }
    }

    static class MoreAdapter extends RecyclerView.Adapter<MoreAdapter.MoreViewHolder> {
        private final List<MoreItem> items;

        MoreAdapter(List<MoreItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public MoreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_more_grid, parent, false);
            return new MoreViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull MoreViewHolder holder, int position) {
            MoreItem item = items.get(position);
            holder.tvTitle.setText(item.title);
            holder.tvSubtitle.setText(item.subtitle);
            holder.ivIcon.setImageResource(item.iconRes);
            holder.itemView.setOnClickListener(v -> {
                if (item.action != null) item.action.run();
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class MoreViewHolder extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvTitle, tvSubtitle;

            MoreViewHolder(View v) {
                super(v);
                ivIcon = v.findViewById(R.id.iv_more_icon);
                tvTitle = v.findViewById(R.id.tv_more_title);
                tvSubtitle = v.findViewById(R.id.tv_more_subtitle);
            }
        }
    }
}
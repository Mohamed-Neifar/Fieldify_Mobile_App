package com.example.fieldify.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.fieldify.R;
import com.example.fieldify.model.Terrain;
import com.example.fieldify.network.RetrofitClient;

import java.io.File;
import java.util.List;

public class TerrainAdapter extends RecyclerView.Adapter<TerrainAdapter.TerrainViewHolder> {

    public interface OnTerrainClickListener {
        void onTerrainClick(Terrain terrain);
        void onFavoriteClick(Terrain terrain);
    }

    private final Context context;
    private List<Terrain> terrains;
    private final OnTerrainClickListener listener;

    public TerrainAdapter(Context context, List<Terrain> terrains, OnTerrainClickListener listener) {
        this.context = context;
        this.terrains = terrains;
        this.listener = listener;
    }

    public void updateData(List<Terrain> newTerrains) {
        this.terrains = newTerrains;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TerrainViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_terrain, parent, false);
        return new TerrainViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TerrainViewHolder holder, int position) {
        Terrain terrain = terrains.get(position);

        holder.tvName.setText(terrain.getName());
        holder.tvZone.setText(terrain.getZone());
        holder.tvRating.setText(String.valueOf(terrain.getRating()));
        holder.tvCategoryBadge.setText(terrain.getCategory());
        holder.tvPrice.setText((int) terrain.getPricePerHour() + " DT / h");

        if (terrain.getImageUrls() != null && !terrain.getImageUrls().isEmpty() && !TextUtils.isEmpty(terrain.getImageUrls().get(0))) {
            loadTerrainImage(context, terrain.getImageUrls().get(0), holder.ivImage);
        } else if (terrain.getPrimaryImageResId() != 0) {
            Glide.with(context)
                    .load(terrain.getPrimaryImageResId())
                    .placeholder(R.drawable.img_welcome_sports)
                    .error(R.drawable.img_welcome_sports)
                    .into(holder.ivImage);
        } else {
            holder.ivImage.setImageResource(R.drawable.img_welcome_sports);
        }

        holder.btnFavorite.setImageResource(terrain.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);

        holder.btnFavorite.setOnClickListener(v -> {
            boolean newFavState = !terrain.isFavorite();
            terrain.setFavorite(newFavState);
            holder.btnFavorite.setImageResource(newFavState ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            Toast.makeText(context, newFavState ? "Ajouté aux favoris ❤️" : "Retiré des favoris", Toast.LENGTH_SHORT).show();

            if (listener != null) {
                listener.onFavoriteClick(terrain);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTerrainClick(terrain);
            }
        });
    }

    public static void loadTerrainImage(Context context, String imageRef, ImageView target) {
        if (imageRef == null || imageRef.isEmpty()) {
            target.setImageResource(R.drawable.img_welcome_sports);
            return;
        }

        if (imageRef.startsWith("drawable:")) {
            String drawableName = imageRef.substring(9);
            int resId = context.getResources().getIdentifier(drawableName, "drawable", context.getPackageName());
            if (resId != 0) {
                Glide.with(context)
                        .load(resId)
                        .placeholder(R.drawable.img_welcome_sports)
                        .error(R.drawable.img_welcome_sports)
                        .into(target);
            } else {
                target.setImageResource(R.drawable.img_welcome_sports);
            }
        } else if (imageRef.startsWith("file:")) {
            File file = new File(imageRef.substring(5));
            Glide.with(context)
                    .load(file)
                    .placeholder(R.drawable.img_welcome_sports)
                    .error(R.drawable.img_welcome_sports)
                    .into(target);
        } else {
            target.setImageResource(R.drawable.img_welcome_sports);
        }
    }

    @Override
    public int getItemCount() {
        return terrains != null ? terrains.size() : 0;
    }

    static class TerrainViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        ImageButton btnFavorite;
        TextView tvPrice, tvName, tvZone, tvRating, tvCategoryBadge;

        public TerrainViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_terrain_image);
            btnFavorite = itemView.findViewById(R.id.btn_favorite);
            tvPrice = itemView.findViewById(R.id.tv_terrain_price);
            tvName = itemView.findViewById(R.id.tv_terrain_name);
            tvZone = itemView.findViewById(R.id.tv_terrain_zone);
            tvRating = itemView.findViewById(R.id.tv_terrain_rating);
            tvCategoryBadge = itemView.findViewById(R.id.tv_terrain_category_badge);
        }
    }
}
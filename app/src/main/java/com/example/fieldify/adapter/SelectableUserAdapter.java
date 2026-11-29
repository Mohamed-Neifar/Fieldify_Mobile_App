package com.example.fieldify.adapter;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.fieldify.R;
import com.example.fieldify.model.User;
import com.google.android.material.imageview.ShapeableImageView;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SelectableUserAdapter extends RecyclerView.Adapter<SelectableUserAdapter.ViewHolder> {

    private final Context context;
    private final List<User> allUsers;
    private final List<User> filteredUsers;
    private final Set<String> selectedEmails = new HashSet<>();
    private String currentQuery = "";

    public SelectableUserAdapter(Context context, List<User> allUsers) {
        this.context = context;
        this.allUsers = allUsers;
        this.filteredUsers = new ArrayList<>(allUsers);
    }

    public void filter(String query) {
        currentQuery = query.toLowerCase().trim();
        filteredUsers.clear();

        if (currentQuery.isEmpty()) {
            filteredUsers.addAll(allUsers);
        } else {
            for (User u : allUsers) {
                if (u.getName().toLowerCase().contains(currentQuery) ||
                        u.getEmail().toLowerCase().contains(currentQuery)) {
                    filteredUsers.add(u);
                }
            }
            // If no exact match and query looks like an email, allow custom email
            boolean exactMatch = false;
            for (User u : filteredUsers) {
                if (u.getEmail().equalsIgnoreCase(currentQuery)) {
                    exactMatch = true;
                    break;
                }
            }
            if (!exactMatch && currentQuery.contains("@") && currentQuery.contains(".")) {
                User customEmailUser = new User(-1, "Inviter par e-mail", currentQuery, "", "", "", null, false);
                filteredUsers.add(customEmailUser);
            }
        }
        notifyDataSetChanged();
    }

    public List<String> getSelectedEmails() {
        return new ArrayList<>(selectedEmails);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user_selectable, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = filteredUsers.get(position);

        holder.tvName.setText(user.getName());
        holder.tvEmail.setText(user.getEmail());

        if (user.getId() == -1) {
            // Custom email item
            holder.ivAvatar.setImageResource(android.R.drawable.ic_menu_send);
        } else {
            if (!TextUtils.isEmpty(user.getProfileImageUri())) {
                Glide.with(context)
                        .load(new File(user.getProfileImageUri()))
                        .error(android.R.drawable.ic_menu_myplaces)
                        .into(holder.ivAvatar);
            } else {
                holder.ivAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
            }
        }

        boolean isSelected = selectedEmails.contains(user.getEmail());
        holder.cbSelected.setChecked(isSelected);

        if (isSelected) {
            holder.itemView.setBackgroundColor(Color.parseColor("#E6F2FF")); // Light blue
        } else {
            holder.itemView.setBackgroundColor(Color.TRANSPARENT);
        }

        holder.itemView.setOnClickListener(v -> {
            if (selectedEmails.contains(user.getEmail())) {
                selectedEmails.remove(user.getEmail());
            } else {
                selectedEmails.add(user.getEmail());
            }
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return filteredUsers.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView ivAvatar;
        TextView tvName;
        TextView tvEmail;
        CheckBox cbSelected;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_user_avatar);
            tvName = itemView.findViewById(R.id.tv_user_name);
            tvEmail = itemView.findViewById(R.id.tv_user_email);
            cbSelected = itemView.findViewById(R.id.cb_user_selected);
        }
    }
}
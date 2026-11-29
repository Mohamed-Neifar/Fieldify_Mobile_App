package com.example.fieldify;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.utils.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ProfileFragment extends Fragment {

    private EditText etName;
    private EditText etPhone;
    private EditText etEmail;
    private EditText etCity;
    private Button btnSave;
    private Button btnLogout;
    private ImageView ivProfilePhoto;
    private ImageButton btnEditPhoto;

    private SessionManager sessionManager;
    private String selectedProfileImageUri = null;

    private final ActivityResultLauncher<String> photoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    saveProfileImageInternally(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        sessionManager = new SessionManager(requireContext());

        initViews(view);
        loadSessionData();
        setupListeners();

        return view;
    }

    private void initViews(View view) {
        etName = view.findViewById(R.id.et_profile_name);
        etPhone = view.findViewById(R.id.et_profile_phone);
        etEmail = view.findViewById(R.id.et_profile_email);
        etCity = view.findViewById(R.id.et_profile_city);
        btnSave = view.findViewById(R.id.btn_save_profile);
        btnLogout = view.findViewById(R.id.btn_profile_logout);
        ivProfilePhoto = view.findViewById(R.id.iv_profile_photo);
        btnEditPhoto = view.findViewById(R.id.btn_edit_photo);
    }

    private void loadSessionData() {
        if (etName != null) {
            etName.setText(sessionManager.getUserName());
        }
        if (etEmail != null) {
            etEmail.setText(sessionManager.getUserEmail());
        }
        if (etPhone != null) {
            String phone = sessionManager.getUserPhone();
            etPhone.setText(phone != null && !phone.isEmpty() ? phone : "+216 22 123 456");
        }
        if (etCity != null) {
            etCity.setText("Sfax, Tunisie");
        }
        
        selectedProfileImageUri = sessionManager.getUserProfileImage();
        if (ivProfilePhoto != null) {
            if (selectedProfileImageUri != null && !selectedProfileImageUri.isEmpty()) {
                Glide.with(this)
                        .load(new File(selectedProfileImageUri))
                        .placeholder(R.drawable.img_welcome_sports)
                        .error(R.drawable.img_welcome_sports)
                        .into(ivProfilePhoto);
            } else {
                ivProfilePhoto.setImageResource(R.drawable.img_welcome_sports);
            }
        }
    }

    private void setupListeners() {
        if (btnEditPhoto != null) {
            btnEditPhoto.setOnClickListener(v -> photoPickerLauncher.launch("image/*"));
        }

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                String newName = etName.getText() != null ? etName.getText().toString().trim() : "";
                String newPhone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
                
                if (!newName.isEmpty()) {
                    FieldifyRepository.getInstance(requireContext()).updateUserProfile(
                            sessionManager.getUserId(), newName, newPhone, selectedProfileImageUri);
                            
                    sessionManager.saveUserSession(
                            sessionManager.getUserId(),
                            newName,
                            sessionManager.getUserEmail(),
                            newPhone,
                            sessionManager.getUserRole(),
                            selectedProfileImageUri
                    );
                    Toast.makeText(requireContext(), "Profil mis à jour avec succès !", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Le nom ne peut pas être vide.", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                sessionManager.logout();
                Toast.makeText(requireContext(), "Déconnexion réussie", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                startActivity(intent);
                requireActivity().finish();
            });
        }
    }
    
    private void saveProfileImageInternally(Uri uri) {
        try {
            File imagesDir = new File(requireContext().getFilesDir(), "profile_images");
            if (!imagesDir.exists()) {
                imagesDir.mkdirs();
            }

            String fileName = "profile_user_" + sessionManager.getUserId() + ".jpg";
            File destFile = new File(imagesDir, fileName);

            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream != null) {
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                FileOutputStream outputStream = new FileOutputStream(destFile);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream);
                
                outputStream.flush();
                outputStream.close();
                inputStream.close();
                
                selectedProfileImageUri = destFile.getAbsolutePath();
                
                if (ivProfilePhoto != null) {
                    Glide.with(this)
                            .load(destFile)
                            .placeholder(R.drawable.img_welcome_sports)
                            .error(R.drawable.img_welcome_sports)
                            .into(ivProfilePhoto);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "Erreur lors de la sauvegarde de l'image.", Toast.LENGTH_SHORT).show();
        }
    }
}
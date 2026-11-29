package com.example.fieldify;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.example.fieldify.adapter.ImageSliderAdapter;
import android.text.Editable;
import android.text.TextWatcher;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fieldify.adapter.SelectableUserAdapter;
import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.model.User;
import com.example.fieldify.model.Terrain;
import com.example.fieldify.model.Reservation;
import com.example.fieldify.utils.SessionManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.FrameLayout;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import java.util.Locale;
import java.text.SimpleDateFormat;
import android.widget.LinearLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TerrainDetailActivity extends AppCompatActivity {

    private String terrainIdStr = "t1";
    private Long terrainLongId = 1L;
    private Terrain currentTerrain;
    private SessionManager sessionManager;

    private ViewPager2 viewPagerPhotos;
    private TabLayout tabDots;
    private ImageButton btnBack;
    private ImageButton btnFavorite;

    private TextView tvName;
    private TextView tvAddress;
    private TextView tvPrice;
    private TextView tvDescription;
    private Button btnBookSlot;

    // Equipment View Containers
    private View eqParking, eqVestiaires, eqLight, eqCafe, eqShower;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_terrain_detail);

        sessionManager = new SessionManager(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_terrain_detail), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (getIntent() != null && getIntent().hasExtra("TERRAIN_ID")) {
            terrainIdStr = getIntent().getStringExtra("TERRAIN_ID");
            try {
                terrainLongId = Long.parseLong(terrainIdStr);
            } catch (Exception ignored) {
                terrainLongId = 1L;
            }
        }

        initViews();
        fetchTerrainDetail();
        setupListeners();
    }

    private void initViews() {
        viewPagerPhotos = findViewById(R.id.view_pager_photos);
        tabDots = findViewById(R.id.tab_dots);
        btnBack = findViewById(R.id.btn_detail_back);
        btnFavorite = findViewById(R.id.btn_detail_favorite);

        tvName = findViewById(R.id.tv_detail_name);
        tvAddress = findViewById(R.id.tv_detail_address);
        tvPrice = findViewById(R.id.tv_detail_price);
        tvDescription = findViewById(R.id.tv_detail_description);
        btnBookSlot = findViewById(R.id.btn_book_slot);

        eqParking = findViewById(R.id.eq_parking);
        eqVestiaires = findViewById(R.id.eq_vestiaires);
        eqLight = findViewById(R.id.eq_light);
        eqCafe = findViewById(R.id.eq_cafe);
        eqShower = findViewById(R.id.eq_shower);
    }

    private void fetchTerrainDetail() {
        currentTerrain = FieldifyRepository.getInstance(this).getTerrainById(terrainLongId, sessionManager.getUserId());
        if (currentTerrain == null) {
            Toast.makeText(this, "Espace non trouvé.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindData();
    }

    private void bindData() {
        if (currentTerrain == null) return;

        tvName.setText(currentTerrain.getName());
        tvAddress.setText(currentTerrain.getAddress());
        tvPrice.setText((int) currentTerrain.getPricePerHour() + " DT / heure");
        tvDescription.setText(currentTerrain.getDescription());

        // Setup Photo Slider
        List<?> sources = (currentTerrain.getImageUrls() != null && !currentTerrain.getImageUrls().isEmpty())
                ? currentTerrain.getImageUrls()
                : currentTerrain.getImageResIds();

        if (sources != null && !sources.isEmpty()) {
            ImageSliderAdapter sliderAdapter = new ImageSliderAdapter(this, sources);
            viewPagerPhotos.setAdapter(sliderAdapter);

            new TabLayoutMediator(tabDots, viewPagerPhotos, (tab, position) -> {
            }).attach();
        }

        // Dynamic Equipment Display
        bindEquipments(currentTerrain.getEquipments());

        updateFavoriteIcon();
    }

    private void bindEquipments(List<String> equipments) {
        List<String> list = equipments != null ? equipments : new ArrayList<>();
        List<String> lowerEquip = new ArrayList<>();
        for (String eq : list) {
            if (eq != null) lowerEquip.add(eq.toLowerCase().trim());
        }

        if (eqParking != null) eqParking.setVisibility(lowerEquip.contains("parking") ? View.VISIBLE : View.GONE);
        if (eqVestiaires != null) eqVestiaires.setVisibility(lowerEquip.contains("vestiaires") || lowerEquip.contains("vestiaire") ? View.VISIBLE : View.GONE);
        if (eqLight != null) eqLight.setVisibility(lowerEquip.contains("éclairage led") || lowerEquip.contains("eclairage") || lowerEquip.contains("lumière") ? View.VISIBLE : View.GONE);
        if (eqCafe != null) eqCafe.setVisibility(lowerEquip.contains("café") || lowerEquip.contains("cafe") || lowerEquip.contains("buvette") ? View.VISIBLE : View.GONE);
        if (eqShower != null) eqShower.setVisibility(lowerEquip.contains("douches") || lowerEquip.contains("douche") ? View.VISIBLE : View.GONE);
    }

    private void updateFavoriteIcon() {
        if (currentTerrain != null) {
            boolean isFav = FieldifyRepository.getInstance(this).isFavorite(sessionManager.getUserId(), terrainLongId);
            currentTerrain.setFavorite(isFav);
            btnFavorite.setImageResource(isFav ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnFavorite.setOnClickListener(v -> {
            if (currentTerrain != null) {
                FieldifyRepository.getInstance(this).toggleFavorite(sessionManager.getUserId(), terrainLongId);
                updateFavoriteIcon();
                Toast.makeText(this, currentTerrain.isFavorite() ? "Ajouté aux favoris" : "Retiré des favoris", Toast.LENGTH_SHORT).show();
            }
        });

        btnBookSlot.setOnClickListener(v -> showBookingDialog());
    }

    private String selectedDateIso = "";
    private String selectedCustomSlotStr = "";
    private double currentSlotDuration = 1.5;
    
    private void showBookingDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.dialog_booking, null);

        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog d = (BottomSheetDialog) dialogInterface;
            FrameLayout bottomSheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });

        RadioGroup rgDates = sheetView.findViewById(R.id.rg_dates);
        ChipGroup cgSlots = sheetView.findViewById(R.id.cg_time_slots);
        RadioGroup rgPayment = sheetView.findViewById(R.id.rg_payment_mode);
        ImageButton btnCalendar = sheetView.findViewById(R.id.btn_calendar);
        TextView tvSelectedDateDisplay = sheetView.findViewById(R.id.tv_selected_date_display);
        
        LinearLayout layoutCustomTime = sheetView.findViewById(R.id.layout_custom_time);
        Button btnPickTime = sheetView.findViewById(R.id.btn_pick_time);
        RadioGroup rgDuration = sheetView.findViewById(R.id.rg_duration);
        TextView tvCustomSlotResult = sheetView.findViewById(R.id.tv_custom_slot_result);
        
        EditText etSearchFriends = sheetView.findViewById(R.id.et_search_friends);
        RecyclerView rvFriendsList = sheetView.findViewById(R.id.rv_friends_list);
        rvFriendsList.setLayoutManager(new LinearLayoutManager(this));
        
        TextView tvTotalPrice = sheetView.findViewById(R.id.tv_total_price_summary);
        Button btnConfirm = sheetView.findViewById(R.id.btn_confirm_booking);

        SelectableUserAdapter friendsAdapter = setupFriendsList(etSearchFriends, rvFriendsList);

        // Setup dates (Today + next 6 days)
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdfDisplay = new SimpleDateFormat("dd MMM", Locale.FRANCE);
        SimpleDateFormat sdfIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        
        for (int i = 0; i < 7; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(sdfDisplay.format(cal.getTime()));
            rb.setTag(sdfIso.format(cal.getTime()));
            rb.setPadding(32, 16, 32, 16);
            
            RadioGroup.LayoutParams params = new RadioGroup.LayoutParams(RadioGroup.LayoutParams.WRAP_CONTENT, RadioGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 16, 0);
            rgDates.addView(rb, params);
            
            if (i == 0) {
                rb.setChecked(true);
                selectedDateIso = (String) rb.getTag();
                updateDateDisplay(tvSelectedDateDisplay, cal.getTimeInMillis());
            }
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        
        btnCalendar.setOnClickListener(v -> {
            Calendar today = Calendar.getInstance();
            DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar chosen = Calendar.getInstance();
                chosen.set(year, month, dayOfMonth);
                selectedDateIso = sdfIso.format(chosen.getTime());
                rgDates.clearCheck();
                updateDateDisplay(tvSelectedDateDisplay, chosen.getTimeInMillis());
                fetchBookedSlots(selectedDateIso, cgSlots);
            }, today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH));
            dpd.getDatePicker().setMinDate(today.getTimeInMillis());
            dpd.show();
        });

        fetchBookedSlots(selectedDateIso, cgSlots);

        rgDates.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId != -1) {
                RadioButton rb = sheetView.findViewById(checkedId);
                selectedDateIso = (String) rb.getTag();
                tvSelectedDateDisplay.setVisibility(View.GONE);
                fetchBookedSlots(selectedDateIso, cgSlots);
            }
        });
        
        cgSlots.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);
                if (checkedId == R.id.rb_slot_custom) {
                    layoutCustomTime.setVisibility(View.VISIBLE);
                    updateTotalPrice(tvTotalPrice, currentSlotDuration);
                    validateCustomSlot(tvCustomSlotResult, btnConfirm, cgSlots);
                } else {
                    layoutCustomTime.setVisibility(View.GONE);
                    updateTotalPrice(tvTotalPrice, 1.5);
                    btnConfirm.setEnabled(true);
                }
            }
        });
        
        btnPickTime.setOnClickListener(v -> {
            TimePickerDialog tpd = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                String timeStr = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                btnPickTime.setText(timeStr);
                btnPickTime.setTag(timeStr);
                updateCustomSlotPreview(tvCustomSlotResult, btnPickTime, cgSlots, btnConfirm);
            }, 18, 0, true);
            tpd.show();
        });
        
        rgDuration.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_dur_1) currentSlotDuration = 1.0;
            else if (checkedId == R.id.rb_dur_15) currentSlotDuration = 1.5;
            else if (checkedId == R.id.rb_dur_2) currentSlotDuration = 2.0;
            
            updateTotalPrice(tvTotalPrice, currentSlotDuration);
            updateCustomSlotPreview(tvCustomSlotResult, btnPickTime, cgSlots, btnConfirm);
        });

        btnConfirm.setOnClickListener(v -> {
            String selectedSlot = "";
            int slotId = -1;
            List<Integer> checkedIds = cgSlots.getCheckedChipIds();
            if (!checkedIds.isEmpty()) {
                slotId = checkedIds.get(0);
            }
            
            if (slotId == R.id.rb_slot_custom) {
                selectedSlot = selectedCustomSlotStr;
                if (TextUtils.isEmpty(selectedSlot)) {
                    Toast.makeText(this, "Veuillez choisir une heure de début.", Toast.LENGTH_SHORT).show();
                    return;
                }
            } else if (slotId != -1) {
                Chip rb = sheetView.findViewById(slotId);
                selectedSlot = getCleanSlotName(rb.getText().toString());
            } else {
                Toast.makeText(this, "Veuillez sélectionner un créneau horaire.", Toast.LENGTH_SHORT).show();
                return;
            }

            List<String> friendsList = friendsAdapter.getSelectedEmails();
            final boolean isOnlinePay = rgPayment != null && rgPayment.getCheckedRadioButtonId() == R.id.rb_pay_online;

            if (isOnlinePay) {
                btnConfirm.setEnabled(false);
                btnConfirm.setText("Validation du paiement D17...");
                Toast.makeText(TerrainDetailActivity.this, "Validation du paiement en ligne en cours...", Toast.LENGTH_SHORT).show();

                final String finalSlot = selectedSlot;
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Toast.makeText(TerrainDetailActivity.this, "Paiement validé — Réservation confirmée !", Toast.LENGTH_SHORT).show();
                    sendReservationApi(selectedDateIso, finalSlot, friendsList, dialog, true, currentSlotDuration);
                }, 1000);
            } else {
                sendReservationApi(selectedDateIso, selectedSlot, friendsList, dialog, false, currentSlotDuration);
            }
        });

        dialog.setContentView(sheetView);
        dialog.show();
    }
    
    private void updateDateDisplay(TextView tv, long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE dd MMMM yyyy", Locale.FRANCE);
        tv.setText(sdf.format(millis));
        tv.setVisibility(View.VISIBLE);
    }
    
    private void updateTotalPrice(TextView tv, double durationHours) {
        if (currentTerrain != null && tv != null) {
            double total = currentTerrain.getPricePerHour() * durationHours;
            tv.setText(String.format(Locale.US, "%.1f DT", total));
        }
    }
    
    private void updateCustomSlotPreview(TextView tvResult, Button btnPick, ChipGroup cgSlots, Button btnConfirm) {
        if (btnPick.getTag() == null) {
            tvResult.setText("Veuillez choisir l'heure de début");
            tvResult.setTextColor(getColor(R.color.text_secondary));
            btnConfirm.setEnabled(false);
            return;
        }
        
        String startStr = (String) btnPick.getTag();
        String[] parts = startStr.split(":");
        int startMin = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        int endMin = startMin + (int)(currentSlotDuration * 60);
        
        int endHour = (endMin / 60) % 24;
        int endM = endMin % 60;
        
        selectedCustomSlotStr = startStr + " - " + String.format(Locale.US, "%02d:%02d", endHour, endM);
        tvResult.setText("Créneau : " + selectedCustomSlotStr);
        tvResult.setTextColor(getColor(R.color.orange_primary));
        
        validateCustomSlot(tvResult, btnConfirm, cgSlots);
    }
    
    private void validateCustomSlot(TextView tvResult, Button btnConfirm, ChipGroup cgSlots) {
        if (TextUtils.isEmpty(selectedCustomSlotStr)) return;
        
        List<String> booked = FieldifyRepository.getInstance(this).getBookedTimeSlots(terrainLongId, selectedDateIso);
        boolean conflict = false;
        
        int myStart = parseTimeMins(selectedCustomSlotStr.split("-")[0]);
        int myEnd = parseTimeMins(selectedCustomSlotStr.split("-")[1]);
        if (myEnd < myStart) myEnd += 24 * 60; // Next day end
        
        for (String b : booked) {
            int bStart = parseTimeMins(b.split("-")[0]);
            int bEnd = parseTimeMins(b.split("-")[1]);
            if (bEnd < bStart) bEnd += 24 * 60;
            
            if (myStart < bEnd && myEnd > bStart) {
                conflict = true;
                break;
            }
        }
        
        if (conflict) {
            tvResult.setText("Conflit : " + selectedCustomSlotStr + " est déjà pris");
            tvResult.setTextColor(getColor(android.R.color.holo_red_dark));
            btnConfirm.setEnabled(false);
        } else {
            tvResult.setText("Créneau valide : " + selectedCustomSlotStr);
            tvResult.setTextColor(getColor(R.color.orange_primary));
            btnConfirm.setEnabled(true);
        }
    }
    
    private int parseTimeMins(String t) {
        String[] p = t.trim().split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    public static String extractPureEmail(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "";
        }
        String str = input.trim();

        if (str.contains("(") && str.contains(")")) {
            int start = str.indexOf("(");
            int end = str.indexOf(")", start);
            if (end > start) {
                String inside = str.substring(start + 1, end).trim();
                if (inside.contains("@")) {
                    return inside.toLowerCase(Locale.ROOT);
                }
            }
        }

        if (str.contains(" - ")) {
            String[] parts = str.split(" - ");
            for (String part : parts) {
                if (part.trim().contains("@")) {
                    return part.trim().toLowerCase(Locale.ROOT);
                }
            }
        }

        if (str.contains(" ")) {
            String[] tokens = str.split("\\s+");
            for (String token : tokens) {
                if (token.contains("@")) {
                    return token.replaceAll("[()<>]", "").trim().toLowerCase(Locale.ROOT);
                }
            }
        }

        return str.replaceAll("[()<>]", "").trim().toLowerCase(Locale.ROOT);
    }

    private SelectableUserAdapter setupFriendsList(EditText etSearchFriends, RecyclerView rvFriendsList) {
        List<User> users = FieldifyRepository.getInstance(this).getPlayersExcept(sessionManager.getUserId());
        SelectableUserAdapter adapter = new SelectableUserAdapter(this, users);
        rvFriendsList.setAdapter(adapter);

        etSearchFriends.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    rvFriendsList.setVisibility(View.VISIBLE);
                } else {
                    rvFriendsList.setVisibility(View.GONE);
                }
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        return adapter;
    }

    private void sendReservationApi(String date, String timeSlot, List<String> friendsList, BottomSheetDialog dialog, boolean isPaidOnline, double durationHours) {
        String paymentMethod = isPaidOnline ? "ONLINE" : "CASH";
        String status = isPaidOnline ? "CONFIRMED" : "PENDING";
        
        double finalPrice = currentTerrain.getPricePerHour() * durationHours;
        
        long result = FieldifyRepository.getInstance(this).createReservation(
                terrainLongId, sessionManager.getUserId(), date, timeSlot, finalPrice, 
                paymentMethod, status, friendsList);
                
        if (result > 0) {
            String msg = isPaidOnline ? "Paiement validé — Réservation confirmée !" : "Réservation transmise ! En attente de confirmation.";
            Toast.makeText(TerrainDetailActivity.this, msg, Toast.LENGTH_LONG).show();
            dialog.dismiss();
            finish();
        } else if (result == -1) {
            Toast.makeText(TerrainDetailActivity.this, "Ce créneau vient d'être réservé par un autre utilisateur.", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(TerrainDetailActivity.this, "Erreur lors de la réservation.", Toast.LENGTH_LONG).show();
        }
    }

    private void fetchBookedSlots(String date, ChipGroup cgSlots) {
        resetSlotsToAvailable(cgSlots);
        List<String> booked = FieldifyRepository.getInstance(this).getBookedTimeSlots(terrainLongId, date);
        for (int i = 0; i < cgSlots.getChildCount(); i++) {
            View child = cgSlots.getChildAt(i);
            if (child instanceof Chip) {
                Chip rb = (Chip) child;
                String baseSlot = getCleanSlotName(rb.getText().toString());
                boolean isBooked = booked.contains(baseSlot);
                rb.setEnabled(!isBooked);
                if (isBooked) {
                    rb.setText(baseSlot + " (Déjà réservé)");
                } else {
                    rb.setText(baseSlot);
                }
            }
        }
    }

    private void resetSlotsToAvailable(ChipGroup cgSlots) {
        if (cgSlots == null) return;
        for (int i = 0; i < cgSlots.getChildCount(); i++) {
            View child = cgSlots.getChildAt(i);
            if (child instanceof Chip) {
                Chip rb = (Chip) child;
                String baseSlot = getCleanSlotName(rb.getText().toString());
                rb.setText(baseSlot);
                rb.setEnabled(true);
            }
        }
    }

    private String getCleanSlotName(String rawText) {
        if (rawText == null) return "";
        return rawText.replace(" (Déjà réservé)", "").trim();
    }


}
package com.example.fieldify;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fieldify.adapter.InvitationAdapter;
import com.example.fieldify.adapter.ReservationAdapter;
import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.model.Invitation;
import com.example.fieldify.model.Reservation;
import com.example.fieldify.utils.SessionManager;
import android.text.Editable;
import android.text.TextWatcher;
import com.example.fieldify.adapter.SelectableUserAdapter;
import com.example.fieldify.model.User;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class MyMatchesFragment extends Fragment {

    private TabLayout tabLayout;
    private RecyclerView rvMatches;
    private TextView tvEmpty;
    private SessionManager sessionManager;

    private int selectedTabPosition = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_matches, container, false);

        sessionManager = new SessionManager(requireContext());

        initViews(view);
        setupTabs();
        setupRecyclerView();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        FieldifyRepository.getInstance(requireContext()).syncExpiredBookingsAndInvitations();
        refreshCurrentTabList();
    }

    private void initViews(View view) {
        tabLayout = view.findViewById(R.id.tab_matches);
        rvMatches = view.findViewById(R.id.rv_matches_list);
        tvEmpty = view.findViewById(R.id.tv_empty_matches);
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedTabPosition = tab.getPosition();
                refreshCurrentTabList();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void setupRecyclerView() {
        rvMatches.setLayoutManager(new LinearLayoutManager(requireContext()));
    }

    private void refreshCurrentTabList() {
        if (selectedTabPosition == 0) {
            // Mes Réservations
            List<Reservation> list = FieldifyRepository.getInstance(requireContext()).getMyReservations(sessionManager.getUserId(), false);
            bindReservations(list);
        } else if (selectedTabPosition == 1) {
            // Invitations reçues
            fetchMyInvitations();
        } else {
            // Historique
            List<Reservation> list = FieldifyRepository.getInstance(requireContext()).getMyReservations(sessionManager.getUserId(), true);
            bindReservations(list);
        }
    }

    private void bindReservations(List<Reservation> list) {
        if (!isAdded()) return;
        ReservationAdapter adapter = new ReservationAdapter(requireContext(), list, this::showAddFriendDialog);
        rvMatches.setAdapter(adapter);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void fetchMyInvitations() {
        List<Invitation> list = FieldifyRepository.getInstance(requireContext()).getMyInvitations(sessionManager.getUserId());
        bindInvitations(list);
    }

    private void bindInvitations(List<Invitation> list) {
        if (!isAdded()) return;
        InvitationAdapter adapter = new InvitationAdapter(requireContext(), list, new InvitationAdapter.OnInvitationActionListener() {
            @Override
            public void onAccept(Invitation invitation) {
                respondToInvitation(invitation, "ACCEPTED");
            }

            @Override
            public void onRefuse(Invitation invitation) {
                respondToInvitation(invitation, "DECLINED");
            }
        });
        rvMatches.setAdapter(adapter);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void respondToInvitation(Invitation invitation, String actionStatus) {
        long invId = 1L;
        try {
            invId = Long.parseLong(invitation.getId());
        } catch (Exception ignored) {
        }
        
        FieldifyRepository.getInstance(requireContext()).respondInvitation(invId, actionStatus);
        
        if ("ACCEPTED".equals(actionStatus)) {
            Toast.makeText(requireContext(), "Invitation acceptée !", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Invitation refusée.", Toast.LENGTH_SHORT).show();
        }
        refreshCurrentTabList();
    }

    private void showAddFriendDialog(Reservation reservation) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_invite_friends, null);

        EditText etSearch = sheetView.findViewById(R.id.et_search_friends);
        RecyclerView rvFriendsList = sheetView.findViewById(R.id.rv_friends_list);
        rvFriendsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        View btnConfirm = sheetView.findViewById(R.id.btn_confirm_invite);

        List<User> users = FieldifyRepository.getInstance(requireContext()).getPlayersExcept(sessionManager.getUserId());
        SelectableUserAdapter adapter = new SelectableUserAdapter(requireContext(), users);
        rvFriendsList.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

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
            public void afterTextChanged(Editable s) {}
        });

        btnConfirm.setOnClickListener(v -> {
            List<String> friendsList = adapter.getSelectedEmails();
            if (!friendsList.isEmpty()) {
                long resId = 1L;
                try {
                    resId = Long.parseLong(reservation.getId());
                } catch (Exception ignored) {
                }

                for (String email : friendsList) {
                    FieldifyRepository.getInstance(requireContext()).inviteFriend(resId, email, sessionManager.getUserId());
                }
                
                Toast.makeText(requireContext(), friendsList.size() + " ami(s) invité(s) !", Toast.LENGTH_SHORT).show();
                refreshCurrentTabList();
            }
            dialog.dismiss();
        });

        dialog.setContentView(sheetView);
        dialog.show();
    }
}
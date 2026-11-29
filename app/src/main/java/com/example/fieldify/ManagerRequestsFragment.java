package com.example.fieldify;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fieldify.adapter.ManagerRequestAdapter;
import com.example.fieldify.database.FieldifyRepository;
import com.example.fieldify.utils.SessionManager;
import com.example.fieldify.model.Reservation;
import java.util.ArrayList;
import java.util.List;

public class ManagerRequestsFragment extends Fragment {

    private RecyclerView rvRequests;
    private TextView tvEmpty;
    private ManagerRequestAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manager_requests, container, false);

        rvRequests = view.findViewById(R.id.rv_manager_requests);
        tvEmpty = view.findViewById(R.id.tv_empty_manager_requests);

        rvRequests.setLayoutManager(new LinearLayoutManager(requireContext()));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        FieldifyRepository.getInstance(requireContext()).syncExpiredBookingsAndInvitations();
        refreshList();
    }

    private void refreshList() {
        SessionManager sessionManager = new SessionManager(requireContext());
        List<Reservation> list = FieldifyRepository.getInstance(requireContext()).getManagerReservations(sessionManager.getUserId());
        bindRequests(list);
    }

    private void bindRequests(List<Reservation> list) {
        if (!isAdded()) return;

        if (adapter == null) {
            adapter = new ManagerRequestAdapter(requireContext(), list, new ManagerRequestAdapter.OnRequestActionListener() {
                @Override
                public void onAccept(Reservation reservation) {
                    updateStatusOnServer(reservation, "CONFIRMED", "Réservation acceptée !");
                }

                @Override
                public void onRefuse(Reservation reservation, String reason) {
                    updateStatusOnServer(reservation, "REJECTED", "Réservation refusée : " + reason);
                }
            });
            rvRequests.setAdapter(adapter);
        } else {
            adapter.updateData(list);
        }

        if (tvEmpty != null) {
            tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void updateStatusOnServer(Reservation reservation, String status, String successMessage) {
        long resId = 1L;
        try {
            resId = Long.parseLong(reservation.getId());
        } catch (Exception ignored) {
        }
        
        String rejectionReason = "REJECTED".equals(status) ? successMessage : null;
        FieldifyRepository.getInstance(requireContext()).updateReservationStatus(resId, status, rejectionReason);
        
        Toast.makeText(requireContext(), successMessage, Toast.LENGTH_SHORT).show();
        refreshList();
    }
}
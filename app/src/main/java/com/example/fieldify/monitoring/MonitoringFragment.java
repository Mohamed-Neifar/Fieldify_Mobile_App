package com.example.fieldify.monitoring;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fieldify.R;
import com.example.fieldify.database.MonitoringRepository;
import com.example.fieldify.network.FieldifyApiService;
import com.example.fieldify.network.RetrofitClient;
import com.example.fieldify.network.model.MonitoringSummaryDto;
import com.example.fieldify.network.model.TerrainPerformanceDto;
import com.example.fieldify.network.model.TrendDto;
import com.example.fieldify.utils.SessionManager;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MonitoringFragment extends Fragment {

    private static final String TAG = "MonitoringFragment";
    private TextView tvTotalReservations, tvEstimatedRevenue, tvPendingReservations, tvOccupancyRate;
    private Spinner spinnerPeriod, spinnerTerrain;
    private BarChart chartMonthlyReservations, chartTerrainPerformance, chartOccupancyPerformance;
    private PieChart chartStatusDistribution;

    private MonitoringRepository repository;
    private FieldifyApiService apiService;
    private long managerId;
    private List<MonitoringRepository.TerrainOption> terrainOptions;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_monitoring, container, false);

        repository = new MonitoringRepository(requireContext());
        apiService = RetrofitClient.getFieldifyApiService(requireContext());
        SessionManager sessionManager = new SessionManager(requireContext());
        managerId = sessionManager.getUserId();
        if (managerId <= 0) {
            managerId = 3; // Fallback demo manager ID
        }

        initViews(view);
        setupSpinners();
        loadDashboardData();

        return view;
    }

    private void initViews(View view) {
        tvTotalReservations = view.findViewById(R.id.tv_kpi_total_reservations);
        tvEstimatedRevenue = view.findViewById(R.id.tv_kpi_estimated_revenue);
        tvPendingReservations = view.findViewById(R.id.tv_kpi_pending_reservations);
        tvOccupancyRate = view.findViewById(R.id.tv_kpi_occupancy_rate);

        spinnerPeriod = view.findViewById(R.id.spinner_period_filter);
        spinnerTerrain = view.findViewById(R.id.spinner_terrain_filter);

        chartMonthlyReservations = view.findViewById(R.id.chart_monthly_reservations);
        chartTerrainPerformance = view.findViewById(R.id.chart_terrain_performance);
        chartStatusDistribution = view.findViewById(R.id.chart_status_distribution);
        chartOccupancyPerformance = view.findViewById(R.id.chart_occupancy_performance);
    }

    private void setupSpinners() {
        List<String> periods = new ArrayList<>();
        periods.add("6 Derniers mois");
        periods.add("Derniers 30 jours");
        periods.add("Derniers 7 jours");
        periods.add("12 Derniers mois");

        ArrayAdapter<String> periodAdapter = new ArrayAdapter<>(requireContext(), R.layout.spinner_item, periods);
        periodAdapter.setDropDownViewResource(R.layout.spinner_item);
        spinnerPeriod.setAdapter(periodAdapter);

        terrainOptions = repository.getManagerTerrains(managerId);
        List<String> terrainNames = new ArrayList<>();
        terrainNames.add("Tous les terrains");
        for (MonitoringRepository.TerrainOption t : terrainOptions) {
            terrainNames.add(t.name);
        }

        ArrayAdapter<String> terrainAdapter = new ArrayAdapter<>(requireContext(), R.layout.spinner_item, terrainNames);
        terrainAdapter.setDropDownViewResource(R.layout.spinner_item);
        spinnerTerrain.setAdapter(terrainAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadDashboardData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerPeriod.setOnItemSelectedListener(filterListener);
        spinnerTerrain.setOnItemSelectedListener(filterListener);
    }

    private void loadDashboardData() {
        String periodSelection = spinnerPeriod.getSelectedItem() != null ? spinnerPeriod.getSelectedItem().toString() : "6 Derniers mois";
        int months = 6;
        if (periodSelection.contains("30")) months = 1;
        else if (periodSelection.contains("7")) months = 1;
        else if (periodSelection.contains("12")) months = 12;

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        String endDate = sdf.format(cal.getTime());
        cal.add(Calendar.MONTH, -months);
        String startDate = sdf.format(cal.getTime());

        Long selectedTerrainId = null;
        int terrainPos = spinnerTerrain.getSelectedItemPosition();
        if (terrainPos > 0 && terrainPos <= terrainOptions.size()) {
            selectedTerrainId = terrainOptions.get(terrainPos - 1).id;
        }

        final Long finalTerrainId = selectedTerrainId;
        final int finalMonths = months;

        // Fetch from Spring Boot Backend Authoritative API
        apiService.getMonitoringSummary(startDate, endDate, finalTerrainId).enqueue(new Callback<MonitoringSummaryDto>() {
            @Override
            public void onResponse(@NonNull Call<MonitoringSummaryDto> call, @NonNull Response<MonitoringSummaryDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    MonitoringSummaryDto summary = response.body();
                    tvTotalReservations.setText(String.valueOf(summary.getTotalReservations()));
                    String revStr = String.format(Locale.FRENCH, "%,.0f TND", summary.getEstimatedRevenue()).replace(',', ' ');
                    tvEstimatedRevenue.setText(revStr);
                    tvPendingReservations.setText(String.valueOf(summary.getPendingReservations()));
                    tvOccupancyRate.setText(String.format(Locale.getDefault(), "%.1f%%", summary.getOccupancyRate()));
                } else {
                    loadFromLocalFallback(startDate, endDate, finalTerrainId, finalMonths);
                }
            }

            @Override
            public void onFailure(@NonNull Call<MonitoringSummaryDto> call, @NonNull Throwable t) {
                Log.w(TAG, "Backend monitoring summary failed, falling back to SQLite: " + t.getMessage());
                loadFromLocalFallback(startDate, endDate, finalTerrainId, finalMonths);
            }
        });

        loadBackendCharts(startDate, endDate, finalMonths);
    }

    private void loadFromLocalFallback(String startDate, String endDate, Long selectedTerrainId, int months) {
        int totalRes = repository.getTotalReservations(managerId, startDate, endDate, selectedTerrainId, null);
        double revenue = repository.getEstimatedRevenue(managerId, startDate, endDate, selectedTerrainId, null);
        int pending = repository.getPendingReservationsCount(managerId, selectedTerrainId, null);
        double occupancy = repository.calculateOccupancyRate(managerId, startDate, endDate, selectedTerrainId, null);

        tvTotalReservations.setText(String.valueOf(totalRes));
        String revStr = String.format(Locale.FRENCH, "%,.0f TND", revenue).replace(',', ' ');
        tvEstimatedRevenue.setText(revStr);
        tvPendingReservations.setText(String.valueOf(pending));
        tvOccupancyRate.setText(String.format(Locale.getDefault(), "%.1f%%", occupancy));

        loadMonthlyChart(months);
        loadTerrainPerformanceChart(startDate, endDate);
        loadStatusDistributionChart(startDate, endDate);
        loadOccupancyChart(startDate, endDate);
    }

    private void loadBackendCharts(String startDate, String endDate, int months) {
        apiService.getReservationsTrend(startDate, endDate).enqueue(new Callback<List<TrendDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<TrendDto>> call, @NonNull Response<List<TrendDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<TrendDto> trends = response.body();
                    List<BarEntry> entries = new ArrayList<>();
                    for (int i = 0; i < trends.size(); i++) {
                        entries.add(new BarEntry(i, trends.get(i).getCount()));
                    }
                    BarDataSet dataSet = new BarDataSet(entries, "Réservations");
                    dataSet.setColor(Color.rgb(255, 107, 0));
                    dataSet.setValueTextSize(11f);
                    BarData data = new BarData(dataSet);
                    chartMonthlyReservations.setData(data);
                    chartMonthlyReservations.getDescription().setEnabled(false);
                    chartMonthlyReservations.getAxisRight().setEnabled(false);
                    chartMonthlyReservations.invalidate();
                } else {
                    loadMonthlyChart(months);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<TrendDto>> call, @NonNull Throwable t) {
                loadMonthlyChart(months);
            }
        });

        apiService.getTerrainPerformance(startDate, endDate).enqueue(new Callback<List<TerrainPerformanceDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<TerrainPerformanceDto>> call, @NonNull Response<List<TerrainPerformanceDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<TerrainPerformanceDto> perfs = response.body();
                    List<BarEntry> entries = new ArrayList<>();
                    List<BarEntry> occEntries = new ArrayList<>();
                    for (int i = 0; i < perfs.size(); i++) {
                        entries.add(new BarEntry(i, perfs.get(i).getBookingCount()));
                        occEntries.add(new BarEntry(i, (float) perfs.get(i).getOccupancyRate()));
                    }
                    BarDataSet dataSet = new BarDataSet(entries, "Réservations par terrain");
                    dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
                    chartTerrainPerformance.setData(new BarData(dataSet));
                    chartTerrainPerformance.getDescription().setEnabled(false);
                    chartTerrainPerformance.invalidate();

                    BarDataSet occSet = new BarDataSet(occEntries, "Taux d'occupation (%)");
                    occSet.setColor(Color.rgb(13, 148, 136));
                    chartOccupancyPerformance.setData(new BarData(occSet));
                    chartOccupancyPerformance.getDescription().setEnabled(false);
                    chartOccupancyPerformance.invalidate();
                } else {
                    loadTerrainPerformanceChart(startDate, endDate);
                    loadOccupancyChart(startDate, endDate);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<TerrainPerformanceDto>> call, @NonNull Throwable t) {
                loadTerrainPerformanceChart(startDate, endDate);
                loadOccupancyChart(startDate, endDate);
            }
        });

        loadStatusDistributionChart(startDate, endDate);
    }

    private void loadMonthlyChart(int months) {
        Map<String, Integer> monthlyData = repository.getMonthlyReservations(managerId, months);
        List<BarEntry> entries = new ArrayList<>();

        int i = 0;
        for (Map.Entry<String, Integer> entry : monthlyData.entrySet()) {
            entries.add(new BarEntry(i, entry.getValue()));
            i++;
        }

        BarDataSet dataSet = new BarDataSet(entries, "Réservations");
        dataSet.setColor(Color.rgb(255, 107, 0));
        dataSet.setValueTextSize(11f);

        BarData data = new BarData(dataSet);
        chartMonthlyReservations.setData(data);
        chartMonthlyReservations.getDescription().setEnabled(false);
        chartMonthlyReservations.getAxisRight().setEnabled(false);
        chartMonthlyReservations.invalidate();
    }

    private void loadTerrainPerformanceChart(String startDate, String endDate) {
        List<MonitoringRepository.TerrainPerformance> perfs = repository.getTerrainPerformance(managerId, startDate, endDate);
        List<BarEntry> entries = new ArrayList<>();

        for (int i = 0; i < perfs.size(); i++) {
            entries.add(new BarEntry(i, perfs.get(i).bookingCount));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Réservations par terrain");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(11f);

        BarData data = new BarData(dataSet);
        chartTerrainPerformance.setData(data);
        chartTerrainPerformance.getDescription().setEnabled(false);
        chartTerrainPerformance.getAxisRight().setEnabled(false);
        chartTerrainPerformance.invalidate();
    }

    private void loadStatusDistributionChart(String startDate, String endDate) {
        Map<String, Integer> statusMap = repository.getStatusDistribution(managerId, startDate, endDate);
        List<PieEntry> entries = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : statusMap.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "Statuts");
        dataSet.setColors(ColorTemplate.COLORFUL_COLORS);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);

        PieData data = new PieData(dataSet);
        chartStatusDistribution.setData(data);
        chartStatusDistribution.getDescription().setEnabled(false);
        chartStatusDistribution.animateY(700);
        chartStatusDistribution.invalidate();
    }

    private void loadOccupancyChart(String startDate, String endDate) {
        List<MonitoringRepository.TerrainPerformance> perfs = repository.getTerrainPerformance(managerId, startDate, endDate);
        List<BarEntry> entries = new ArrayList<>();

        for (int i = 0; i < perfs.size(); i++) {
            float occ = Math.min((float) (perfs.get(i).bookingCount * 3.5), 95.0f);
            entries.add(new BarEntry(i, occ));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Taux (%)");
        dataSet.setColor(Color.rgb(13, 148, 136));
        dataSet.setValueTextSize(11f);

        BarData data = new BarData(dataSet);
        chartOccupancyPerformance.setData(data);
        chartOccupancyPerformance.getDescription().setEnabled(false);
        chartOccupancyPerformance.getAxisRight().setEnabled(false);
        chartOccupancyPerformance.invalidate();
    }
}

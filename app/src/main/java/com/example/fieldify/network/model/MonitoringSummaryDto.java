package com.example.fieldify.network.model;

import com.google.gson.annotations.SerializedName;

public class MonitoringSummaryDto {
    @SerializedName("totalReservations")
    private int totalReservations;

    @SerializedName("confirmedReservations")
    private int confirmedReservations;

    @SerializedName("pendingReservations")
    private int pendingReservations;

    @SerializedName("cancelledReservations")
    private int cancelledReservations;

    @SerializedName("estimatedRevenue")
    private double estimatedRevenue;

    @SerializedName("occupancyRate")
    private double occupancyRate;

    @SerializedName("activeTerrainsCount")
    private int activeTerrainsCount;

    @SerializedName("registeredPlayersCount")
    private int registeredPlayersCount;

    public MonitoringSummaryDto() {}

    public int getTotalReservations() { return totalReservations; }
    public int getConfirmedReservations() { return confirmedReservations; }
    public int getPendingReservations() { return pendingReservations; }
    public int getCancelledReservations() { return cancelledReservations; }
    public double getEstimatedRevenue() { return estimatedRevenue; }
    public double getOccupancyRate() { return occupancyRate; }
    public int getActiveTerrainsCount() { return activeTerrainsCount; }
    public int getRegisteredPlayersCount() { return registeredPlayersCount; }
}

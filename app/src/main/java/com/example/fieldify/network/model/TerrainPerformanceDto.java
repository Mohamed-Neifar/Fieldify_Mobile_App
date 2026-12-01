package com.example.fieldify.network.model;

import com.google.gson.annotations.SerializedName;

public class TerrainPerformanceDto {
    @SerializedName("terrainName")
    private String terrainName;

    @SerializedName("bookingCount")
    private int bookingCount;

    @SerializedName("revenue")
    private double revenue;

    @SerializedName("occupancyRate")
    private double occupancyRate;

    public TerrainPerformanceDto() {}

    public String getTerrainName() { return terrainName; }
    public int getBookingCount() { return bookingCount; }
    public double getRevenue() { return revenue; }
    public double getOccupancyRate() { return occupancyRate; }
}

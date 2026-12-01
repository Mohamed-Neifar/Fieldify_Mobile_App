package com.example.fieldify.network.model;

import com.google.gson.annotations.SerializedName;

public class SportsDistributionDto {
    @SerializedName("sportName")
    private String sportName;

    @SerializedName("count")
    private int count;

    public SportsDistributionDto() {}

    public String getSportName() { return sportName; }
    public int getCount() { return count; }
}

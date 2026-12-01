package com.example.fieldify.network.model;

import com.google.gson.annotations.SerializedName;

public class TrendDto {
    @SerializedName("label")
    private String label;

    @SerializedName("count")
    private int count;

    public TrendDto() {}

    public String getLabel() { return label; }
    public int getCount() { return count; }
}

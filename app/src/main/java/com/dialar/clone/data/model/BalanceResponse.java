package com.dialar.clone.data.model;

import com.google.gson.annotations.SerializedName;

public class BalanceResponse {
    @SerializedName("balance")
    public double balance;

    @SerializedName("currency")
    public String currency;

    @SerializedName("minutes_left")
    public int minutesLeft;

    @SerializedName("sip_id")
    public String sipId;

    @SerializedName("sip_password")
    public String sipPassword;

    @SerializedName("sip_domain")
    public String sipDomain;

    @SerializedName("sip_port")
    public int sipPort;
}

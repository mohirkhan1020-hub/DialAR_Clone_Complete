package com.dialar.clone.data.model;

import com.google.gson.annotations.SerializedName;

public class CallInitiateRequest {
    @SerializedName("destination")
    public String destination;

    @SerializedName("caller_id")
    public String callerId;

    public CallInitiateRequest(String destination, String callerId) {
        this.destination = destination;
        this.callerId = callerId;
    }
}

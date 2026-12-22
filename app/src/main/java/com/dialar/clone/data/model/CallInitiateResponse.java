package com.dialar.clone.data.model;

import com.google.gson.annotations.SerializedName;

public class CallInitiateResponse {
    @SerializedName("status")
    public String status;

    @SerializedName("call_id")
    public String callId;

    @SerializedName("message")
    public String message;
}

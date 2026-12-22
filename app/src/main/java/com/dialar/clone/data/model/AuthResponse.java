package com.dialar.clone.data.model;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("token")
    public String token;

    @SerializedName("access_token")
    public String accessToken;

    public String getEffectiveToken() {
        if (token != null && !token.isEmpty()) return token;
        if (accessToken != null && !accessToken.isEmpty()) return accessToken;
        return "";
    }
}

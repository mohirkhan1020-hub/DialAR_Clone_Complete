package com.dialar.clone.data.api;

import com.dialar.clone.data.model.AuthRequest;
import com.dialar.clone.data.model.AuthResponse;
import com.dialar.clone.data.model.BalanceResponse;
import com.dialar.clone.data.model.CallInitiateRequest;
import com.dialar.clone.data.model.CallInitiateResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface ApiService {
    @POST("login")
    Call<AuthResponse> login(@Body AuthRequest request);

    @GET("balance")
    Call<BalanceResponse> getBalance();

    @GET("me")
    Call<BalanceResponse> getMe();

    @POST("call/initiate")
    Call<CallInitiateResponse> initiateCall(@Body CallInitiateRequest request);
}

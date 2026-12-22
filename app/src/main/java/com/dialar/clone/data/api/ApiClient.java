package com.dialar.clone.data.api;

import com.dialar.clone.data.SettingsRepository;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static String cachedBaseUrl = null;
    private static ApiService cachedService = null;

    public static synchronized ApiService getService(SettingsRepository settings) {
        String baseUrl = settings.getApiBaseUrl();
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            baseUrl = "https://your-server.com/api/";
        }
        if (!baseUrl.endsWith("/")) {
            baseUrl += "/";
        }

        if (cachedService == null || !baseUrl.equals(cachedBaseUrl)) {
            cachedBaseUrl = baseUrl;

            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request original = chain.request();
                        Request.Builder builder = original.newBuilder()
                                .header("Accept", "application/json");
                        String token = settings.getApiToken();
                        if (token != null && !token.isEmpty()) {
                            builder.header("Authorization", "Bearer " + token);
                        }
                        return chain.proceed(builder.build());
                    })
                    .addInterceptor(logging)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            cachedService = retrofit.create(ApiService.class);
        }
        return cachedService;
    }

    public static synchronized void reset() {
        cachedBaseUrl = null;
        cachedService = null;
    }
}

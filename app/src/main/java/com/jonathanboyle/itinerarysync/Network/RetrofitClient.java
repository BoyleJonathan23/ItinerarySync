package com.jonathanboyle.itinerarysync.Network;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // 10.0.2.2 reaches localhost:8081 on your host PC from the Android Emulator
    private static final String BASE_URL = "http://127.0.0.1:8081/";
    private static volatile ItineraryApiService instance;

    private RetrofitClient() {
    }

    public static ItineraryApiService getInstance() {
        if (instance == null) {
            synchronized (RetrofitClient.class) {
                if (instance == null) {
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                    instance = retrofit.create(ItineraryApiService.class);
                }
            }
        }
        return instance;
    }
}

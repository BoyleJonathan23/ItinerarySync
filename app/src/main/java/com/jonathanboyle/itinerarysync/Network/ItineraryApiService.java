package com.jonathanboyle.itinerarysync.Network;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ItineraryApiService {

    // --- Vacations ---
    @GET("api/vacations")
    Call<List<VacationDto>> getAllVacations(@Query("search") String search);

    @GET("api/vacations/{id}")
    Call<VacationDto> getVacationById(@Path("id") long id);

    @POST("api/vacations")
    Call<VacationDto> createVacation(@Body VacationDto vacation);

    @PUT("api/vacations/{id}")
    Call<VacationDto> updateVacation(@Path("id") long id, @Body VacationDto vacation);

    @DELETE("api/vacations/{id}")
    Call<Void> deleteVacation(@Path("id") long id);

    // --- Excursions ---
    @GET("api/vacations/{vacationId}/excursions")
    Call<List<ExcursionDto>> getExcursionsByVacationId(@Path("vacationId") long vacationId);

    @POST("api/vacations/{vacationId}/excursions")
    Call<ExcursionDto> createExcursion(@Path("vacationId") long vacationId, @Body ExcursionDto excursion);

    @PUT("api/excursions/{id}")
    Call<ExcursionDto> updateExcursion(@Path("id") long id, @Body ExcursionDto excursion);

    @DELETE("api/excursions/{id}")
    Call<Void> deleteExcursion(@Path("id") long id);
}

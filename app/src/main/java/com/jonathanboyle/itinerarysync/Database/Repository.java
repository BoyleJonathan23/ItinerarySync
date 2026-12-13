package com.jonathanboyle.itinerarysync.Database;

import android.app.Application;
import android.util.Log;

import com.jonathanboyle.itinerarysync.DAO.ExcursionDAO;
import com.jonathanboyle.itinerarysync.DAO.VacationDAO;
import com.jonathanboyle.itinerarysync.Entities.Excursion;
import com.jonathanboyle.itinerarysync.Entities.Vacation;
import com.jonathanboyle.itinerarysync.Network.ExcursionDto;
import com.jonathanboyle.itinerarysync.Network.ItineraryApiService;
import com.jonathanboyle.itinerarysync.Network.ItineraryMapper;
import com.jonathanboyle.itinerarysync.Network.RetrofitClient;
import com.jonathanboyle.itinerarysync.Network.VacationDto;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class Repository {
    private static final String TAG = "ItinerarySyncRepo";

    private final ExcursionDAO excursionDAO;
    private final VacationDAO vacationDAO;
    private final ItineraryApiService apiService;

    private static final int NUMBER_OF_THREADS = 4;
    private static final ExecutorService databaseExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public Repository(Application application) {
        VacationDatabaseBuilder db = VacationDatabaseBuilder.getDatabase(application);
        excursionDAO = db.excursionDAO();
        vacationDAO = db.vacationDAO();
        apiService = RetrofitClient.getInstance();
    }

    public List<Vacation> getAllVacations() {
        try {
            return databaseExecutor.submit(vacationDAO::getAllVacations).get();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void insert(Vacation vacation) {
        try {
            databaseExecutor.submit(() ->
                    vacationDAO.insert(vacation)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 2. Sync to Spring Boot asynchronously on a background thread (never blocks UI)
        databaseExecutor.execute(() -> {
            try {
                VacationDto dto = ItineraryMapper.toDto(vacation);
                dto.setId(null); // Ensure POST creates a fresh row in PostgreSQL
                Response<VacationDto> response = apiService.createVacation(dto).execute();
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Synced new vacation to backend, server ID: " + response.body().getId());
                } else {
                    Log.w(TAG, "Backend createVacation failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during insert: " + e.getMessage());
            }
        });
    }

    public void update(Vacation vacation) {
        try {
            databaseExecutor.submit(() ->
                    vacationDAO.update(vacation)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        databaseExecutor.execute(() -> {
            try {
                VacationDto dto = ItineraryMapper.toDto(vacation);
                Response<VacationDto> response = apiService.updateVacation(vacation.getId(), dto).execute();
                if (response.isSuccessful()) {
                    Log.d(TAG, "Synced vacation update to backend: ID " + vacation.getId());
                } else {
                    Log.w(TAG, "Backend updateVacation failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during update: " + e.getMessage());
            }
        });
    }

    public void delete(Vacation vacation) {
        try {
            databaseExecutor.submit(() ->
                    vacationDAO.delete(vacation)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        databaseExecutor.execute(() -> {
            try {
                Response<Void> response = apiService.deleteVacation(vacation.getId()).execute();
                if (response.isSuccessful()) {
                    Log.d(TAG, "Deleted vacation from backend: ID " + vacation.getId());
                } else {
                    Log.w(TAG, "Backend deleteVacation failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during delete: " + e.getMessage());
            }
        });
    }

    public void insert(Excursion excursion) {
        try {
            databaseExecutor.submit(() ->
                    excursionDAO.insert(excursion)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        databaseExecutor.execute(() -> {
            try {
                ExcursionDto dto = ItineraryMapper.toDto(excursion);
                dto.setId(null);
                Response<ExcursionDto> response = apiService
                        .createExcursion(excursion.getVacationId(), dto)
                        .execute();
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Synced new excursion to backend, server ID: " + response.body().getId());
                } else {
                    Log.w(TAG, "Backend createExcursion failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during excursion insert: " + e.getMessage());
            }
        });
    }

    public void update(Excursion excursion) {
        try {
            databaseExecutor.submit(() ->
                    excursionDAO.update(excursion)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        databaseExecutor.execute(() -> {
            try {
                ExcursionDto dto = ItineraryMapper.toDto(excursion);
                Response<ExcursionDto> response = apiService
                        .updateExcursion(excursion.getId(), dto)
                        .execute();
                if (response.isSuccessful()) {
                    Log.d(TAG, "Synced excursion update to backend: ID" + excursion.getId());
                } else {
                    Log.w(TAG, "Backend updateExcursion failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during excursion update: " + e.getMessage());
            }
        });
    }

    public void delete(Excursion excursion) {
        try {
            databaseExecutor.submit(() ->
                    excursionDAO.delete(excursion)).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        databaseExecutor.execute(() -> {
            try {
                Response<Void> response = apiService
                        .deleteExcursion(excursion.getId())
                        .execute();
                if (response.isSuccessful()) {
                    Log.d(TAG, "Deleted excursion from backend: ID " + excursion.getId());
                } else {
                    Log.w(TAG, "Backend deleteExcursion failed: HTTP " + response.code());
                }
            } catch (Exception e) {
                Log.w(TAG, "Offline or server unreachable during excursion delete: " + e.getMessage());
            }
        });
    }

    public List<Excursion> getAssociatedExcursions(int vacationId) {
        try {
            return databaseExecutor.submit(() -> excursionDAO.getAssociatedExcursions(vacationId)).get();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Excursion> getAllExcursions() {
        try {
            return databaseExecutor.submit(excursionDAO::getAllExcursions).get();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void syncFromBackend(Runnable onComplete) {
        databaseExecutor.execute(() -> {
            try {
                Response<List<VacationDto>> response = apiService
                        .getAllVacations(null)
                        .execute();
                if (response.isSuccessful() && response.body() != null) {
                    for (VacationDto vDto : response.body()) {
                        Vacation vacationEntity = ItineraryMapper.toEntity(vDto);
                        vacationDAO.insert(vacationEntity);

                        if (vDto.getId() != null) {
                            Response<List<ExcursionDto>> excResponse = apiService
                                    .getExcursionsByVacationId(vDto.getId())
                                    .execute();
                            if (excResponse.isSuccessful() && excResponse.body() != null) {
                                for (ExcursionDto eDto : excResponse.body()) {
                                    Excursion excEntity = ItineraryMapper.toEntity(eDto, vDto.getId().intValue());
                                    excursionDAO.insert(excEntity);
                                }
                            }
                        }
                    }
                    Log.d(TAG, "Pulled " + response.body().size() + " vacations from backend.");
                }
            } catch (Exception e) {
                Log.w(TAG, "Pull sync skipped (offline): " + e.getMessage());
            } finally {
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }
}


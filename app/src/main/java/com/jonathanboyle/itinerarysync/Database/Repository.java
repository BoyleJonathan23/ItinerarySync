package com.jonathanboyle.itinerarysync.Database;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.LiveData;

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
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Response;

public class Repository {
    private static final String TAG = "ItinerarySyncRepo";

    private final ExcursionDAO excursionDAO;
    private final VacationDAO vacationDAO;
    private final ItineraryApiService apiService;

    private static final AtomicBoolean isSyncing = new AtomicBoolean(false);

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
            databaseExecutor.submit(() -> {
                vacation.setSynced(false);
                long localRowId = vacationDAO.insert(vacation);
                vacation.setId((int) localRowId);
                Log.d(TAG, "Local insert complete: localRowId=" + localRowId + ", vacation.getId()=" + vacation.getId());
                return null;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }
        syncFromBackend(null);
    }

    public void update(Vacation vacation) {
        try {
            databaseExecutor.submit(() -> {
                Vacation existing = vacationDAO.getVacationByIdSync(vacation.getId());
                boolean synced = (existing != null && existing.isSynced());
                vacation.setSynced(synced);
                vacation.setDirty(synced);
                vacationDAO.update(vacation);
                return null;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        syncFromBackend(null);
    }


    public void delete(Vacation vacation) {
        boolean wasSynced = false;
        try {
            wasSynced = databaseExecutor.submit(() -> {
                Vacation existing = vacationDAO.getVacationByIdSync(vacation.getId());
                boolean synced = (existing != null && existing.isSynced());
                if (!synced) {
                    vacationDAO.delete(vacation);
                } else {
                    vacation.setSynced(true);
                    vacation.setPendingDelete(true);
                    vacationDAO.update(vacation);
                }
                return synced;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (wasSynced) {
            syncFromBackend(null);
        }
    }

    public void insert(Excursion excursion) {
        try {
            databaseExecutor.submit(() -> {
                excursion.setSynced(false);
                long localRowId = excursionDAO.insert(excursion);
                excursion.setId((int) localRowId);
                Log.d(TAG, "Local excursion insert complete: localRowId=" + localRowId + ", excursion.getId()=" + excursion.getId());
                return null;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }
        syncFromBackend(null);
    }

    public void update(Excursion excursion) {
        try {
            databaseExecutor.submit(() -> {
                Excursion existing = excursionDAO.getExcursionByIdSync(excursion.getId());
                boolean synced = (existing != null && existing.isSynced());
                excursion.setSynced(synced);
                excursion.setDirty(synced);
                excursionDAO.update(excursion);
                return null;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        syncFromBackend(null);
    }

    public void delete(Excursion excursion) {
        boolean wasSynced = false;
        try {
            wasSynced = databaseExecutor.submit(() -> {
                Excursion existing = excursionDAO.getExcursionByIdSync(excursion.getId());
                boolean synced = (existing != null && existing.isSynced());
                if (!synced) {
                    excursionDAO.delete(excursion);
                } else {
                    excursion.setSynced(true);
                    excursion.setPendingDelete(true);
                    excursionDAO.update(excursion);
                }
                return synced;
            }).get();
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (wasSynced) {
            syncFromBackend(null);
        }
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
        if (!isSyncing.compareAndSet(false, true)) {
            Log.d(TAG, "Sync already in progress, skipping duplicate trigger.");
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        databaseExecutor.execute(() -> {
            try {
                // PHASE 0A: Push pending offline deletes (excursions first, then vacations)
                for (Excursion pendingDelExc : excursionDAO.getPendingDeleteExcursions()) {
                    Response<Void> res = apiService.deleteExcursion(pendingDelExc.getId()).execute();
                    if (res.isSuccessful() || res.code() == 404) {
                        excursionDAO.delete(pendingDelExc);
                        Log.d(TAG, "Synced pending excursion delete ID: " + pendingDelExc.getId());
                    } else {
                        Log.w(TAG, "Phase 0A excursion delete failed: HTTP " + res.code());
                    }
                }
                for (Vacation pendingDelVac : vacationDAO.getPendingDeleteVacations()) {
                    Response<Void> res = apiService.deleteVacation(pendingDelVac.getId()).execute();
                    if (res.isSuccessful() || res.code() == 404) {
                        vacationDAO.delete(pendingDelVac);
                        Log.d(TAG, "Synced pending vacation delete ID: " + pendingDelVac.getId());
                    } else {
                        Log.w(TAG, "Phase 0A vacation delete failed: HTTP " + res.code());
                    }
                }

                //Phase 0B: Push pending offline updates (PUT)
                for (Vacation dirtyVac : vacationDAO.getDirtyVacations()) {
                    VacationDto dto = ItineraryMapper.toDto(dirtyVac);
                    Response<VacationDto> res = apiService.updateVacation(dirtyVac.getId(), dto).execute();
                    if (res.isSuccessful()) {
                        dirtyVac.setDirty(false);
                        vacationDAO.update(dirtyVac);
                        Log.d(TAG, "Synced dirty vacation update ID: " + dirtyVac.getId());
                    } else {
                        Log.w(TAG, "Phase 0B vacation update failed: HTTP " + res.code());
                    }
                }
                for (Excursion dirtyExc : excursionDAO.getDirtyExcursions()) {
                    ExcursionDto dto = ItineraryMapper.toDto(dirtyExc);
                    Response<ExcursionDto> res = apiService.updateExcursion(dirtyExc.getId(), dto).execute();
                    if (res.isSuccessful()) {
                        dirtyExc.setDirty(false);
                        excursionDAO.update(dirtyExc);
                        Log.d(TAG, "Synced dirty excursion update ID: " + dirtyExc.getId());
                    } else {
                        Log.w(TAG, "Phase 0B excursion update failed: HTTP " + res.code());
                    }
                }

                // PHASE 1: Push offline vacations first
                List<Vacation> unsyncedVacations = vacationDAO.getUnsyncedVacations();
                for (Vacation localVacation : unsyncedVacations) {
                    VacationDto dto = ItineraryMapper.toDto(localVacation);
                    dto.setId(null);
                    Response<VacationDto> res = apiService.createVacation(dto).execute();
                    if (res.isSuccessful() && res.body() != null && res.body().getId() != null) {
                        int serverId = res.body().getId().intValue();
                        int oldLocalId = localVacation.getId();

                        if (oldLocalId != serverId) {
                            vacationDAO.delete(localVacation);
                            excursionDAO.updateVacationIdForExcursions(oldLocalId, serverId);
                        }
                        localVacation.setId(serverId);
                        localVacation.setSynced(true);
                        vacationDAO.insert(localVacation);
                        Log.d(TAG, "Pushed offline vacation " + oldLocalId + " -> server ID " + serverId);

                    }
                }

                // PHASE 2: Push offline excursions second (now pointing to real server vacationIds)
                List<Excursion> unsyncedExcursions = excursionDAO.getUnsyncedExcursions();
                for (Excursion localExcursion : unsyncedExcursions) {
                    ExcursionDto dto = ItineraryMapper.toDto(localExcursion);
                    dto.setId(null);
                    Response<ExcursionDto> res = apiService
                            .createExcursion(localExcursion.getVacationId(), dto)
                            .execute();
                    if (res.isSuccessful() && res.body() != null && res.body().getId() != null) {
                        int serverId = res.body().getId().intValue();
                        int oldLocalId = localExcursion.getId();

                        if (oldLocalId != serverId) {
                            excursionDAO.delete(localExcursion);
                        }
                        localExcursion.setId(serverId);
                        localExcursion.setSynced(true);
                        excursionDAO.insert(localExcursion);
                        Log.d(TAG, "Pushed offline excursion " + oldLocalId + " -> server ID " + serverId);
                    }
                }

                // PHASE 3: Pull latest state from PostgreSQL
                Response<List<VacationDto>> pullResponse = apiService.getAllVacations(null).execute();
                if (pullResponse.isSuccessful() && pullResponse.body() != null) {
                    List<Integer> activeVacationIds = new ArrayList<>();
                    List<Integer> activeExcursionIds = new ArrayList<>();

                    for (VacationDto vDto : pullResponse.body()) {
                        if (vDto.getId() == null) {
                            continue;
                        }
                        int remoteVacationId = vDto.getId().intValue();
                        activeVacationIds.add(remoteVacationId);

                        //1. Insert/update parent vacation unless local copy has unpushed edit or delete
                        Vacation existingLocalVac = vacationDAO.getVacationByIdSync(remoteVacationId);
                        if (existingLocalVac == null || (!existingLocalVac.isPendingDelete() && !existingLocalVac.isDirty())) {
                            Vacation remoteVacation = ItineraryMapper.toEntity(vDto);
                            remoteVacation.setSynced(true);
                            remoteVacation.setDirty(false);
                            remoteVacation.setPendingDelete(false);
                            vacationDAO.insert(remoteVacation);
                        } else {
                            Log.d(TAG, "Skipping overwrite for local dirty/pendingDelete vacation ID: " + remoteVacationId);
                        }

                        // 2. Pull excursions for this vacation
                        Response<List<ExcursionDto>> excResponse = apiService
                                .getExcursionsByVacationId(remoteVacationId)
                                .execute();
                        if (excResponse.isSuccessful() && excResponse.body() != null) {
                            for (ExcursionDto eDto : excResponse.body()) {
                                if (eDto.getId() == null) {
                                    continue;
                                }
                                int remoteExcId = eDto.getId().intValue();
                                activeExcursionIds.add(remoteExcId);

                                Excursion existingLocalExc = excursionDAO.getExcursionByIdSync(remoteExcId);
                                if (existingLocalExc != null && (existingLocalExc.isPendingDelete() || existingLocalExc.isDirty())) {
                                    Log.d(TAG, "Skipping overwrite for local dirty/pendingDelete excursion ID: " + remoteExcId);
                                    continue;
                                }

                                Excursion remoteExcursion = ItineraryMapper.toEntity(eDto, remoteVacationId);
                                remoteExcursion.setSynced(true);
                                remoteExcursion.setDirty(false);
                                remoteExcursion.setPendingDelete(false);
                                excursionDAO.insert(remoteExcursion);
                            }
                        } else {
                            Log.w(TAG, "Failed to pull excursions for vacation ID " + remoteVacationId + ": HTTP " + excResponse.code());
                        }
                    }

                    // 3. Prune stale synced rows that were deleted on the server
                    if (activeVacationIds.isEmpty()) {
                        vacationDAO.deleteAllSyncedVacations();
                    } else {
                        vacationDAO.deleteSyncedVacationsNotIn(activeVacationIds);
                    }

                    if (activeExcursionIds.isEmpty()) {
                        excursionDAO.deleteAllSyncedExcursions();
                    } else {
                        excursionDAO.deleteSyncedExcursionsNotIn(activeExcursionIds);
                    }
                    Log.d(TAG, "Pulled " + activeVacationIds.size() + " vacations and " + activeExcursionIds.size() + " excursions from backend.");
                }
            } catch (Exception e) {
                Log.w(TAG, "Backend sync skipped (offline or unreachable): " + e.getMessage());
            } finally {
                isSyncing.set(false);
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public LiveData<List<Vacation>> getAllVacationsLive() {
        return vacationDAO.getAllVacationsLive();
    }

    public LiveData<List<Excursion>> getAssociatedExcursionsLive(int vacationId) {
        return excursionDAO.getAssociatedExcursionsLive(vacationId);
    }
}


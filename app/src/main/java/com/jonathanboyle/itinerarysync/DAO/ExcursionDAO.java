package com.jonathanboyle.itinerarysync.DAO;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.jonathanboyle.itinerarysync.Entities.Excursion;

import java.util.List;

@Dao
public interface ExcursionDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Excursion excursion);

    @Update
    void update(Excursion excursion);

    @Delete
    void delete(Excursion excursion);

    @Query("SELECT * FROM excursions WHERE vacationId = :vacationId AND isPendingDelete = 0 ORDER BY id ASC")
    List<Excursion> getAssociatedExcursions(int vacationId);

    @Query("SELECT * FROM excursions WHERE isPendingDelete = 0 ORDER BY id ASC")
    List<Excursion> getAllExcursions();

    @Query("SELECT * FROM excursions WHERE vacationId = :vacationId AND isPendingDelete = 0 ORDER BY id ASC")
    LiveData<List<Excursion>> getAssociatedExcursionsLive(int vacationId);

    // --- Cloud Sync Queries ---
    @Query("SELECT * FROM excursions WHERE isSynced = 0")
    List<Excursion> getUnsyncedExcursions();

    @Query("UPDATE excursions SET vacationId = :newVacationId WHERE vacationId = :oldVacationId")
    void updateVacationIdForExcursions(int oldVacationId, int newVacationId);

    @Query("SELECT * FROM excursions WHERE isPendingDelete = 1")
    List<Excursion> getPendingDeleteExcursions();

    @Query("SELECT * FROM excursions WHERE isSynced = 1 AND isDirty = 1 AND isPendingDelete = 0")
    List<Excursion> getDirtyExcursions();

    @Query("DELETE FROM excursions WHERE vacationId = :vacationId")
    void deleteExcursionsByVacationId(int vacationId);

    @Query("SELECT * FROM excursions WHERE id = :id LIMIT 1")
    Excursion getExcursionByIdSync(int id);

    @Query("DELETE FROM excursions WHERE isSynced = 1 AND isDirty = 0 AND isPendingDelete = 0 AND id NOT IN (:activeExcursionIds)")
    void deleteSyncedExcursionsNotIn(List<Integer> activeExcursionIds);

    @Query("DELETE FROM excursions WHERE isSynced = 1 AND isDirty = 0 AND isPendingDelete = 0")
    void deleteAllSyncedExcursions();
}

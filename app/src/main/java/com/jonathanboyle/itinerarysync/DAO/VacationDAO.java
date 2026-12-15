package com.jonathanboyle.itinerarysync.DAO;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.jonathanboyle.itinerarysync.Entities.Vacation;

import java.util.List;

@Dao
public interface VacationDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Vacation vacation);

    @Update
    void update(Vacation vacation);

    @Delete
    void delete(Vacation vacation);

    @Query("SELECT * FROM vacations ORDER BY id ASC")
    List<Vacation> getAllVacations();

    @Query("SELECT * FROM vacations WHERE isPendingDelete = 0 ORDER BY id ASC")
    LiveData<List<Vacation>> getAllVacationsLive();

    // --- Cloud Sync Queries ---
    @Query("SELECT * FROM vacations WHERE isSynced = 0")
    List<Vacation> getUnsyncedVacations();

    @Query("DELETE FROM vacations WHERE isSynced = 1 AND id NOT IN (:activeIds)")
    void deleteSyncedVacationsNotIn(List<Integer> activeIds);

    @Query("DELETE FROM vacations WHERE isSynced = 1")
    void deleteAllSyncedVacations();

    @Query("SELECT * FROM vacations WHERE isPendingDelete = 1")
    List<Vacation> getPendingDeleteVacations();

    @Query("SELECT * FROM vacations WHERE isSynced = 1 AND isDirty = 1 AND isPendingDelete = 0")
    List<Vacation> getDirtyVacations();

    @Query("SELECT * FROM vacations WHERE id = :id LIMIT 1")
    Vacation getVacationByIdSync(int id);
}

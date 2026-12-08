package com.dosemate.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DoseLogDao {

    /** Inserts, or replaces the existing log for the same medicine + time. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(DoseLog log);

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId AND scheduledTime = :time LIMIT 1")
    DoseLog find(long medicineId, long time);

    @Query("DELETE FROM dose_logs WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM dose_logs WHERE userId = :userId AND scheduledTime BETWEEN :from AND :to")
    LiveData<List<DoseLog>> observeBetween(long userId, long from, long to);

    @Query("SELECT * FROM dose_logs WHERE userId = :userId ORDER BY scheduledTime DESC LIMIT :limit")
    LiveData<List<DoseLog>> observeRecent(long userId, int limit);

    @Query("DELETE FROM dose_logs WHERE userId = :userId")
    void deleteAllForUser(long userId);
}

package com.dosemate.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface MedicineDao {

    @Insert
    long insert(Medicine medicine);

    @Update
    void update(Medicine medicine);

    @Delete
    void delete(Medicine medicine);

    @Query("SELECT * FROM medicines WHERE userId = :userId ORDER BY active DESC, name COLLATE NOCASE")
    LiveData<List<Medicine>> observeAll(long userId);

    @Query("SELECT * FROM medicines WHERE userId = :userId")
    List<Medicine> getAll(long userId);

    @Query("SELECT * FROM medicines WHERE id = :id")
    Medicine getById(long id);

    @Query("UPDATE medicines SET stock = :stock WHERE id = :id")
    void updateStock(long id, int stock);

    @Query("DELETE FROM medicines WHERE userId = :userId")
    void deleteAllForUser(long userId);
}

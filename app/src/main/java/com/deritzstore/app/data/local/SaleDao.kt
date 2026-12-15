package com.deritzstore.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY id DESC")
    fun list(): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    fun find(id: Long): SaleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(entity: SaleEntity): Long

    @Update
    fun update(entity: SaleEntity): Int

    @Query("DELETE FROM sales WHERE id = :id")
    fun delete(id: Long): Int
}

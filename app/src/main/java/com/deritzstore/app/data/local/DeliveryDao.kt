package com.deritzstore.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface DeliveryDao {
    @Query("SELECT * FROM deliveries ORDER BY id DESC")
    fun list(): List<DeliveryEntity>

    @Query("SELECT * FROM deliveries WHERE id = :id LIMIT 1")
    fun find(id: Long): DeliveryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(entity: DeliveryEntity): Long

    @Update
    fun update(entity: DeliveryEntity): Int

    @Query("DELETE FROM deliveries WHERE id = :id")
    fun delete(id: Long): Int
}

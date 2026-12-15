package com.deritzstore.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY id DESC")
    fun list(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    fun find(id: Long): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(entity: PaymentEntity): Long

    @Update
    fun update(entity: PaymentEntity): Int

    @Query("DELETE FROM payments WHERE id = :id")
    fun delete(id: Long): Int
}

package com.deritzstore.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun list(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    fun find(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(entity: ProductEntity): Long

    @Update
    fun update(entity: ProductEntity): Int

    @Query("DELETE FROM products WHERE id = :id")
    fun delete(id: Long): Int
}

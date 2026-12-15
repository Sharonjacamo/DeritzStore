package com.deritzstore.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY id DESC")
    fun list(): List<ClientEntity>

    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    fun find(id: Long): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insert(entity: ClientEntity): Long

    @Update
    fun update(entity: ClientEntity): Int

    @Query("DELETE FROM clients WHERE id = :id")
    fun delete(id: Long): Int
}

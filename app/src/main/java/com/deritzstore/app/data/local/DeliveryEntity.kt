package com.deritzstore.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deliveries")
data class DeliveryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "sale_id") val sale_id: String = "",
    @ColumnInfo(name = "address") val address: String = "",
    @ColumnInfo(name = "latitude") val latitude: String = "",
    @ColumnInfo(name = "longitude") val longitude: String = "",
    @ColumnInfo(name = "status") val status: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "client_id") val client_id: String = "",
    @ColumnInfo(name = "scheduled_date") val scheduled_date: String = "",
    @ColumnInfo(name = "delivered_date") val delivered_date: String = ""
)

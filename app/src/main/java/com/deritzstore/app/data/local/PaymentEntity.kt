package com.deritzstore.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "sale_id") val sale_id: String = "",
    @ColumnInfo(name = "amount") val amount: String = "",
    @ColumnInfo(name = "method") val method: String = "",
    @ColumnInfo(name = "payment_date") val payment_date: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "payment_type") val payment_type: String = "",
    @ColumnInfo(name = "receipt_uri") val receipt_uri: String = ""
)

package com.deritzstore.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "client_id") val client_id: String = "",
    @ColumnInfo(name = "product_id") val product_id: String = "",
    @ColumnInfo(name = "quantity") val quantity: String = "",
    @ColumnInfo(name = "unit_price") val unit_price: String = "",
    @ColumnInfo(name = "total") val total: String = "",
    @ColumnInfo(name = "payment_type") val payment_type: String = "",
    @ColumnInfo(name = "first_payment") val first_payment: String = "",
    @ColumnInfo(name = "remaining_balance") val remaining_balance: String = "",
    @ColumnInfo(name = "sale_date") val sale_date: String = "",
    @ColumnInfo(name = "delivery_date") val delivery_date: String = "",
    @ColumnInfo(name = "due_date") val due_date: String = "",
    @ColumnInfo(name = "status") val status: String = "",
    @ColumnInfo(name = "is_delivered") val is_delivered: String = "",
    @ColumnInfo(name = "notes") val notes: String = ""
)

package com.deritzstore.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "name") val name: String = "",
    @ColumnInfo(name = "brand") val brand: String = "",
    @ColumnInfo(name = "size") val size: String = "",
    @ColumnInfo(name = "color") val color: String = "",
    @ColumnInfo(name = "retail_price") val retail_price: String = "",
    @ColumnInfo(name = "wholesale_price") val wholesale_price: String = "",
    @ColumnInfo(name = "stock") val stock: String = "",
    @ColumnInfo(name = "description") val description: String = "",
    @ColumnInfo(name = "image_uri") val image_uri: String = "",
    @ColumnInfo(name = "is_available") val is_available: String = ""
)

package com.deritzstore.app.task6

import android.content.Context
import com.deritzstore.app.data.local.RoomStoreGateway

/** Preserves the existing Task 6 form API while persisting with Room. */
class StoreDbHelper(context: Context) {
    private val gateway = RoomStoreGateway(context)
    companion object { val tables = RoomStoreGateway.columns }
    fun list(table: String, query: String = "") = gateway.list(table, query)
    fun find(table: String, id: Long) = gateway.find(table, id)
    fun save(table: String, id: Long?, values: Map<String, String>) = gateway.save(table, id, values)
    fun delete(table: String, id: Long) = gateway.delete(table, id)
    fun count(table: String) = gateway.count(table)
    fun totalPayments(id: Long) = gateway.totalPayments(id)
    fun saveSale(id: Long?, values: Map<String, String>) = gateway.saveSale(id, values)
    fun deleteSale(id: Long) = gateway.deleteSale(id)
}

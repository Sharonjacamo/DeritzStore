package com.deritzstore.app.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** Room-backed data access. Blocking calls are dispatched to IO for compatibility with Task 5 Activities. */
class RoomStoreGateway(context: Context) {
    private val db = AppDatabase.getInstance(context)

    companion object {
        val columns: Map<String, List<String>> = mapOf("clients" to listOf("full_name", "phone", "email", "address", "notes", "is_active", "latitude", "longitude"), "products" to listOf("name", "brand", "size", "color", "retail_price", "wholesale_price", "stock", "description", "image_uri", "is_available"), "sales" to listOf("client_id", "product_id", "quantity", "unit_price", "total", "payment_type", "first_payment", "remaining_balance", "sale_date", "delivery_date", "due_date", "status", "is_delivered", "notes"), "payments" to listOf("sale_id", "amount", "method", "payment_date", "notes", "payment_type", "receipt_uri"), "deliveries" to listOf("sale_id", "address", "latitude", "longitude", "status", "notes", "client_id", "scheduled_date", "delivered_date"))
    }

    private val databaseThread = ThreadLocal<Boolean>()
    private fun <T> io(action: () -> T): T {
        if (databaseThread.get() == true) return action()
        return runBlocking(Dispatchers.IO) {
            databaseThread.set(true)
            try { action() } finally { databaseThread.remove() }
        }
    }
    private fun validate(table: String) = require(columns.containsKey(table)) { "Unknown table" }
    private fun row(id: Long, values: List<Pair<String, String>>): Map<String, String> =
        mapOf("id" to id.toString()) + values.toMap()

    fun list(table: String, query: String = ""): List<Map<String, String>> = io {
        validate(table)
        val records = when (table) {
            "clients" -> db.clientDao().list().map { e -> row(e.id, listOf("full_name" to e.full_name, "phone" to e.phone, "email" to e.email, "address" to e.address, "notes" to e.notes, "is_active" to e.is_active, "latitude" to e.latitude, "longitude" to e.longitude)) }
            "products" -> db.productDao().list().map { e -> row(e.id, listOf("name" to e.name, "brand" to e.brand, "size" to e.size, "color" to e.color, "retail_price" to e.retail_price, "wholesale_price" to e.wholesale_price, "stock" to e.stock, "description" to e.description, "image_uri" to e.image_uri, "is_available" to e.is_available)) }
            "sales" -> db.saleDao().list().map { e -> row(e.id, listOf("client_id" to e.client_id, "product_id" to e.product_id, "quantity" to e.quantity, "unit_price" to e.unit_price, "total" to e.total, "payment_type" to e.payment_type, "first_payment" to e.first_payment, "remaining_balance" to e.remaining_balance, "sale_date" to e.sale_date, "delivery_date" to e.delivery_date, "due_date" to e.due_date, "status" to e.status, "is_delivered" to e.is_delivered, "notes" to e.notes)) }
            "payments" -> db.paymentDao().list().map { e -> row(e.id, listOf("sale_id" to e.sale_id, "amount" to e.amount, "method" to e.method, "payment_date" to e.payment_date, "notes" to e.notes, "payment_type" to e.payment_type, "receipt_uri" to e.receipt_uri)) }
            "deliveries" -> db.deliveryDao().list().map { e -> row(e.id, listOf("sale_id" to e.sale_id, "address" to e.address, "latitude" to e.latitude, "longitude" to e.longitude, "status" to e.status, "notes" to e.notes, "client_id" to e.client_id, "scheduled_date" to e.scheduled_date, "delivered_date" to e.delivered_date)) }
            else -> emptyList()
        }
        if (query.isBlank()) records else records.filter { it.values.any { v -> v.contains(query, true) } }
    }

    fun find(table: String, id: Long): Map<String, String>? = list(table).firstOrNull { it["id"] == id.toString() }

    fun save(table: String, id: Long?, values: Map<String, String>): Long = io {
        validate(table)
        require(values.keys.all { it in columns.getValue(table) }) { "Unexpected field" }
        require(id == null || find(table, id) != null) { "Record not found" }
        val existing = if (id == null) emptyMap() else find(table, id) ?: emptyMap()
        val merged = existing + values
        val recordId = id ?: 0L
        when (table) {
            "clients" -> {
                val entity = ClientEntity(id = recordId,
                full_name = merged["full_name"].orEmpty(),
                phone = merged["phone"].orEmpty(),
                email = merged["email"].orEmpty(),
                address = merged["address"].orEmpty(),
                notes = merged["notes"].orEmpty(),
                is_active = merged["is_active"].orEmpty(),
                latitude = merged["latitude"].orEmpty(),
                longitude = merged["longitude"].orEmpty())
                if (id == null) db.clientDao().insert(entity) else {
                    require(db.clientDao().update(entity) == 1)
                    id
                }
            }
            "products" -> {
                val entity = ProductEntity(id = recordId,
                name = merged["name"].orEmpty(),
                brand = merged["brand"].orEmpty(),
                size = merged["size"].orEmpty(),
                color = merged["color"].orEmpty(),
                retail_price = merged["retail_price"].orEmpty(),
                wholesale_price = merged["wholesale_price"].orEmpty(),
                stock = merged["stock"].orEmpty(),
                description = merged["description"].orEmpty(),
                image_uri = merged["image_uri"].orEmpty(),
                is_available = merged["is_available"].orEmpty())
                if (id == null) db.productDao().insert(entity) else {
                    require(db.productDao().update(entity) == 1)
                    id
                }
            }
            "sales" -> {
                val entity = SaleEntity(id = recordId,
                client_id = merged["client_id"].orEmpty(),
                product_id = merged["product_id"].orEmpty(),
                quantity = merged["quantity"].orEmpty(),
                unit_price = merged["unit_price"].orEmpty(),
                total = merged["total"].orEmpty(),
                payment_type = merged["payment_type"].orEmpty(),
                first_payment = merged["first_payment"].orEmpty(),
                remaining_balance = merged["remaining_balance"].orEmpty(),
                sale_date = merged["sale_date"].orEmpty(),
                delivery_date = merged["delivery_date"].orEmpty(),
                due_date = merged["due_date"].orEmpty(),
                status = merged["status"].orEmpty(),
                is_delivered = merged["is_delivered"].orEmpty(),
                notes = merged["notes"].orEmpty())
                if (id == null) db.saleDao().insert(entity) else {
                    require(db.saleDao().update(entity) == 1)
                    id
                }
            }
            "payments" -> {
                val entity = PaymentEntity(id = recordId,
                sale_id = merged["sale_id"].orEmpty(),
                amount = merged["amount"].orEmpty(),
                method = merged["method"].orEmpty(),
                payment_date = merged["payment_date"].orEmpty(),
                notes = merged["notes"].orEmpty(),
                payment_type = merged["payment_type"].orEmpty(),
                receipt_uri = merged["receipt_uri"].orEmpty())
                if (id == null) db.paymentDao().insert(entity) else {
                    require(db.paymentDao().update(entity) == 1)
                    id
                }
            }
            "deliveries" -> {
                val entity = DeliveryEntity(id = recordId,
                sale_id = merged["sale_id"].orEmpty(),
                address = merged["address"].orEmpty(),
                latitude = merged["latitude"].orEmpty(),
                longitude = merged["longitude"].orEmpty(),
                status = merged["status"].orEmpty(),
                notes = merged["notes"].orEmpty(),
                client_id = merged["client_id"].orEmpty(),
                scheduled_date = merged["scheduled_date"].orEmpty(),
                delivered_date = merged["delivered_date"].orEmpty())
                if (id == null) db.deliveryDao().insert(entity) else {
                    require(db.deliveryDao().update(entity) == 1)
                    id
                }
            }
            else -> error("Unknown table")
        }
    }

    fun delete(table: String, id: Long): Boolean = io {
        validate(table)
        when (table) {
            "clients" -> db.clientDao().delete(id) == 1
            "products" -> db.productDao().delete(id) == 1
            "sales" -> db.saleDao().delete(id) == 1
            "payments" -> db.paymentDao().delete(id) == 1
            "deliveries" -> db.deliveryDao().delete(id) == 1
            else -> false
        }
    }

    fun count(table: String): Int = list(table).size
    fun totalPayments(saleId: Long): Double = list("payments")
        .filter { it["sale_id"] == saleId.toString() }
        .sumOf { it["amount"]?.toDoubleOrNull() ?: 0.0 }

    /** Keep inventory changes and sale writes in a single database transaction. */
    fun saveSale(id: Long?, values: Map<String, String>): Long = io {
        var result = 0L
        db.runInTransaction {
            val productId = values.getValue("product_id").toLong()
            val quantity = values.getValue("quantity").toInt()
            require(quantity > 0)
            val product = find("products", productId) ?: error("Product not found")
            val original = id?.let { find("sales", it) }
            val originalProductId = original?.get("product_id")?.toLongOrNull()
            val originalQuantity = original?.get("quantity")?.toIntOrNull() ?: 0
            val available = (product["stock"]?.toIntOrNull() ?: 0) +
                if (originalProductId == productId) originalQuantity else 0
            require(available >= quantity) { "Insufficient stock: $available" }
            if (originalProductId != null && originalProductId != productId) {
                changeStock(originalProductId, originalQuantity)
            }
            changeStock(productId, if (originalProductId == productId) originalQuantity - quantity else -quantity)
            result = save("sales", id, values)
        }
        result
    }

    fun deleteSale(id: Long) = io {
        db.runInTransaction {
            val sale = find("sales", id) ?: return@runInTransaction
            list("payments").filter { it["sale_id"] == id.toString() }
                .forEach { delete("payments", it.getValue("id").toLong()) }
            list("deliveries").filter { it["sale_id"] == id.toString() }
                .forEach { delete("deliveries", it.getValue("id").toLong()) }
            changeStock(sale.getValue("product_id").toLong(), sale.getValue("quantity").toInt())
            delete("sales", id)
        }
    }

    private fun changeStock(productId: Long, amount: Int) {
        val product = find("products", productId) ?: error("Product not found")
        val stock = product.getValue("stock").toInt() + amount
        require(stock >= 0) { "Insufficient stock" }
        save("products", productId, mapOf("stock" to stock.toString()))
    }
}

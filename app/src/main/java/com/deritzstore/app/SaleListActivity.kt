package com.deritzstore.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.task6.StoreDbHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SaleListActivity : AppCompatActivity() {
    private lateinit var db: StoreDbHelper
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private var filter = "ALL"
    private val today get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sale_list)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        db = StoreDbHelper(applicationContext)
        list = findViewById(R.id.saleListContainer)
        search = findViewById(R.id.etSearchSale)
        findViewById<Button>(R.id.btnNewSale).setOnClickListener { startActivity(Intent(this, SaleActivity::class.java)) }
        mapOf(R.id.btnAllSales to "ALL", R.id.btnPendingSales to "PENDING",
            R.id.btnPaidSales to "PAID", R.id.btnOverdueSales to "OVERDUE",
            R.id.btnWholesaleSales to "WHOLESALE").forEach { (id, selection) ->
            findViewById<Button>(id).setOnClickListener { filter = selection; showSales() }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { showSales() }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    override fun onResume() { super.onResume(); if (::list.isInitialized) showSales() }

    private fun showSales() {
        list.removeAllViews()
        val query = search.text.toString().trim()
        val clients = db.list("clients").associateBy { it["id"] }
        val products = db.list("products").associateBy { it["id"] }
        val rows = db.list("sales").filter { sale ->
            val remaining = balance(sale)
            val creditPending = sale["payment_type"] == "CREDIT" && remaining > 0.00001
            val matchesFilter = when (filter) {
                "PENDING" -> creditPending
                "PAID" -> !creditPending
                "OVERDUE" -> creditPending && !sale["due_date"].isNullOrBlank() && sale["due_date"]!! < today
                "WHOLESALE" -> (sale["quantity"]?.toIntOrNull() ?: 0) >= 4
                else -> true
            }
            val clientName = clients[sale["client_id"]]?.get("full_name").orEmpty()
            val productName = products[sale["product_id"]]?.get("name").orEmpty()
            matchesFilter && (query.isBlank() || listOf(sale["id"], clientName, productName,
                sale["payment_type"]).any { it.orEmpty().contains(query, ignoreCase = true) })
        }
        if (rows.isEmpty()) {
            list.addView(TextView(this).apply { text = "No sales found"; textSize = 17f; setPadding(12, 20, 12, 20) })
        }
        rows.forEach { sale ->
            val id = sale.getValue("id").toLong()
            val name = clients[sale["client_id"]]?.get("full_name") ?: "Client #${sale["client_id"]}"
            val productName = products[sale["product_id"]]?.get("name") ?: "Product #${sale["product_id"]}"
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 18, 12, 22)
                setBackgroundResource(android.R.drawable.dialog_holo_light_frame)
            }
            box.addView(TextView(this).apply {
                text = "Sale #$id • $name\n$productName × ${sale["quantity"]} • ${sale["payment_type"]}\nTotal ₡${sale["total"]} • Balance ₡${"%.2f".format(Locale.US, balance(sale))}"
                textSize = 17f
            })
            fun addAction(title: String, action: () -> Unit) {
                box.addView(Button(this).apply { text = title; setOnClickListener { action() } })
            }
            addAction("Details") { startActivity(Intent(this, SaleDetailActivity::class.java).putExtra("saleId", id)) }
            addAction("Edit") { startActivity(Intent(this, SaleActivity::class.java).putExtra("saleId", id)) }
            addAction("Delete") { confirmDelete(id) }
            list.addView(box)
        }
    }

    private fun balance(sale: Map<String, String>): Double = if (sale["payment_type"] == "CASH") 0.0 else
        ((sale["total"]?.toDoubleOrNull() ?: 0.0) - db.totalPayments(sale.getValue("id").toLong())).coerceAtLeast(0.0)

    private fun confirmDelete(id: Long) {
        AlertDialog.Builder(this).setTitle("Confirm deletion")
            .setMessage("Delete sale #$id and all related payments and deliveries? Inventory will be restored.")
            .setPositiveButton("Delete") { _, _ ->
                try {
                    db.deleteSale(id)
                    Toast.makeText(this, "Sale deleted", Toast.LENGTH_SHORT).show()
                    showSales()
                } catch (error: Exception) {
                    AlertDialog.Builder(this).setMessage(error.message ?: "Cannot delete sale")
                        .setPositiveButton("OK", null).show()
                }
            }.setNegativeButton("Cancel", null).show()
    }
}

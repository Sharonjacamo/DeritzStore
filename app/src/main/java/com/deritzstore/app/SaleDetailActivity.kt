package com.deritzstore.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.media.PhotoStorage
import com.deritzstore.app.task6.StoreDbHelper
import java.util.Locale

class SaleDetailActivity : AppCompatActivity() {
    private var saleId = 0L
    private lateinit var db: StoreDbHelper
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sale_detail)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        saleId = intent.getLongExtra("saleId", 0L)
        db = StoreDbHelper(applicationContext)
        findViewById<Button>(R.id.btnRegisterPayment).setOnClickListener {
            startActivity(Intent(this, PaymentActivity::class.java).putExtra("saleId", saleId))
        }
        findViewById<Button>(R.id.btnViewLocation).setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java).putExtra("saleId", saleId))
        }
    }
    override fun onResume() { super.onResume(); if (::db.isInitialized) render() }
    private fun render() {
        val sale = db.find("sales", saleId) ?: return
        val client = db.find("clients", sale["client_id"]?.toLongOrNull() ?: 0)
        val product = db.find("products", sale["product_id"]?.toLongOrNull() ?: 0)
        val paid = if (sale["payment_type"] == "CASH") (sale["total"]?.toDoubleOrNull() ?: 0.0)
            else db.totalPayments(saleId)
        val total = sale["total"]?.toDoubleOrNull() ?: 0.0
        findViewById<TextView>(R.id.tvSaleClient).text = "Client: ${client?.get("full_name") ?: sale["client_id"]}"
        findViewById<TextView>(R.id.tvSaleProduct).text = "Product: ${product?.get("name") ?: sale["product_id"]} × ${sale["quantity"]}"
        findViewById<TextView>(R.id.tvSaleType).text = "${if ((sale["quantity"]?.toIntOrNull() ?: 0) >= 4) "Wholesale" else "Retail"} • ${sale["payment_type"]}"
        findViewById<TextView>(R.id.tvSaleTotal).text = "Total: ₡${sale["total"]}"
        findViewById<TextView>(R.id.tvSaleFirstPayment).text = "Paid: ₡${"%.2f".format(Locale.US, paid)}"
        findViewById<TextView>(R.id.tvSaleBalance).text = "Balance: ₡${"%.2f".format(Locale.US, (total - paid).coerceAtLeast(0.0))}"
        findViewById<TextView>(R.id.tvSaleDeliveryDate).text = "Delivery: ${sale["delivery_date"].orEmpty().ifBlank { "Not scheduled" }}"
        findViewById<TextView>(R.id.tvSaleDueDate).text = "Due date: ${sale["due_date"].orEmpty().ifBlank { "Not applicable" }}"
        findViewById<TextView>(R.id.tvSaleNotes).text = "Notes: ${sale["notes"].orEmpty()}"
        findViewById<ProgressBar>(R.id.pbPaymentProgress).progress = if (total > 0) ((paid / total) * 100).toInt().coerceIn(0, 100) else 0
        val image = db.list("payments").firstOrNull { it["sale_id"] == saleId.toString() && !it["receipt_uri"].isNullOrBlank() }
        PhotoStorage.display(this, findViewById<ImageView>(R.id.ivPaymentReceipt), image?.get("receipt_uri"))
        findViewById<Button>(R.id.btnRegisterPayment).isEnabled = sale["payment_type"] == "CREDIT" && total - paid > 0.00001
    }
}

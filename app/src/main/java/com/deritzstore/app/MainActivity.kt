
package com.deritzstore.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.LinearLayout
import com.deritzstore.app.task6.StoreDbHelper
import java.util.Locale
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private fun openManagement(module: String) {
        startActivity(Intent(this, com.deritzstore.app.task6.StoreManagementActivity::class.java)
            .putExtra("module", module))
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        StoreData.initialize(applicationContext)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        val btnClients = findViewById<Button>(R.id.btnClients)
        val btnProducts = findViewById<Button>(R.id.btnProducts)
        val btnSales = findViewById<Button>(R.id.btnSales)
        val btnPayments = findViewById<Button>(R.id.btnPayments)
        val btnMap = findViewById<Button>(R.id.btnMap)

        btnClients.setOnClickListener {
            val intent = Intent(this, ClientActivity::class.java)
            startActivity(intent)
        }

        btnProducts.setOnClickListener {
            val intent = Intent(this, ProductActivity::class.java)
            startActivity(intent)
        }

        btnSales.setOnClickListener {
            val intent = Intent(this, SaleListActivity::class.java)
            startActivity(intent)
        }

        btnPayments.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java)
            startActivity(intent)
        }

        btnMap.setOnClickListener {
            val intent = Intent(this, MapActivity::class.java)
            startActivity(intent)
        }
        // Room-backed list for products, payments and delivery management.
    }

    override fun onResume() {
        super.onResume()
        try {
            val data = StoreDbHelper(applicationContext)
            val sales = data.list("sales")
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
            val pending = sales.count { it["payment_type"] == "CREDIT" &&
                (it["total"]?.toDoubleOrNull() ?: 0.0) > data.totalPayments(it.getValue("id").toLong()) }
            val overdue = sales.count { it["payment_type"] == "CREDIT" &&
                !it["due_date"].isNullOrBlank() && it["due_date"]!! < today &&
                (it["total"]?.toDoubleOrNull() ?: 0.0) > data.totalPayments(it.getValue("id").toLong()) }
            val paid = sales.size - pending
            val wholesale = sales.count { (it["quantity"]?.toIntOrNull() ?: 0) >= 4 }
            findViewById<TextView>(R.id.tvPendingSales).text = "${getString(R.string.pending_sales)}\n$pending"
            findViewById<TextView>(R.id.tvOverdueSales).text = "${getString(R.string.overdue_sales)}\n$overdue"
            findViewById<TextView>(R.id.tvPaidSales).text = "${getString(R.string.paid_sales)}\n$paid"
            findViewById<TextView>(R.id.tvWholesaleOrders).text = "${getString(R.string.wholesale_orders)}\n$wholesale"
            val recent = findViewById<LinearLayout>(R.id.recentSalesContainer)
            recent.removeAllViews()
            val entries = sales.take(5)
            if (entries.isEmpty()) recent.addView(TextView(this).apply { text = getString(R.string.recent_sales_placeholder); textSize = 16f })
            else entries.forEach { sale ->
                recent.addView(TextView(this).apply {
                    text = "Sale #${sale["id"]} • ₡${sale["total"]} • ${sale["payment_type"]}"
                    textSize = 16f
                    setPadding(8, 12, 8, 12)
                })
            }
        } catch (error: Exception) {
            android.util.Log.e("DeritzStore", "Cannot load dashboard", error)
        }
    }

}

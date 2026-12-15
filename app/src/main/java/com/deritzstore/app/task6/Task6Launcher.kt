package com.deritzstore.app.task6

import android.content.Intent
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.deritzstore.app.R

/** Attaches the Room modules to existing dashboard buttons without changing their XML. */
object Task6Launcher {
    fun bind(activity: AppCompatActivity) {
        val destinations = mapOf(
            R.id.btnClients to "clients",
            R.id.btnProducts to "products",
            R.id.btnSales to "sales",
            R.id.btnPayments to "payments",
            R.id.btnMap to "deliveries"
        )
        destinations.forEach { (buttonId, module) ->
            activity.findViewById<Button>(buttonId)?.setOnClickListener {
                activity.startActivity(Intent(activity, StoreManagementActivity::class.java).putExtra("module", module))
            }
        }
    }
}

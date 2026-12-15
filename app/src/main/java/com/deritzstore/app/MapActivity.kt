package com.deritzstore.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.task6.StoreDbHelper
import com.deritzstore.app.task6.StoreManagementActivity
import org.json.JSONArray
import org.json.JSONObject

/** Interactive OpenStreetMap view for stored delivery coordinates. Internet is required for tiles. */
class MapActivity : AppCompatActivity() {
    private lateinit var db: StoreDbHelper
    private lateinit var map: WebView
    private lateinit var deliverySpinner: Spinner
    private lateinit var details: TextView
    private var deliveries: List<Map<String, String>> = emptyList()
    private var requestedSaleId = 0L
    private var deviceLocation: Location? = null
    private var loaded = false

    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) updateLocation() else notice("Location permission was not granted")
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_map)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        db = StoreDbHelper(applicationContext)
        requestedSaleId = intent.getLongExtra("saleId", 0L)
        deliverySpinner = findViewById(R.id.deliverySelector)
        details = findViewById(R.id.tvMapAddress)
        map = findViewById(R.id.deliveryWebMap)
        map.settings.javaScriptEnabled = true
        map.settings.domStorageEnabled = true
        map.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                loaded = true
                drawMarkers()
            }
        }
        map.loadUrl("file:///android_asset/delivery_map.html")
        deliverySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                showDelivery()
                focusDelivery()
            }
        }
        findViewById<Button>(R.id.btnDirections).setOnClickListener { openDirections() }
        findViewById<Button>(R.id.btnSaveLocation).setOnClickListener {
            startActivity(Intent(this, StoreManagementActivity::class.java).putExtra("module", "deliveries"))
        }
        findViewById<Button>(R.id.btnMyLocation).setOnClickListener { requestLocation() }
        findViewById<Button>(R.id.btnSaveGps).setOnClickListener { saveGpsToDelivery() }
        findViewById<Button>(R.id.btnShowAll).setOnClickListener { drawMarkers(true) }
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) refreshDeliveries()
    }

    private fun refreshDeliveries() {
        deliveries = db.list("deliveries")
        val labels = deliveries.map { "Delivery #${it["id"]} • ${it["address"].orEmpty().take(35)}" }
        deliverySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val desired = deliveries.indexOfFirst { it["sale_id"] == requestedSaleId.toString() }
        if (desired >= 0) deliverySpinner.setSelection(desired)
        showDelivery()
        drawMarkers()
    }

    private fun selected(): Map<String, String>? = deliveries.getOrNull(deliverySpinner.selectedItemPosition)

    private fun showDelivery() {
        val d = selected()
        val client = d?.get("client_id")?.toLongOrNull()?.let { db.find("clients", it) }
        findViewById<TextView>(R.id.tvMapClient).text = "Client: ${client?.get("full_name") ?: "Not linked"}"
        details.text = "Address: ${d?.get("address") ?: "No delivery selected"}"
        findViewById<TextView>(R.id.tvMapDeliveryStatus).text = "Status: ${d?.get("status") ?: "Not available"}"
    }

    private fun coordinates(d: Map<String, String>?): Pair<Double, Double>? {
        val lat = d?.get("latitude")?.toDoubleOrNull() ?: return null
        val lon = d["longitude"]?.toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lon in -180.0..180.0) Pair(lat, lon) else null
    }

    private fun drawMarkers(showAll: Boolean = false) {
        if (!loaded) return
        val markers = JSONArray()
        deliveries.forEach { d ->
            val c = coordinates(d) ?: return@forEach
            markers.put(JSONObject().put("lat", c.first).put("lon", c.second)
                .put("label", "Delivery #${d["id"]}: ${d["address"].orEmpty()}"))
        }
        map.evaluateJavascript("renderDeliveries(${markers});", null)
        if (showAll) map.evaluateJavascript("showAllDeliveries();", null)
        else focusDelivery()
    }

    private fun focusDelivery() {
        if (!loaded) return
        val c = coordinates(selected()) ?: return
        map.evaluateJavascript("focusPoint(${c.first},${c.second});", null)
    }

    private fun openDirections() {
        val d = selected()
        if (d == null) { notice("Register a delivery first"); return }
        val c = coordinates(d)
        val destination = if (c != null) "${c.first},${c.second}" else d["address"].orEmpty()
        if (destination.isBlank()) { notice("Delivery location is missing"); return }
        val url = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}")
        try { startActivity(Intent(Intent.ACTION_VIEW, url)) }
        catch (_: Exception) { notice("No browser or map application is available") }
    }

    private fun requestLocation() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) updateLocation()
        else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    @SuppressLint("MissingPermission")
    private fun updateLocation() {
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return
        val providers = manager.getProviders(true)
        deviceLocation = providers.mapNotNull { provider ->
            try { manager.getLastKnownLocation(provider) } catch (_: Exception) { null }
        }.maxByOrNull { it.time }
        val value = deviceLocation
        if (value == null) { notice("No recent GPS position. Turn on Location, open Maps and retry."); return }
        if (loaded) map.evaluateJavascript("showMyLocation(${value.latitude},${value.longitude});", null)
        notice("Current location obtained. You can save it for the selected delivery.")
    }

    private fun saveGpsToDelivery() {
        val d = selected() ?: run { notice("Select a delivery first"); return }
        val location = deviceLocation ?: run { requestLocation(); notice("Get your GPS position, then tap Save GPS again"); return }
        val id = d["id"]?.toLongOrNull() ?: return
        try {
            db.save("deliveries", id, mapOf("latitude" to location.latitude.toString(), "longitude" to location.longitude.toString()))
            refreshDeliveries()
            notice("GPS coordinates saved to the selected delivery")
        } catch (error: Exception) { notice(error.message ?: "Unable to save GPS location") }
    }

    private fun notice(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}

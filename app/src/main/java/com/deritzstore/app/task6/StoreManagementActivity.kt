package com.deritzstore.app.task6

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import com.deritzstore.app.ProductActivity
import com.deritzstore.app.media.PhotoStorage
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Simplified Room-backed management forms for each store module.
 * Existing DeritzStore Activities and XML are not overwritten.
 */
class StoreManagementActivity : AppCompatActivity() {
    private lateinit var repository: StoreDbHelper
    private lateinit var container: LinearLayout
    private var currentModule: String = "dashboard"
    private var editingId: Long? = null
    private var returnFromProductEditor = false
    private var receiptImage: String? = null
    private var receiptPreview: ImageView? = null
    private var pendingReceiptCamera: Uri? = null

    private val csvExport = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { target ->
        if (target != null) {
            try {
                val text = buildString {
                    for (module in listOf("clients", "products", "sales", "payments", "deliveries")) {
                        val rows = repository.list(module)
                        appendLine("MODULE," + csvCell(module))
                        val columns = listOf("id") + StoreDbHelper.tables.getValue(module)
                        appendLine(columns.joinToString(",") { csvCell(it) })
                        rows.forEach { row -> appendLine(columns.joinToString(",") { csvCell(row[it].orEmpty()) }) }
                        appendLine()
                    }
                }
                contentResolver.openOutputStream(target)?.bufferedWriter()?.use { it.write(text) }
                    ?: error("Cannot write export file")
                Toast.makeText(this, "CSV exported", Toast.LENGTH_SHORT).show()
            } catch (error: Exception) { showError(error.message ?: "Cannot export CSV") }
        }
    }
    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private val receiptCamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            receiptImage = pendingReceiptCamera?.toString()
            receiptPreview?.let { PhotoStorage.display(this, it, receiptImage) }
        }
    }
    private val receiptGallery = registerForActivityResult(ActivityResultContracts.GetContent()) { selected ->
        if (selected != null) {
            try {
                receiptImage = PhotoStorage.importGalleryPhoto(this, selected).toString()
                receiptPreview?.let { PhotoStorage.display(this, it, receiptImage) }
            } catch (error: Exception) { showError(error.message ?: "Cannot import receipt") }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("receiptCamera", pendingReceiptCamera?.toString())
        outState.putString("receiptImage", receiptImage)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized && returnFromProductEditor) {
            returnFromProductEditor = false
            showModule(currentModule)
        }
    }


    private val navy = Color.rgb(23, 32, 51)
    private val violet = Color.rgb(100, 82, 190)
    private val pastelBlue = Color.rgb(227, 236, 255)
    private val pastelGreen = Color.rgb(223, 246, 232)
    private val pastelPink = Color.rgb(255, 232, 238)
    private val pastelPeach = Color.rgb(255, 240, 218)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, outline: Boolean = false) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(16).toFloat()
        if (outline) setStroke(dp(1), Color.rgb(217, 225, 238))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = StoreDbHelper(applicationContext)
        currentModule = intent.getStringExtra("module") ?: "dashboard"
        pendingReceiptCamera = savedInstanceState?.getString("receiptCamera")?.let(Uri::parse)
        receiptImage = savedInstanceState?.getString("receiptImage")
        window.statusBarColor = Color.rgb(248, 250, 252)
        window.navigationBarColor = Color.rgb(248, 250, 252)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(248, 250, 252))
        }
        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(36))
        }
        scroll.addView(container)
        setContentView(scroll)
        showModule(currentModule)
    }

    private fun addText(message: String, size: Float = 16f): TextView = TextView(this).also { view ->
        view.text = message
        view.textSize = size
        view.setTextColor(navy)
        view.setPadding(dp(14), dp(13), dp(14), dp(13))
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.bottomMargin = dp(8)
        view.layoutParams = params
        if (size >= 21f) {
            view.setTypeface(null, Typeface.BOLD)
            view.setTextColor(violet)
        } else if (message.startsWith("#") || message.startsWith("Available") || message.startsWith("Sales:") || message.startsWith("Total") || message.startsWith("Outstanding")) {
            view.background = rounded(pastelBlue, true)
        }
        container.addView(view)
    }

    private fun addButton(title: String, click: () -> Unit): Button = Button(this).also { button ->
        button.text = title
        button.isAllCaps = false
        button.textSize = 15f
        button.setTypeface(null, Typeface.BOLD)
        button.setTextColor(navy)
        val fill = when {
            title.startsWith("Delete") || title.startsWith("Remove") -> pastelPink
            title.startsWith("Edit") || title.startsWith("Update") -> pastelPeach
            title.startsWith("Save") || title.startsWith("+ New") || title.startsWith("Take") -> pastelGreen
            else -> pastelBlue
        }
        button.background = rounded(fill)
        button.minHeight = dp(48)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        params.bottomMargin = dp(9)
        button.layoutParams = params
        button.setOnClickListener { click() }
        container.addView(button)
    }

    private fun addEntryField(input: EditText) {
        input.setTextColor(navy)
        input.setHintTextColor(Color.rgb(105, 117, 137))
        input.setPadding(dp(15), dp(9), dp(15), dp(9))
        input.background = rounded(Color.WHITE, true)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        params.bottomMargin = dp(12)
        input.layoutParams = params
        container.addView(input)
    }

    private fun homeButtons() {
        addButton("Dashboard") { showModule("dashboard") }
        addButton("Clients") { showModule("clients") }
        addButton("Products") { showModule("products") }
        addButton("Sales") { showModule("sales") }
        addButton("Payments") { showModule("payments") }
        addButton("Deliveries") { showModule("deliveries") }
    }

    private fun showModule(module: String, query: String = "") {
        currentModule = module
        editingId = null
        container.removeAllViews()
        addText("DeritzStore — ${module.replaceFirstChar { it.uppercase() }}", 23f)
        if (module == "dashboard") {
            addText("Local Room database: deritz_store_room.db")
            listOf("clients", "products", "sales", "payments", "deliveries").forEach { table ->
                addText("${table.replaceFirstChar { it.uppercase() }}: ${repository.count(table)}")
            }
            val sales = repository.list("sales")
            val totalSales = sales.sumOf { it["total"]?.toDoubleOrNull() ?: 0.0 }
            val totalPaid = sales.sumOf { sale ->
                if (sale["payment_type"] == "CASH") sale["total"]?.toDoubleOrNull() ?: 0.0
                else repository.totalPayments(sale.getValue("id").toLong())
            }
            addText("Total sales: ₡${"%.2f".format(Locale.US, totalSales)}")
            addText("Outstanding credit: ₡${"%.2f".format(Locale.US, totalSales - totalPaid)}")
            addButton("Export database report (CSV)") { csvExport.launch("DeritzStore_report.csv") }
            homeButtons()
            return
        }
        addButton("← Modules") { showModule("dashboard") }
        addButton("+ New ${module.dropLast(1)}") {
            if (module == "products") {
                returnFromProductEditor = true
                startActivity(Intent(this, ProductActivity::class.java))
            }
            else showForm(module, null)
        }
        val search = EditText(this).apply {
            hint = "Search by name, ID or details"
            setSingleLine(true)
            setText(query)
        }
        addEntryField(search)
        addButton("Search") { showModule(module, search.text.toString()) }
        val items = repository.list(module, query)
        if (items.isEmpty()) addText("No records found.")
        items.forEach { row ->
            val id = row.getValue("id").toLong()
            val preview = when (module) {
                "clients" -> "${row["full_name"]} | ${row["phone"]}"
                "products" -> "${row["name"]} | ${row["brand"]} | Stock: ${row["stock"]}"
                "sales" -> "Sale #$id | Total: ₡${row["total"]} | ${row["payment_type"]} | Balance: ₡${"%.2f".format(Locale.US, balance(row))}"
                "payments" -> "Sale #${row["sale_id"]} | ₡${row["amount"]} | ${row["payment_date"]}"
                else -> "Sale #${row["sale_id"]} | ${row["status"]} | ${row["address"]}"
            }
            addText("#$id — $preview")
            if (module == "products" || module == "payments") {
                val photoUri = if (module == "products") row["image_uri"] else row["receipt_uri"]
                if (!photoUri.isNullOrBlank()) {
                    val thumbnail = ImageView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 190
                        )
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                    PhotoStorage.display(this, thumbnail, photoUri)
                    container.addView(thumbnail)
                }
            }
            addButton("Edit #$id") {
                if (module == "products") {
                    returnFromProductEditor = true
                    startActivity(Intent(this, ProductActivity::class.java).putExtra("productId", id.toInt()))
                }
                else showForm(module, id)
            }
            addButton("Delete #$id") { confirmDelete(module, id) }
            if (module == "deliveries") addButton("Open location for #$id") { openLocation(row) }
        }
    }

    private fun showForm(module: String, id: Long?) {
        editingId = id
        receiptImage = if (module == "payments") id?.let { repository.find(module, it)?.get("receipt_uri") } else null
        receiptPreview = null
        val old = id?.let { repository.find(module, it) }
        container.removeAllViews()
        addText(if (id == null) "New ${module.dropLast(1)}" else "Edit ${module.dropLast(1)} #$id", 22f)
        val entries = mutableMapOf<String, EditText>()
        val labels = mapOf(
            "full_name" to "Full name", "phone" to "Phone", "email" to "Email", "address" to "Address",
            "notes" to "Notes", "is_active" to "Active (1=yes, 0=no)", "name" to "Product name",
            "brand" to "Brand", "size" to "Size", "color" to "Color", "retail_price" to "Retail price (₡)",
            "wholesale_price" to "Wholesale price (₡)", "stock" to "Stock", "description" to "Description",
            "client_id" to "Existing client ID", "product_id" to "Existing product ID",
            "quantity" to "Quantity (4+ uses wholesale price)", "payment_type" to "Payment type (CASH or CREDIT)",
            "sale_id" to "Existing sale ID", "amount" to "Amount (₡)", "method" to "Method (CASH/SINPE_MOVIL/BANK_TRANSFER)",
            "payment_date" to "Date (YYYY-MM-DD)", "latitude" to "Latitude (optional)",
            "longitude" to "Longitude (optional)", "status" to "Status (PENDING/IN_TRANSIT/DELIVERED)"
        )
        val columns = when (module) {
            "sales" -> listOf("client_id", "product_id", "quantity", "payment_type")
            "payments" -> listOf("sale_id", "amount", "method", "payment_date", "notes")
            "deliveries" -> listOf("sale_id", "address", "latitude", "longitude", "status", "notes")
            "clients" -> listOf("full_name", "phone", "email", "address", "notes", "is_active")
            "products" -> listOf("name", "brand", "size", "color", "retail_price", "wholesale_price", "stock", "description")
            else -> StoreDbHelper.tables.getValue(module)
        }
        if (module == "sales") {
            addText("Available clients: " + repository.list("clients").joinToString { "#${it["id"]} ${it["full_name"]}" })
            addText("Available products: " + repository.list("products").joinToString { "#${it["id"]} ${it["name"]} (stock ${it["stock"]})" })
        }
        if (module == "payments" || module == "deliveries") {
            addText("Sales: " + repository.list("sales").joinToString { "#${it["id"]} (₡${it["total"]})" })
        }
        columns.forEach { field ->
            addText(labels[field] ?: field)
            val input = EditText(this).apply {
                setSingleLine(field !in listOf("notes", "description", "address"))
                setText(old?.get(field) ?: when (field) {
                    "is_active" -> "1"
                    "payment_type" -> "CREDIT"
                    "payment_date" -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    "status" -> "PENDING"
                    else -> ""
                })
                inputType = when (field) {
                    "quantity", "size", "stock", "client_id", "product_id", "sale_id", "is_active" -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                    "retail_price", "wholesale_price", "amount", "latitude", "longitude" -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                    "phone" -> InputType.TYPE_CLASS_PHONE
                    "email" -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                    else -> InputType.TYPE_CLASS_TEXT or (if (field in listOf("notes", "description", "address")) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
                }
            }
            entries[field] = input
            addEntryField(input)
        }
        if (module == "payments") {
            addText("Payment receipt photo (optional)")
            val image = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 250)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            container.addView(image)
            receiptPreview = image
            PhotoStorage.display(this, image, receiptImage)
            addButton("Take receipt photo") {
                try {
                    pendingReceiptCamera = PhotoStorage.newCameraPhoto(this)
                    receiptCamera.launch(checkNotNull(pendingReceiptCamera))
                } catch (error: Exception) { showError(error.message ?: "Cannot open camera") }
            }
            addButton("Choose receipt from gallery") { receiptGallery.launch("image/*") }
            addButton("Remove receipt photo") {
                receiptImage = null
                PhotoStorage.display(this, image, null)
            }
        }
        addButton(if (id == null) "Save" else "Update") {
            val values = entries.mapValues { it.value.text.toString().trim() }
            try {
                validate(module, values, id)
                if (id == null) persist(module, null, values)
                else AlertDialog.Builder(this)
                    .setTitle("Confirm update")
                    .setMessage("Update this ${module.dropLast(1)}?")
                    .setPositiveButton("Update") { _, _ -> performSave(module, id, values) }
                    .setNegativeButton("Cancel", null).show()
                if (id == null) {
                    Toast.makeText(this, "Saved successfully", Toast.LENGTH_SHORT).show()
                    showModule(module)
                }
            } catch (e: Exception) {
                showError(e.message ?: "Unable to save")
            }
        }
        addButton("Cancel") { showModule(module) }
    }

    private fun performSave(module: String, id: Long, values: Map<String, String>) {
        try {
            persist(module, id, values)
            Toast.makeText(this, "Updated successfully", Toast.LENGTH_SHORT).show()
            showModule(module)
        } catch (e: Exception) { showError(e.message ?: "Unable to update") }
    }

    private fun persist(module: String, id: Long?, input: Map<String, String>) {
        if (module == "sales") {
            val product = repository.find("products", input.getValue("product_id").toLong())!!
            val quantity = input.getValue("quantity").toInt()
            val price = product.getValue(if (quantity >= 4) "wholesale_price" else "retail_price").toDouble()
            val total = price * quantity
            if (id != null && repository.totalPayments(id) > total) error("Existing payments exceed the new total")
            repository.saveSale(id, input + mapOf("unit_price" to price.toString(), "total" to total.toString(),
                "first_payment" to "0", "remaining_balance" to (if (input["payment_type"] == "CASH") "0" else total.toString()),
                "sale_date" to SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                "status" to if (input["payment_type"] == "CASH") "PAID" else "PENDING"))
        } else {
            repository.save(module, id, if (module == "payments") input + ("receipt_uri" to (receiptImage ?: "")) else input)
        }
    }

    private fun validate(module: String, values: Map<String, String>, id: Long?) {
        val optional = setOf("email", "notes", "description", "latitude", "longitude")
        require(values.all { (key, value) -> key in optional || value.isNotBlank() }) { "Complete all required fields" }
        when (module) {
            "clients" -> require(values.getValue("is_active") in listOf("0", "1")) { "Active must be 0 or 1" }
            "products" -> {
                require(values.getValue("size").toInt() > 0)
                require(values.getValue("stock").toInt() >= 0)
                require(values.getValue("retail_price").toDouble() >= 0)
                require(values.getValue("wholesale_price").toDouble() >= 0)
            }
            "sales" -> {
                require(values.getValue("quantity").toInt() > 0)
                require(values.getValue("payment_type").uppercase() in listOf("CASH", "CREDIT")) { "Use CASH or CREDIT" }
                require(repository.find("clients", values.getValue("client_id").toLong()) != null) { "Client ID not found" }
                require(repository.find("products", values.getValue("product_id").toLong()) != null) { "Product ID not found" }
            }
            "payments" -> {
                val saleId = values.getValue("sale_id").toLong()
                val sale = repository.find("sales", saleId) ?: error("Sale ID not found")
                require(sale["payment_type"] == "CREDIT") { "Payments are recorded for CREDIT sales only" }
                val amount = values.getValue("amount").toDouble()
                require(amount > 0) { "Amount must be greater than zero" }
                require(values.getValue("method").uppercase() in listOf("CASH", "SINPE_MOVIL", "BANK_TRANSFER"))
                val previous = if (id == null) 0.0 else repository.find("payments", id)?.get("amount")?.toDoubleOrNull() ?: 0.0
                require(amount <= balance(sale) + previous + 0.00001) { "Payment exceeds the outstanding balance" }
                require(Regex("\\d{4}-\\d{2}-\\d{2}").matches(values.getValue("payment_date"))) { "Use YYYY-MM-DD" }
            }
            "deliveries" -> {
                require(repository.find("sales", values.getValue("sale_id").toLong()) != null) { "Sale ID not found" }
                require(values.getValue("status").uppercase() in listOf("PENDING", "IN_TRANSIT", "DELIVERED"))
                values["latitude"]?.takeIf { it.isNotBlank() }?.toDouble()
                values["longitude"]?.takeIf { it.isNotBlank() }?.toDouble()
            }
        }
    }

    private fun balance(sale: Map<String, String>): Double = if (sale["payment_type"] == "CASH") 0.0 else
        (sale["total"]?.toDoubleOrNull() ?: 0.0) - repository.totalPayments(sale.getValue("id").toLong())

    private fun confirmDelete(module: String, id: Long) {
        AlertDialog.Builder(this)
            .setTitle("Confirm deletion")
            .setMessage("Delete ${module.dropLast(1)} #$id? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                try {
                    if (module == "sales") repository.deleteSale(id)
                    else {
                        if (module == "clients" && repository.list("sales").any { it["client_id"] == id.toString() })
                            error("Client has registered sales")
                        if (module == "products" && repository.list("sales").any { it["product_id"] == id.toString() })
                            error("Product has registered sales")
                        repository.delete(module, id)
                    }
                    showModule(module)
                    Toast.makeText(this, "Deleted successfully", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    showError("Cannot delete this record while related records exist. ${e.message ?: ""}")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openLocation(row: Map<String, String>) {
        val lat = row["latitude"]?.toDoubleOrNull()
        val lng = row["longitude"]?.toDoubleOrNull()
        val uri = if (lat != null && lng != null) Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                  else Uri.parse("geo:0,0?q=${Uri.encode(row["address"].orEmpty())}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (intent.resolveActivity(packageManager) != null) startActivity(intent)
        else showError("Install a map application to open this location")
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this).setTitle("Validation").setMessage(message).setPositiveButton("OK", null).show()
    }
}

package com.deritzstore.app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.media.PhotoStorage
import com.deritzstore.app.task6.StoreDbHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Record payments with camera/gallery receipts, using the original XML. */
class PaymentActivity : AppCompatActivity() {
    private lateinit var db: StoreDbHelper
    private lateinit var spinner: Spinner
    private lateinit var image: ImageView
    private var sales = emptyList<Map<String, String>>()
    private var imageUri: String? = null
    private var pendingCamera: Uri? = null
    private var paymentDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            imageUri = pendingCamera?.toString()
            PhotoStorage.display(this, image, imageUri)
        }
    }
    private val gallery = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                imageUri = PhotoStorage.importGalleryPhoto(this, uri).toString()
                PhotoStorage.display(this, image, imageUri)
            } catch (error: Exception) { notifyError(error.message ?: "Cannot save receipt") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_payment)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        pendingCamera = savedInstanceState?.getString("pendingCamera")?.let(Uri::parse)
        imageUri = savedInstanceState?.getString("imageUri")
        db = StoreDbHelper(applicationContext)
        spinner = findViewById(R.id.spPaymentSale)
        image = findViewById(R.id.ivPaymentReceipt)
        PhotoStorage.display(this, image, imageUri)
        sales = db.list("sales").filter { sale ->
            sale["payment_type"] == "CREDIT" &&
                (sale["total"]?.toDoubleOrNull() ?: 0.0) - db.totalPayments(sale.getValue("id").toLong()) > 0.00001
        }
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            sales.map { "Sale #${it["id"]} • ₡${it["total"]}" })
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { displayBalance() }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        val preferredId = intent.getLongExtra("saleId", 0L)
        if (preferredId > 0L) spinner.setSelection(sales.indexOfFirst { it["id"] == preferredId.toString() }.coerceAtLeast(0))
        findViewById<Button>(R.id.btnPaymentDate).apply {
            text = paymentDate
            setOnClickListener {
                val day = Calendar.getInstance()
                DatePickerDialog(this@PaymentActivity, { _, year, month, dayOfMonth ->
                    paymentDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    text = paymentDate
                }, day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        findViewById<Button>(R.id.btnAddReceipt).setOnClickListener {
            AlertDialog.Builder(this).setTitle("Receipt photo")
                .setItems(arrayOf("Take photo", "Choose from gallery", "Remove photo")) { _, selected ->
                    when (selected) {
                        0 -> try {
                            pendingCamera = PhotoStorage.newCameraPhoto(this)
                            camera.launch(checkNotNull(pendingCamera))
                        } catch (error: Exception) { notifyError(error.message ?: "Cannot launch camera") }
                        1 -> gallery.launch("image/*")
                        else -> { imageUri = null; PhotoStorage.display(this, image, null) }
                    }
                }.show()
        }
        findViewById<Button>(R.id.btnSavePayment).setOnClickListener { savePayment() }
        findViewById<Button>(R.id.btnCancelPayment).setOnClickListener { finish() }
        displayBalance()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingCamera", pendingCamera?.toString())
        outState.putString("imageUri", imageUri)
        super.onSaveInstanceState(outState)
    }

    private fun displayBalance() {
        val sale = sales.getOrNull(spinner.selectedItemPosition)
        val total = sale?.get("total")?.toDoubleOrNull() ?: 0.0
        val paid = sale?.get("id")?.toLongOrNull()?.let(db::totalPayments) ?: 0.0
        findViewById<TextView>(R.id.tvPaymentSaleTotal).text = "₡${"%.2f".format(Locale.US, total)}"
        findViewById<TextView>(R.id.tvPaymentBalance).text = "₡${"%.2f".format(Locale.US, (total - paid).coerceAtLeast(0.0))}"
    }

    private fun savePayment() {
        try {
            val sale = sales.getOrNull(spinner.selectedItemPosition) ?: error("There are no credit sales with an outstanding balance")
            val amount = findViewById<EditText>(R.id.etPaymentAmount).text.toString().toDoubleOrNull()
                ?: error("Enter a valid amount")
            val remaining = (sale["total"]?.toDoubleOrNull() ?: 0.0) - db.totalPayments(sale.getValue("id").toLong())
            require(amount.isFinite() && amount > 0 && amount <= remaining + 0.00001) { "Payment must be positive and cannot exceed the balance" }
            val method = if (findViewById<RadioButton>(R.id.rbCash).isChecked) "CASH" else "BANK_TRANSFER"
            db.save("payments", null, mapOf(
                "sale_id" to sale.getValue("id"), "amount" to amount.toString(),
                "payment_date" to paymentDate, "method" to method,
                "payment_type" to "ADDITIONAL_PAYMENT", "receipt_uri" to (imageUri ?: ""),
                "notes" to findViewById<EditText>(R.id.etPaymentNotes).text.toString().trim()
            ))
            Toast.makeText(this, "Payment saved", Toast.LENGTH_SHORT).show()
            finish()
        } catch (error: Exception) { notifyError(error.message ?: "Cannot save payment") }
    }
    private fun notifyError(message: String) {
        AlertDialog.Builder(this).setTitle("Validation").setMessage(message).setPositiveButton("OK", null).show()
    }
}

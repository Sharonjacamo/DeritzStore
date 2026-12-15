package com.deritzstore.app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.task6.StoreDbHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Create and edit sales using the existing XML and the Room gateway. */
class SaleActivity : AppCompatActivity() {
    private lateinit var db: StoreDbHelper
    private lateinit var clientSpinner: Spinner
    private lateinit var productSpinner: Spinner
    private lateinit var quantity: EditText
    private lateinit var price: EditText
    private lateinit var total: TextView
    private lateinit var firstPayment: TextView
    private lateinit var balance: TextView
    private lateinit var dueDateButton: Button
    private lateinit var delivered: CheckBox
    private var dueDate = ""
    private var editingId: Long? = null
    private var clients = emptyList<Map<String, String>>()
    private var products = emptyList<Map<String, String>>()
    private val today: String get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sale)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        db = StoreDbHelper(applicationContext)
        clientSpinner = findViewById(R.id.spClient)
        productSpinner = findViewById(R.id.spProduct)
        quantity = findViewById(R.id.etQuantity)
        price = findViewById(R.id.etUnitPrice)
        total = findViewById(R.id.tvTotalAmount)
        firstPayment = findViewById(R.id.tvFirstPayment)
        balance = findViewById(R.id.tvRemainingBalance)
        dueDateButton = findViewById(R.id.btnSelectDueDate)
        delivered = findViewById(R.id.cbProductDelivered)
        editingId = intent.getLongExtra("saleId", 0L).takeIf { it > 0L }
        clients = db.list("clients")
        products = db.list("products")
        clientSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            clients.map { "#${it["id"]} - ${it["full_name"]}" })
        productSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            products.map { "#${it["id"]} - ${it["name"]} / ${it["size"]} - ${it["stock"]} available" })
        dueDateButton.setOnClickListener { chooseDate() }
        price.isFocusable = false
        price.isClickable = false
        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { updateTotals() }
            override fun onNothingSelected(parent: AdapterView<*>?) { updateTotals() }
        }
        productSpinner.onItemSelectedListener = spinnerListener
        quantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { updateTotals() }
            override fun afterTextChanged(s: Editable?) {}
        })
        findViewById<RadioButton>(R.id.rbCashPayment).setOnClickListener { updateTotals() }
        findViewById<RadioButton>(R.id.rbCreditPayment).setOnClickListener { updateTotals() }
        findViewById<RadioButton>(R.id.rbRetail).isEnabled = false
        findViewById<RadioButton>(R.id.rbWholesale).isEnabled = false
        editingId?.let { loadSale(it) }
        updateTotals()
        findViewById<Button>(R.id.btnSaveSale).setOnClickListener { saveSale() }
    }

    private fun chooseDate() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            dueDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
            dueDateButton.text = dueDate
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun loadSale(id: Long) {
        val existing = db.find("sales", id) ?: return
        clientSpinner.setSelection(clients.indexOfFirst { it["id"] == existing["client_id"] }.coerceAtLeast(0))
        productSpinner.setSelection(products.indexOfFirst { it["id"] == existing["product_id"] }.coerceAtLeast(0))
        quantity.setText(existing["quantity"].orEmpty())
        if (existing["payment_type"] == "CREDIT") findViewById<RadioButton>(R.id.rbCreditPayment).isChecked = true
        else findViewById<RadioButton>(R.id.rbCashPayment).isChecked = true
        delivered.isChecked = existing["is_delivered"] == "1"
        dueDate = existing["due_date"].orEmpty()
        if (dueDate.isNotBlank()) dueDateButton.text = dueDate
    }

    private fun updateTotals() {
        val product = products.getOrNull(productSpinner.selectedItemPosition)
        val count = quantity.text.toString().toIntOrNull() ?: 0
        val unit = product?.get(if (count >= 4) "wholesale_price" else "retail_price")?.toDoubleOrNull() ?: 0.0
        price.setText(if (unit > 0) unit.toString() else "")
        findViewById<RadioButton>(R.id.rbWholesale).isChecked = count >= 4
        findViewById<RadioButton>(R.id.rbRetail).isChecked = count < 4
        val totalValue = unit * count
        val isCredit = findViewById<RadioButton>(R.id.rbCreditPayment).isChecked
        val paid = editingId?.let { db.totalPayments(it) } ?: 0.0
        total.text = "Total: ₡${"%.2f".format(Locale.US, totalValue)}"
        firstPayment.text = if (isCredit) "Recorded payments: ₡${"%.2f".format(Locale.US, paid)}" else "Cash payment: ₡${"%.2f".format(Locale.US, totalValue)}"
        balance.text = "Balance: ₡${"%.2f".format(Locale.US, if (isCredit) totalValue - paid else 0.0)}"
    }

    private fun saveSale() {
        try {
            val client = clients.getOrNull(clientSpinner.selectedItemPosition) ?: error("Register a client first")
            val product = products.getOrNull(productSpinner.selectedItemPosition) ?: error("Register a product first")
            val count = quantity.text.toString().toIntOrNull() ?: error("Enter a valid quantity")
            require(count > 0) { "Quantity must be positive" }
            val unit = product.getValue(if (count >= 4) "wholesale_price" else "retail_price").toDouble()
            val amount = unit * count
            val credit = findViewById<RadioButton>(R.id.rbCreditPayment).isChecked
            require(!credit || dueDate.isNotBlank()) { "Choose a due date for credit sales" }
            val previous = editingId?.let { db.find("sales", it) }
            val paid = editingId?.let { db.totalPayments(it) } ?: 0.0
            require(!credit || paid <= amount + 0.00001) { "Recorded payments exceed this total" }
            require(credit || paid == 0.0) { "Cannot change a sale with payments to CASH" }
            val fields = mapOf(
                "client_id" to client.getValue("id"), "product_id" to product.getValue("id"),
                "quantity" to count.toString(), "unit_price" to unit.toString(), "total" to amount.toString(),
                "payment_type" to if (credit) "CREDIT" else "CASH",
                "first_payment" to "0", "remaining_balance" to (if (credit) amount - paid else 0.0).toString(),
                "sale_date" to (previous?.get("sale_date") ?: today),
                "due_date" to if (credit) dueDate else "", "delivery_date" to (previous?.get("delivery_date") ?: ""),
                "status" to if (!credit || amount <= paid) "PAID" else "PENDING",
                "is_delivered" to if (delivered.isChecked) "1" else "0",
                "notes" to (previous?.get("notes") ?: "")
            )
            val existing = editingId
            if (existing == null) persist(null, fields)
            else AlertDialog.Builder(this).setTitle("Confirm update")
                .setMessage("Update sale #$existing?")
                .setPositiveButton("Update") { _, _ -> persist(existing, fields) }
                .setNegativeButton("Cancel", null).show()
        } catch (error: Exception) { showError(error.message ?: "Unable to save sale") }
    }

    private fun persist(id: Long?, values: Map<String, String>) {
        try {
            db.saveSale(id, values)
            Toast.makeText(this, "Sale saved", Toast.LENGTH_SHORT).show()
            finish()
        } catch (error: Exception) { showError(error.message ?: "Unable to save sale") }
    }
    private fun showError(message: String) {
        AlertDialog.Builder(this).setTitle("Validation").setMessage(message).setPositiveButton("OK", null).show()
    }
}

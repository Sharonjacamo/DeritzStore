package com.deritzstore.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.ScrollView
import com.deritzstore.app.task6.StoreManagementActivity
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.deritzstore.app.domain.model.Product
import com.deritzstore.app.media.PhotoStorage

/** Product CRUD form using the existing XML, Room repository, camera, and gallery. */
class ProductActivity : AppCompatActivity() {
    private lateinit var name: EditText
    private lateinit var brand: EditText
    private lateinit var size: EditText
    private lateinit var color: EditText
    private lateinit var retail: EditText
    private lateinit var wholesale: EditText
    private lateinit var stock: EditText
    private lateinit var description: EditText
    private lateinit var photoPreview: ImageView
    private var currentPhoto: String? = null
    private var pendingCameraUri: Uri? = null
    private var editingId = 0

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            currentPhoto = pendingCameraUri?.toString()
            PhotoStorage.display(this, photoPreview, currentPhoto)
        }
    }
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { selected ->
        if (selected != null) {
            try {
                currentPhoto = PhotoStorage.importGalleryPhoto(this, selected).toString()
                PhotoStorage.display(this, photoPreview, currentPhoto)
            } catch (error: Exception) {
                notifyError(error.message ?: "Unable to import photo")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        StoreData.initialize(applicationContext)
        setContentView(R.layout.activity_product)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        pendingCameraUri = savedInstanceState?.getString("cameraUri")?.let(Uri::parse)
        currentPhoto = savedInstanceState?.getString("currentPhoto")
        name = findViewById(R.id.etProductName)
        brand = findViewById(R.id.etBrand)
        size = findViewById(R.id.etSize)
        color = findViewById(R.id.etColor)
        retail = findViewById(R.id.etRetailPrice)
        wholesale = findViewById(R.id.etWholesalePrice)
        stock = findViewById(R.id.etStock)
        description = findViewById(R.id.etDescription)
        photoPreview = findViewById(R.id.ivProductPhoto)
        editingId = intent.getIntExtra("productId", 0)
        if (editingId > 0) {
            val existing = StoreData.repository.getProductById(editingId)
            if (existing == null) {
                notifyError("Product not found")
                finish()
                return
            }
            name.setText(existing.name)
            brand.setText(existing.brand)
            size.setText(existing.size.toString())
            color.setText(existing.color)
            retail.setText(existing.retailPrice.toString())
            wholesale.setText(existing.wholesalePrice.toString())
            stock.setText(existing.stock.toString())
            description.setText(existing.description)
            currentPhoto = savedInstanceState?.getString("currentPhoto") ?: existing.imageUri
        }
        PhotoStorage.display(this, photoPreview, currentPhoto)
        photoPreview.setOnClickListener { galleryLauncher.launch("image/*") }
        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            try {
                pendingCameraUri = PhotoStorage.newCameraPhoto(this)
                cameraLauncher.launch(checkNotNull(pendingCameraUri))
            } catch (error: Exception) { notifyError(error.message ?: "Cannot open camera") }
        }
        findViewById<Button>(R.id.btnChooseGallery).setOnClickListener { galleryLauncher.launch("image/*") }
        findViewById<Button>(R.id.btnSaveProduct).setOnClickListener { saveProduct() }
        // Keep the original product form and open the matching product list on demand.
        val productContainer = findViewById<ScrollView>(R.id.main).getChildAt(0) as LinearLayout
        val listButton = Button(this).apply {
            text = "View and manage products"
            isAllCaps = false
            setTextColor(Color.rgb(31, 48, 84))
            background = GradientDrawable().apply {
                setColor(Color.rgb(226, 236, 255))
                cornerRadius = resources.displayMetrics.density * 16
            }
            setOnClickListener {
                startActivity(Intent(this@ProductActivity, StoreManagementActivity::class.java)
                    .putExtra("module", "products"))
            }
        }
        productContainer.addView(listButton)

    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("cameraUri", pendingCameraUri?.toString())
        outState.putString("currentPhoto", currentPhoto)
        super.onSaveInstanceState(outState)
    }

    private fun saveProduct() {
        val productName = name.text.toString().trim()
        val productBrand = brand.text.toString().trim()
        val productColor = color.text.toString().trim()
        val sizeValue = size.text.toString().trim().toIntOrNull()
        val retailValue = retail.text.toString().trim().toDoubleOrNull()
        val wholesaleValue = wholesale.text.toString().trim().toDoubleOrNull()
        val stockValue = stock.text.toString().trim().toIntOrNull()
        if (productName.isBlank() || productBrand.isBlank() || productColor.isBlank() ||
            sizeValue == null || sizeValue <= 0 || retailValue == null || retailValue < 0 || !retailValue.isFinite() ||
            wholesaleValue == null || wholesaleValue < 0 || !wholesaleValue.isFinite() || stockValue == null || stockValue < 0) {
            notifyError("Complete name, brand, color, positive size, prices and nonnegative stock")
            return
        }
        val product = Product(
            id = editingId,
            name = productName,
            brand = productBrand,
            size = sizeValue,
            color = productColor,
            retailPrice = retailValue,
            wholesalePrice = wholesaleValue,
            stock = stockValue,
            imageUri = currentPhoto,
            description = description.text.toString().trim(),
            isAvailable = true
        )
        if (editingId > 0) {
            AlertDialog.Builder(this)
                .setTitle("Confirm update")
                .setMessage("Update this product?")
                .setPositiveButton("Update") { _, _ -> persist(product) }
                .setNegativeButton("Cancel", null).show()
        } else persist(product)
    }

    private fun persist(product: Product) {
        try {
            if (editingId > 0) StoreData.repository.updateProduct(product)
            else StoreData.repository.addProduct(product)
            Toast.makeText(this, "Product saved", Toast.LENGTH_SHORT).show()
            finish()
        } catch (error: Exception) { notifyError(error.message ?: "Cannot save product") }
    }

    private fun notifyError(message: String) {
        AlertDialog.Builder(this).setTitle("Validation").setMessage(message)
            .setPositiveButton("OK", null).show()
    }
}

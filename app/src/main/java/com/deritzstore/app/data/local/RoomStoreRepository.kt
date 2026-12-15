package com.deritzstore.app.data.local

import android.content.Context
import com.deritzstore.app.domain.repository.IStoreRepository
import com.deritzstore.app.domain.model.*

/** Adapter for existing DeritzStore ViewModels and Activities. */
class RoomStoreRepository(context: Context) : IStoreRepository {
    private val gateway = RoomStoreGateway(context)
    private fun id(i: Int): Long = i.toLong()
    private fun bool(s: String?) = s == "1" || s.equals("true", true)
    private fun Map<String, String>.str(k: String) = this[k].orEmpty()
    private fun Map<String, String>.num(k: String) = str(k).toIntOrNull() ?: 0
    private fun Map<String, String>.money(k: String) = str(k).toDoubleOrNull() ?: 0.0
    private fun Map<String, String>.nullableDouble(k: String) = str(k).toDoubleOrNull()
    private fun Map<String, String>.bool(k: String) = bool(this[k])

    private fun client(e: Map<String, String>) = Client(
        id = e.num("id"), fullName = e.str("full_name"), phone = e.str("phone"),
        email = e.str("email"), address = e.str("address"), notes = e.str("notes"),
        isActive = e.bool("is_active"), latitude = e.nullableDouble("latitude"), longitude = e.nullableDouble("longitude")
    )
    private fun clientValues(e: Client) = mapOf("full_name" to e.fullName, "phone" to e.phone,
        "email" to e.email, "address" to e.address, "notes" to e.notes,
        "is_active" to if (e.isActive) "1" else "0", "latitude" to (e.latitude?.toString() ?: ""),
        "longitude" to (e.longitude?.toString() ?: ""))
    override fun addClient(client: Client) { gateway.save("clients", null, clientValues(client)) }
    override fun getClients(): List<Client> = gateway.list("clients").map(::client)
    override fun getClientById(id: Int): Client? = gateway.find("clients", id(id))?.let(::client)
    override fun updateClient(client: Client) { gateway.save("clients", id(client.id), clientValues(client)) }
    override fun deleteClient(id: Int) {
        require(gateway.list("sales").none { it["client_id"] == id.toString() }) { "Client has registered sales" }
        gateway.delete("clients", id(id))
    }

    private fun product(e: Map<String, String>) = Product(
        id = e.num("id"), name = e.str("name"), brand = e.str("brand"), size = e.num("size"),
        color = e.str("color"), retailPrice = e.money("retail_price"), wholesalePrice = e.money("wholesale_price"),
        stock = e.num("stock"), imageUri = e.str("image_uri").ifBlank { null },
        description = e.str("description"), isAvailable = e.bool("is_available")
    )
    private fun productValues(e: Product) = mapOf("name" to e.name,"brand" to e.brand,
        "size" to e.size.toString(),"color" to e.color,"retail_price" to e.retailPrice.toString(),
        "wholesale_price" to e.wholesalePrice.toString(),"stock" to e.stock.toString(),
        "image_uri" to (e.imageUri ?: ""),"description" to e.description,
        "is_available" to if(e.isAvailable) "1" else "0")
    override fun addProduct(product: Product) {gateway.save("products",null,productValues(product))}
    override fun getProducts(): List<Product> = gateway.list("products").map(::product)
    override fun getProductById(id: Int): Product? = gateway.find("products", id(id))?.let(::product)
    override fun updateProduct(product: Product) {gateway.save("products",id(product.id),productValues(product))}
    override fun deleteProduct(id: Int) {gateway.delete("products",id(id))}

    private fun sale(e: Map<String, String>) = Sale(
        id=e.num("id"),clientId=e.num("client_id"),productId=e.num("product_id"),quantity=e.num("quantity"),
        saleType= if((e.str("quantity").toIntOrNull() ?: 0) >= 4) SaleType.WHOLESALE else SaleType.RETAIL,
        unitPrice=e.money("unit_price"),totalAmount=e.money("total"),firstPayment=e.money("first_payment"),
        remainingBalance=e.money("remaining_balance"),saleDate=e.str("sale_date"),deliveryDate=e.str("delivery_date"),
        dueDate=e.str("due_date"),status=runCatching { SaleStatus.valueOf(e.str("status")) }.getOrDefault(SaleStatus.PENDING),
        isDelivered=e.bool("is_delivered"),notes=e.str("notes")
    )
    private fun saleValues(e: Sale)=mapOf("client_id" to e.clientId.toString(),"product_id" to e.productId.toString(),
        "quantity" to e.quantity.toString(),"unit_price" to e.unitPrice.toString(),"total" to e.totalAmount.toString(),
        "payment_type" to if(e.remainingBalance>0) "CREDIT" else "CASH", "first_payment" to e.firstPayment.toString(),
        "remaining_balance" to e.remainingBalance.toString(),"sale_date" to e.saleDate,
        "delivery_date" to e.deliveryDate,"due_date" to e.dueDate,"status" to e.status.name,
        "is_delivered" to if(e.isDelivered) "1" else "0","notes" to e.notes)
    override fun addSale(sale:Sale) {gateway.saveSale(null,saleValues(sale))}
    override fun getSales():List<Sale> =gateway.list("sales").map(::sale)
    override fun getSaleById(id:Int):Sale?=gateway.find("sales",id(id))?.let(::sale)
    override fun updateSale(sale:Sale){gateway.saveSale(id(sale.id),saleValues(sale))}
    override fun deleteSale(id:Int){gateway.deleteSale(id(id))}

    private fun payment(e: Map<String,String>) = Payment(
        id=e.num("id"),saleId=e.num("sale_id"),amount=e.money("amount"),paymentDate=e.str("payment_date"),
        paymentType=runCatching { PaymentType.valueOf(e.str("payment_type")) }.getOrDefault(PaymentType.ADDITIONAL_PAYMENT),
        paymentMethod=runCatching { PaymentMethod.valueOf(e.str("method")) }.getOrDefault(PaymentMethod.CASH),
        receiptUri=e.str("receipt_uri").ifBlank { null },notes=e.str("notes")
    )
    private fun paymentValues(e:Payment)=mapOf("sale_id" to e.saleId.toString(),"amount" to e.amount.toString(),
        "payment_date" to e.paymentDate,"method" to e.paymentMethod.name,"payment_type" to e.paymentType.name,
        "receipt_uri" to (e.receiptUri?:""),"notes" to e.notes)
    override fun addPayment(payment:Payment){gateway.save("payments",null,paymentValues(payment))}
    override fun getPayments():List<Payment> =gateway.list("payments").map(::payment)
    override fun getPaymentsBySale(saleId:Int):List<Payment> =getPayments().filter { it.saleId==saleId }
    override fun updatePayment(payment:Payment){gateway.save("payments",id(payment.id),paymentValues(payment))}
    override fun deletePayment(id:Int){gateway.delete("payments",id(id))}

    private fun delivery(e:Map<String,String>)=Delivery(
        id=e.num("id"),saleId=e.num("sale_id"),clientId=e.num("client_id"),address=e.str("address"),
        latitude=e.nullableDouble("latitude"),longitude=e.nullableDouble("longitude"),
        scheduledDate=e.str("scheduled_date"),deliveredDate=e.str("delivered_date").ifBlank { null },
        status=runCatching { DeliveryStatus.valueOf(e.str("status")) }.getOrDefault(DeliveryStatus.PENDING),
        notes=e.str("notes")
    )
    private fun deliveryValues(e:Delivery)=mapOf("sale_id" to e.saleId.toString(),"client_id" to e.clientId.toString(),
        "address" to e.address,"latitude" to (e.latitude?.toString()?:""),
        "longitude" to (e.longitude?.toString()?:""),"scheduled_date" to e.scheduledDate,
        "delivered_date" to (e.deliveredDate?:""),"status" to e.status.name,"notes" to e.notes)
    override fun addDelivery(delivery:Delivery){gateway.save("deliveries",null,deliveryValues(delivery))}
    override fun getDeliveries():List<Delivery> =gateway.list("deliveries").map(::delivery)
    override fun getDeliveryById(id:Int):Delivery?=gateway.find("deliveries",id(id))?.let(::delivery)
    override fun updateDelivery(delivery:Delivery){gateway.save("deliveries",id(delivery.id),deliveryValues(delivery))}
    override fun deleteDelivery(id:Int){gateway.delete("deliveries",id(id))}
}

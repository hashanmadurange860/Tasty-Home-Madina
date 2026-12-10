package com.tastyhomemadina.ordermanager

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MenuFood(val name: String, val price: Double)

data class FoodOrder(
    val id: Long, var customer: String, var phone: String, var source: String,
    var items: String, var amount: Double, var cost: Double, var delivery: Double,
    var status: String, val created: Long
)

class MainActivity : Activity() {
    private val orders = mutableListOf<FoodOrder>()
    private val menuItems = mutableListOf<MenuFood>()
    private val selectedItems = linkedMapOf<String, Int>()
    private lateinit var root: LinearLayout
    private lateinit var prefs: android.content.SharedPreferences
    private var sinhala = false
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private fun t(en: String, si: String) = if (sinhala) si else en

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("orders", MODE_PRIVATE)
        sinhala = prefs.getBoolean("sinhala", false)
        load()
        loadMenu()
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float = 16f, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(0xFF202020.toInt())
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(dp(4), dp(7), dp(4), dp(7))
        }
    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply { text = label; setOnClickListener { action() } }
    private fun field(hint: String, number: Boolean = false): EditText =
        EditText(this).apply {
            this.hint = hint
            textSize = 16f
            if (number) inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine(false)
        }
    private fun setup(title: String) {
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        scroll.addView(root)
        setContentView(scroll)
        root.addView(text("🍲 TASTY HOME MADINA KITCHEN", 21f, true))
        root.addView(text(title, 18f, true))
    }
    private fun addGap() { root.addView(View(this), LinearLayout.LayoutParams(1, dp(8))) }

    private fun showHome() {
        setup(t("Order Manager", "ඇණවුම් කළමනාකරණය"))
        val lang = button(if (sinhala) "English" else "සිංහල") {
            sinhala = !sinhala; prefs.edit().putBoolean("sinhala", sinhala).apply(); showHome()
        }
        root.addView(lang)
        val today = orders.filter { sameDay(it.created, System.currentTimeMillis()) }
        val completed = today.filter { it.status == "Completed" }
        val sales = completed.sumOf { it.amount + it.delivery }
        val costs = completed.sumOf { it.cost }
        root.addView(text("${t("Today's orders", "අද ඇණවුම්")}: ${today.size}    ${t("Completed", "සම්පූර්ණයි")}: ${completed.size}", 16f, true))
        root.addView(text("${t("Completed sales", "සම්පූර්ණ විකුණුම්")}: Rs. ${money(sales)}", 17f, true))
        root.addView(text("${t("Estimated profit", "ඇස්තමේන්තු ලාභය")}: Rs. ${money(sales-costs)}", 16f))
        root.addView(text(t("Profit is estimated from the cost you enter for each order.", "ලාභය ගණනය කරන්නේ ඔබ ඇතුළත් කරන වියදම අනුවයි."), 12f))
        addGap()
        root.addView(button("＋  ${t("Add new order", "නව ඇණවුමක් එක් කරන්න")}") { showAdd() })
        root.addView(button("▤  ${t("All orders", "සියලු ඇණවුම්")}") { showOrders() })
        root.addView(button("🍽  ${t("Manage food menu", "කෑම මෙනුව කළමනාකරණය")}") { showMenu() })
        root.addView(button("📅  ${t("Daily report", "දෛනික වාර්තාව")}") { showReport() })
        root.addView(button("↗  ${t("Backup / Export", "Backup / Export")}") { exportBackup() })
        root.addView(text(t("Recent orders", "මෑත ඇණවුම්"), 18f, true))
        orders.sortedByDescending { it.created }.take(5).forEach { root.addView(orderCard(it, false)) }
    }

    private fun showAdd() {
        selectedItems.clear()
        setup(t("Add order", "ඇණවුමක් එක් කරන්න"))
        val customer = field(t("Customer name", "පාරිභෝගික නම"))
        val phone = field(t("Phone number (optional)", "දුරකථන අංකය (අත්‍යවශ්‍ය නැත)"))
        val source = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("WhatsApp", "Call")) }
        val delivery = field(t("Delivery fee (LKR)", "Delivery ගාස්තුව (රු.)"), true)
        val cost = field(t("Food / packaging cost (for profit)", "කෑම / ඇසුරුම් වියදම (ලාභය සඳහා)"), true)
        root.addView(text(t("Customer", "පාරිභෝගිකයා"))); root.addView(customer)
        root.addView(text(t("Phone", "දුරකථනය"))); root.addView(phone)
        root.addView(text(t("Order source", "ඇණවුම ලැබුණු ආකාරය"))); root.addView(source)
        root.addView(text(t("Select food items", "කෑම වර්ග තෝරන්න"), 18f, true))
        if (menuItems.isEmpty()) {
            root.addView(text(t("Your menu is empty. Add food items first.", "මෙනුවේ තවම කෑම නැහැ. මුලින් කෑම එක් කරන්න.")))
            root.addView(button(t("Manage food menu", "කෑම මෙනුවට යන්න")) { showMenu() })
        } else {
            val names = menuItems.map { "${it.name} — Rs. ${money(it.price)}" }
            val picker = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, names) }
            val qty = field(t("Quantity", "ප්‍රමාණය"), true).apply { setText("1") }
            val summary = text(t("Selected items will appear here.", "තෝරාගත් කෑම මෙතැන පෙන්වයි."))
            val totalText = text("${t("Food total", "කෑම මුළු එකතුව")}: Rs. 0.00", 17f, true)
            root.addView(text(t("Food item", "කෑම වර්ගය"))); root.addView(picker)
            root.addView(text(t("Quantity", "ප්‍රමාණය"))); root.addView(qty)
            root.addView(button(t("＋ Add selected item", "＋ තෝරාගත් කෑම එක් කරන්න")) {
                val q = qty.text.toString().toIntOrNull()
                if (q == null || q < 1) {
                    AlertDialog.Builder(this).setMessage(t("Enter a valid quantity.", "නිවැරදි ප්‍රමාණයක් ඇතුළත් කරන්න.")).setPositiveButton("OK", null).show()
                } else {
                    val item = menuItems[picker.selectedItemPosition]
                    selectedItems[item.name] = (selectedItems[item.name] ?: 0) + q
                    summary.text = selectedItems.entries.joinToString("\n") { (name, count) ->
                        val price = menuItems.find { it.name == name }?.price ?: 0.0
                        "$name x $count = Rs. ${money(price * count)}"
                    }
                    val total = selectedItems.entries.sumOf { (name, count) -> (menuItems.find { it.name == name }?.price ?: 0.0) * count }
                    totalText.text = "${t("Food total", "කෑම මුළු එකතුව")}: Rs. ${money(total)}"
                }
            })
            root.addView(text(t("Order items", "ඇණවුමේ කෑම"), 16f, true))
            root.addView(summary)
            root.addView(totalText)
        }
        root.addView(text(t("Delivery fee", "Delivery ගාස්තුව"))); root.addView(delivery)
        root.addView(text(t("Your cost (optional, for profit estimate)", "ඔබේ වියදම (ලාභය ඇස්තමේන්තු කිරීමට)"))); root.addView(cost)
        root.addView(button(t("Save order", "ඇණවුම සුරකින්න")) {
            val foodTotal = selectedItems.entries.sumOf { (name, count) -> (menuItems.find { it.name == name }?.price ?: 0.0) * count }
            val itemDescription = selectedItems.entries.joinToString(", ") { (name, count) -> "$name x $count" }
            if (customer.text.isBlank() || selectedItems.isEmpty()) {
                AlertDialog.Builder(this).setMessage(t("Enter customer name and select at least one food item.", "පාරිභෝගික නම සහ අවම වශයෙන් එක් කෑමක් තෝරන්න.")).setPositiveButton("OK", null).show()
            } else {
                orders.add(FoodOrder(System.currentTimeMillis(), customer.text.toString(), phone.text.toString(),
                    source.selectedItem.toString(), itemDescription, foodTotal,
                    cost.text.toString().toDoubleOrNull() ?: 0.0,
                    delivery.text.toString().toDoubleOrNull() ?: 0.0, "Pending", System.currentTimeMillis()))
                save(); showHome()
            }
        })
        root.addView(button(t("Cancel", "අවලංගු කරන්න")) { showHome() })
    }

    private fun showMenu() {
        setup(t("Manage food menu", "කෑම මෙනුව කළමනාකරණය"))
        root.addView(text(t("Add food item", "අලුත් කෑමක් එක් කරන්න"), 18f, true))
        val itemName = field(t("Food name (e.g. Fish Rice & Curry)", "කෑමේ නම (උදා: Fish Rice & Curry)"))
        val itemPrice = field(t("Selling price (LKR)", "විකුණුම් මිල (රු.)"), true)
        root.addView(itemName); root.addView(itemPrice)
        root.addView(button(t("Save food item", "කෑම සුරකින්න")) {
            val price = itemPrice.text.toString().toDoubleOrNull()
            if (itemName.text.isBlank() || price == null || price < 0 || menuItems.any { it.name.equals(itemName.text.toString().trim(), true) }) {
                AlertDialog.Builder(this).setMessage(t("Enter a unique food name and valid price.", "වෙනස් කෑම නමක් සහ නිවැරදි මිලක් ඇතුළත් කරන්න.")).setPositiveButton("OK", null).show()
            } else {
                menuItems.add(MenuFood(itemName.text.toString().trim(), price))
                saveMenu(); showMenu()
            }
        })
        root.addView(text(t("Your food menu", "ඔබේ කෑම මෙනුව"), 18f, true))
        if (menuItems.isEmpty()) root.addView(text(t("No menu items yet.", "තවම කෑම එක් කරලා නැහැ.")))
        menuItems.forEach { item ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(text("${item.name} — Rs. ${money(item.price)}", 15f), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button(t("Delete", "මකන්න")) {
                AlertDialog.Builder(this).setMessage(t("Remove this menu item?", "මෙම කෑම මෙනුවෙන් ඉවත් කරන්නද?"))
                    .setNegativeButton(t("Cancel", "එපා"), null)
                    .setPositiveButton(t("Delete", "මකන්න")) { _, _ -> menuItems.remove(item); saveMenu(); showMenu() }.show()
            })
            root.addView(row)
        }
        root.addView(button(t("Back", "ආපසු")) { showHome() })
    }

    private fun saveMenu() {
        val arr = JSONArray()
        menuItems.forEach { item -> arr.put(JSONObject().apply { put("name", item.name); put("price", item.price) }) }
        prefs.edit().putString("menu", arr.toString()).apply()
    }
    private fun loadMenu() {
        try {
            val arr = JSONArray(prefs.getString("menu", "[]"))
            for (i in 0 until arr.length()) {
                val x = arr.getJSONObject(i)
                menuItems.add(MenuFood(x.getString("name"), x.getDouble("price")))
            }
        } catch (_: Exception) { }
        if (menuItems.isEmpty()) {
            menuItems.add(MenuFood("Fish Rice & Curry", 300.0))
            menuItems.add(MenuFood("Dry Fish Rice & Curry", 200.0))
            saveMenu()
        }
    }

    private fun showOrders() {
        setup(t("All orders", "සියලු ඇණවුම්"))
        root.addView(button(t("＋ Add order", "＋ ඇණවුමක් එක් කරන්න")) { showAdd() })
        if (orders.isEmpty()) root.addView(text(t("No orders yet.", "තවම ඇණවුම් නැත.")))
        orders.sortedByDescending { it.created }.forEach { root.addView(orderCard(it, true)) }
        root.addView(button(t("Back", "ආපසු")) { showHome() })
    }

    private fun orderCard(o: FoodOrder, actions: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(0xFFF2F0EB.toInt())
        }
        box.addView(text("${o.customer}  •  ${o.status}", 16f, true))
        box.addView(text("${o.source}  |  ${dateFmt.format(Date(o.created))}"))
        box.addView(text(o.items))
        box.addView(text("Rs. ${money(o.amount + o.delivery)}  (Food: ${money(o.amount)} + Delivery: ${money(o.delivery)})", 15f, true))
        if (o.phone.isNotBlank()) box.addView(text(o.phone))
        if (actions) {
            val statuses = listOf("Pending", "Preparing", "Ready", "Completed")
            val spinner = Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, statuses)
                setSelection(statuses.indexOf(o.status).coerceAtLeast(0))
            }
            box.addView(text(t("Update status", "තත්ත්වය වෙනස් කරන්න")))
            box.addView(spinner)
            spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (o.status != statuses[position]) { o.status = statuses[position]; save() }
                }
            }
            box.addView(button(t("Share bill", "Bill එක Share කරන්න")) { shareBill(o) })
            box.addView(button(t("Delete order", "ඇණවුම මකන්න")) {
                AlertDialog.Builder(this@MainActivity).setMessage(t("Delete this order?", "මෙම ඇණවුම මකන්නද?"))
                    .setNegativeButton(t("Cancel", "එපා"), null)
                    .setPositiveButton(t("Delete", "මකන්න")) { _, _ -> orders.removeAll { it.id == o.id }; save(); showOrders() }.show()
            })
        }
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(5), 0, dp(5)); addView(box) }
        return outer
    }

    private fun showReport() {
        setup(t("Daily report", "දෛනික වාර්තාව"))
        val today = orders.filter { sameDay(it.created, System.currentTimeMillis()) }
        val done = today.filter { it.status == "Completed" }
        val pending = today.filter { it.status != "Completed" }
        root.addView(text("${t("Date", "දිනය")}: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())}"))
        root.addView(text("${t("Total orders", "මුළු ඇණවුම්")}: ${today.size}", 18f, true))
        root.addView(text("${t("Completed", "සම්පූර්ණයි")}: ${done.size}"))
        root.addView(text("${t("Still active", "තවම අවසන් නැත")}: ${pending.size}"))
        root.addView(text("${t("Sales (completed)", "විකුණුම් (සම්පූර්ණයි)")}: Rs. ${money(done.sumOf { it.amount + it.delivery })}", 18f, true))
        root.addView(text("${t("Estimated profit", "ඇස්තමේන්තු ලාභය")}: Rs. ${money(done.sumOf { it.amount + it.delivery - it.cost })}"))
        root.addView(button(t("Share daily report", "දෛනික වාර්තාව Share කරන්න")) {
            val report = buildString {
                append("Tasty Home Madina Kitchen\n")
                append("Daily report: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())}\n")
                append("Orders: ${today.size}\nCompleted: ${done.size}\nActive: ${pending.size}\n")
                append("Completed sales: Rs. ${money(done.sumOf { it.amount + it.delivery })}\n")
                append("Estimated profit: Rs. ${money(done.sumOf { it.amount + it.delivery - it.cost })}")
            }
            shareText(report)
        })
        root.addView(button(t("Back", "ආපසු")) { showHome() })
    }

    private fun shareBill(o: FoodOrder) {
        val msg = "Tasty Home Madina Kitchen\nOrder: ${o.customer}\nItems: ${o.items}\nFood: Rs. ${money(o.amount)}\nDelivery: Rs. ${money(o.delivery)}\nTotal: Rs. ${money(o.amount+o.delivery)}\nStatus: ${o.status}"
        shareText(msg)
    }
    private fun shareText(msg: String) {
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }
        startActivity(Intent.createChooser(i, t("Share using", "Share කරන්න")))
    }
    private fun exportBackup() {
        val arr = JSONArray()
        orders.forEach { o -> arr.put(JSONObject().apply {
            put("id", o.id); put("customer", o.customer); put("phone", o.phone); put("source", o.source)
            put("items", o.items); put("amount", o.amount); put("cost", o.cost); put("delivery", o.delivery)
            put("status", o.status); put("created", o.created)
        }) }
        shareText(arr.toString(2))
    }
    private fun sameDay(a: Long, b: Long): Boolean =
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(a)) ==
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(b))
    private fun money(n: Double) = String.format(Locale.US, "%,.2f", n)
    private fun save() {
        val arr = JSONArray()
        orders.forEach { o -> arr.put(JSONObject().apply {
            put("id",o.id); put("customer",o.customer); put("phone",o.phone); put("source",o.source)
            put("items",o.items); put("amount",o.amount); put("cost",o.cost); put("delivery",o.delivery)
            put("status",o.status); put("created",o.created)
        }) }
        prefs.edit().putString("data", arr.toString()).apply()
    }
    private fun load() {
        try {
            val arr = JSONArray(prefs.getString("data", "[]"))
            for (i in 0 until arr.length()) {
                val x = arr.getJSONObject(i)
                orders.add(FoodOrder(x.getLong("id"), x.getString("customer"), x.optString("phone"),
                    x.optString("source","Call"), x.getString("items"), x.getDouble("amount"),
                    x.optDouble("cost",0.0), x.optDouble("delivery",0.0), x.optString("status","Pending"),
                    x.getLong("created")))
            }
        } catch (_: Exception) { }
    }
}

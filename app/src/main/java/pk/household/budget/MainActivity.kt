package pk.household.budget

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.NumberFormat
import java.util.Locale

private class BudgetDb(activity: Activity) : SQLiteOpenHelper(activity, "household_budget.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, kind TEXT NOT NULL, account TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE instalments (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, principal REAL NOT NULL, markup REAL NOT NULL, fees REAL NOT NULL, count INTEGER NOT NULL, paid_count INTEGER NOT NULL DEFAULT 0, next_due TEXT)")
        db.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, kind TEXT NOT NULL)")
        listOf("Groceries","Utilities","Rent","Fuel","Transport","Medical","Education","Shopping","Dining","Home","Other").forEach {
            val v = ContentValues().apply { put("name", it); put("kind", "Expense") }; db.insert("categories", null, v)
        }
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun addTransaction(title: String, category: String, amount: Double, kind: String, account: String) {
        val v = ContentValues().apply { put("title", title); put("category", category); put("amount", amount); put("kind", kind); put("account", account); put("created_at", System.currentTimeMillis()) }
        writableDatabase.insert("transactions", null, v)
    }
    fun totals(): Pair<Double,Double> {
        fun sum(kind: String): Double = readableDatabase.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind=?", arrayOf(kind)).use { if (it.moveToFirst()) it.getDouble(0) else 0.0 }
        return Pair(sum("Income"), sum("Expense"))
    }
    fun recent(): List<Array<String>> {
        val out = mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT title,category,amount,kind,account FROM transactions ORDER BY created_at DESC LIMIT 100", null).use { c ->
            while (c.moveToNext()) out.add(arrayOf(c.getString(0),c.getString(1),c.getDouble(2).toString(),c.getString(3),c.getString(4)))
        }
        return out
    }
    fun addInstalment(title: String, principal: Double, markup: Double, fees: Double, count: Int) {
        val v = ContentValues().apply { put("title", title); put("principal", principal); put("markup", markup); put("fees", fees); put("count", count); put("paid_count", 0) }
        writableDatabase.insert("instalments", null, v)
    }
    fun instalments(): List<Array<String>> {
        val out = mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT title,principal,markup,fees,count,paid_count FROM instalments ORDER BY id DESC", null).use { c ->
            while(c.moveToNext()) out.add(arrayOf(c.getString(0),c.getDouble(1).toString(),c.getDouble(2).toString(),c.getDouble(3).toString(),c.getInt(4).toString(),c.getInt(5).toString()))
        }
        return out
    }
}

class MainActivity : Activity() {
    private lateinit var db: BudgetDb
    private lateinit var body: LinearLayout
    private val fmt = NumberFormat.getNumberInstance(Locale("en","PK"))
    private fun money(v: Double) = "PKR " + fmt.format(v)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = BudgetDb(this)
        showHome()
    }
    private fun base(title: String) {
        val scroll = ScrollView(this)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,32) }
        scroll.addView(body)
        setContentView(scroll)
        text(title, 26f, true)
        text("Private on-device household finance", 13f, false)
        space()
    }
    private fun text(s: String, size: Float = 16f, bold: Boolean = false) {
        body.addView(TextView(this).apply { text=s; textSize=size; if(bold) setTypeface(null, Typeface.BOLD); setPadding(0,7,0,7) })
    }
    private fun space() { body.addView(View(this), LinearLayout.LayoutParams(1,12)) }
    private fun button(label: String, action: () -> Unit) {
        body.addView(Button(this).apply { text=label; setOnClickListener { action() } })
    }
    private fun field(hint: String): EditText {
        val e = EditText(this).apply { this.hint=hint; setSingleLine(true) }
        body.addView(e); return e
    }
    private fun showHome() {
        base("Household Budget")
        val (income, expense) = db.totals()
        text("Income     " + money(income), 18f, true)
        text("Expenses  " + money(expense), 18f, true)
        text("Balance    " + money(income-expense), 22f, true)
        space()
        button("＋ Add transaction") { showAddTransaction() }
        button("▤ Transactions") { showTransactions() }
        button("▣ Instalment calculator & tracker") { showInstalments() }
        button("↻ Refresh dashboard") { showHome() }
        space()
        text("Recent transactions", 19f, true)
        db.recent().take(8).forEach { text("${it[0]} • ${it[1]}\n${it[3]} • ${money(it[2].toDouble())} • ${it[4]}") }
    }
    private fun showAddTransaction() {
        base("Add transaction")
        val title = field("Description")
        val amount = field("Amount in PKR")
        var kind = "Expense"; var category = "Groceries"; var account = "Cash"
        text("Type")
        val types = Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Expense","Income")); onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) { kind=listOf("Expense","Income")[pos] }
        } }
        body.addView(types)
        text("Category")
        val cats = listOf("Groceries","Utilities","Rent","Fuel","Transport","Medical","Education","Shopping","Dining","Home","Other")
        body.addView(Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, cats); onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) { category=cats[pos] }
        } })
        text("Paid via")
        val accounts = listOf("Cash","Bank","Credit card")
        body.addView(Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, accounts); onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) { account=accounts[pos] }
        } })
        button("Save transaction") {
            val a = amount.text.toString().toDoubleOrNull()
            if(title.text.isNullOrBlank() || a == null || a <= 0) { AlertDialog.Builder(this).setMessage("Enter a description and a valid amount.").setPositiveButton("OK",null).show() }
            else { db.addTransaction(title.text.toString(),category,a,kind,account); showHome() }
        }
        button("Cancel") { showHome() }
    }
    private fun showTransactions() {
        base("Transactions")
        db.recent().forEach { text("${it[0]}\n${it[1]} • ${it[3]} • ${it[4]}\n${money(it[2].toDouble())}") }
        button("Back") { showHome() }
    }
    private fun showInstalments() {
        base("Instalment calculator")
        text("Enter purchase details. Markup is a percentage of principal; fee is added once.")
        val title = field("Purchase / plan name")
        val principal = field("Purchase amount (PKR)")
        val rate = field("Total markup percentage")
        val fee = field("Processing / other fee (PKR)")
        val count = field("Number of instalments")
        button("Calculate and save plan") {
            val p=principal.text.toString().toDoubleOrNull()
            val r=rate.text.toString().toDoubleOrNull()
            val f=fee.text.toString().toDoubleOrNull() ?: 0.0
            val n=count.text.toString().toIntOrNull()
            if(title.text.isNullOrBlank() || p==null || p<=0 || r==null || r<0 || f<0 || n==null || n<=0) {
                AlertDialog.Builder(this).setMessage("Please enter valid values in all required fields.").setPositiveButton("OK",null).show()
            } else {
                val markup=p*r/100.0; val total=p+markup+f
                db.addInstalment(title.text.toString(),p,markup,f,n)
                AlertDialog.Builder(this).setTitle("Instalment estimate")
                    .setMessage("Principal: ${money(p)}\nMarkup: ${money(markup)}\nFees: ${money(f)}\nTotal payable: ${money(total)}\nEach instalment: ${money(total/n)}")
                    .setPositiveButton("OK") { _,_ -> showInstalments() }.show()
            }
        }
        space(); text("Saved instalment plans",19f,true)
        db.instalments().forEach { row ->
            val total=row[1].toDouble()+row[2].toDouble()+row[3].toDouble()
            text("${row[0]}\nTotal ${money(total)} • ${row[4]} instalments • ${row[5]} paid\nEach: ${money(total/row[4].toInt())}")
        }
        button("Back") { showHome() }
    }
}

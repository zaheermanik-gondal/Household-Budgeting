package pk.household.budget

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private object C {
 const val ink=0xFF30343B.toInt(); const val muted=0xFF667085.toInt(); const val green=0xFF174C43.toInt()
 const val green2=0xFF236B5B.toInt(); const val mint=0xFFE3F2EC.toInt(); const val bg=0xFFF4F7F5.toInt()
 const val white=0xFFFFFFFF.toInt(); const val line=0xFFE7ECE9.toInt(); const val red=0xFFD65B55.toInt()
}
private class BudgetDb(a:Activity):SQLiteOpenHelper(a,"household_budget.db",null,1){
 override fun onCreate(d:SQLiteDatabase){
  d.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,category TEXT NOT NULL,amount REAL NOT NULL,kind TEXT NOT NULL,account TEXT NOT NULL,created_at INTEGER NOT NULL)")
  d.execSQL("CREATE TABLE instalments (id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,principal REAL NOT NULL,markup REAL NOT NULL,fees REAL NOT NULL,count INTEGER NOT NULL,paid_count INTEGER NOT NULL DEFAULT 0,next_due TEXT)")
  d.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE,kind TEXT NOT NULL)")
  listOf("Groceries","Utilities","Rent","Fuel","Transport","Medical","Education","Shopping","Dining","Home","Other").forEach{val v=ContentValues().apply{put("name",it);put("kind","Expense")};d.insert("categories",null,v)}
 }
 override fun onUpgrade(d:SQLiteDatabase,o:Int,n:Int){}
 private fun start():Long=Calendar.getInstance().apply{set(Calendar.DAY_OF_MONTH,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
 fun add(t:String,c:String,a:Double,k:String,ac:String){val v=ContentValues().apply{put("title",t);put("category",c);put("amount",a);put("kind",k);put("account",ac);put("created_at",System.currentTimeMillis())};writableDatabase.insert("transactions",null,v)}
 fun totals():Pair<Double,Double>{
  fun s(k:String):Double { return readableDatabase.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind=? AND created_at>=?",arrayOf(k,start().toString())).use{if(it.moveToFirst())it.getDouble(0)else 0.0} }
  return Pair(s("Income"),s("Expense"))
 }
 fun recent():List<Array<String>>{val out=mutableListOf<Array<String>>();readableDatabase.rawQuery("SELECT title,category,amount,kind,account,created_at FROM transactions ORDER BY created_at DESC LIMIT 200",null).use{c->while(c.moveToNext())out.add(arrayOf(c.getString(0),c.getString(1),c.getDouble(2).toString(),c.getString(3),c.getString(4),c.getLong(5).toString()))};return out}
 fun categories():List<Pair<String,Double>>{val out=mutableListOf<Pair<String,Double>>();readableDatabase.rawQuery("SELECT category,SUM(amount) FROM transactions WHERE kind='Expense' AND created_at>=? GROUP BY category ORDER BY SUM(amount) DESC",arrayOf(start().toString())).use{c->while(c.moveToNext())out.add(Pair(c.getString(0),c.getDouble(1)))};return out}
 fun addPlan(t:String,p:Double,m:Double,f:Double,n:Int){val v=ContentValues().apply{put("title",t);put("principal",p);put("markup",m);put("fees",f);put("count",n);put("paid_count",0)};writableDatabase.insert("instalments",null,v)}
 fun plans():List<Array<String>>{val out=mutableListOf<Array<String>>();readableDatabase.rawQuery("SELECT title,principal,markup,fees,count,paid_count FROM instalments ORDER BY id DESC",null).use{c->while(c.moveToNext())out.add(arrayOf(c.getString(0),c.getDouble(1).toString(),c.getDouble(2).toString(),c.getDouble(3).toString(),c.getInt(4).toString(),c.getInt(5).toString()))};return out}
}
class MainActivity:Activity(){
 private lateinit var db:BudgetDb;private lateinit var root:LinearLayout;private lateinit var body:LinearLayout
 private val fmt=NumberFormat.getNumberInstance(Locale("en","PK"));private var tab=101
 private fun money(v:Double)="Rs. "+fmt.format(v);private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun shape(color:Int,r:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun txt(s:String,z:Float=14f,col:Int=C.ink,b:Boolean=false)=TextView(this).apply{text=s;textSize=z;setTextColor(col);if(b)setTypeface(null,Typeface.BOLD);includeFontPadding=false}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);WindowCompat.setDecorFitsSystemWindows(window,false);db=BudgetDb(this);window.statusBarColor=Color.TRANSPARENT;window.navigationBarColor=Color.TRANSPARENT;WindowInsetsControllerCompat(window,window.decorView).apply{isAppearanceLightStatusBars=true;isAppearanceLightNavigationBars=true};screen(101)}
 override fun onBackPressed(){if(tab!=101)screen(101)else super.onBackPressed()}
 private fun screen(which:Int){
  tab=which;root=LinearLayout(this).apply{orientation=1;setBackgroundColor(C.white)}
  if(which!=101){
   val header=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(4),dp(20),dp(4));setBackgroundColor(C.bg)}
   header.addView(txt("‹",32f,C.ink,true).apply{gravity=Gravity.CENTER;isClickable=true;isFocusable=true;setOnClickListener{screen(101)}},LinearLayout.LayoutParams(dp(44),dp(48)))
   header.addView(txt(when(which){102->"Activity";103->"Instalments";else->"Insights"},18f,C.ink,true))
   root.addView(header,LinearLayout.LayoutParams(-1,dp(52)))
  }
  val scroll=ScrollView(this).apply{isFillViewport=true;clipToPadding=false}
  body=LinearLayout(this).apply{orientation=1;setBackgroundColor(C.bg);setPadding(dp(20),dp(18),dp(20),dp(24))}
  scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  val nav=LinearLayout(this).apply{
   orientation=0;gravity=Gravity.CENTER;setBackgroundColor(C.white);elevation=dp(10).toFloat();setPadding(dp(4),dp(5),dp(4),dp(5))
  }
  listOf(Triple(101,"⌂","Home"),Triple(102,"≡","Activity"),Triple(103,"▤","Plans"),Triple(104,"▥","Insights")).forEach{(id,glyph,label)->
   val active=id==which
   val item=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;isClickable=true;isFocusable=true;background=if(active)shape(C.mint,14) else null;setPadding(0,dp(3),0,dp(3));setOnClickListener{if(tab!=id)screen(id)}}
   item.addView(txt(glyph,20f,if(active)C.green else C.muted,true).apply{gravity=Gravity.CENTER})
   item.addView(txt(label,10f,if(active)C.green else C.muted,active).apply{gravity=Gravity.CENTER;setPadding(0,dp(2),0,0)})
   nav.addView(item,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(dp(2),0,dp(2),0)})
  }
  root.addView(nav,LinearLayout.LayoutParams(-1,dp(64)));ViewCompat.setOnApplyWindowInsetsListener(root){view,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout());view.setPadding(0,bars.top,0,bars.bottom);insets};setContentView(root);ViewCompat.requestApplyInsets(root)
  when(which){101->home();102->activityPage();103->plansPage();104->insightsPage()}
 }
 private fun add(s:String,z:Float=14f,col:Int=C.ink,b:Boolean=false,top:Int=0){body.addView(txt(s,z,col,b),LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(top)})}
 private fun heading(t:String,sub:String){add(t,26f,C.ink,true);add(sub,13f,C.muted,false,5)}
 private fun card(p:Int=16):LinearLayout{val c=MaterialCardView(this).apply{radius=dp(20).toFloat();cardElevation=dp(1).toFloat();strokeWidth=dp(1);strokeColor=C.line;setCardBackgroundColor(C.white)};val inner=LinearLayout(this).apply{orientation=1;setPadding(dp(p),dp(p),dp(p),dp(p))};c.addView(inner);body.addView(c,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)});return inner}
 private fun hrow(parent:LinearLayout,a:View,b:View){val r=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL};r.addView(a,LinearLayout.LayoutParams(0,-2,1f));r.addView(b);parent.addView(r)}
 private fun btn(s:String,action:()->Unit)=MaterialButton(this).apply{text=s;isAllCaps=false;cornerRadius=dp(14);backgroundTintList=android.content.res.ColorStateList.valueOf(C.green);setTextColor(C.white);setOnClickListener{action()}}
 private fun home(){
  val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
  val greetings=LinearLayout(this).apply{orientation=1};greetings.addView(txt("YOUR HOUSEHOLD",10f,C.green,true))
  val hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);greetings.addView(txt("Good "+(if(hour<12)"morning" else if(hour<17)"afternoon" else "evening")+",",25f,C.ink,true).apply{setPadding(0,dp(4),0,0)})
  top.addView(greetings,LinearLayout.LayoutParams(0,-2,1f));top.addView(txt("HB",14f,C.green,true).apply{gravity=Gravity.CENTER;background=shape(C.mint,18);layoutParams=LinearLayout.LayoutParams(dp(46),dp(46))});body.addView(top)
  add(SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(Date()).uppercase(),11f,C.muted,true,18)
  val (income,expense)=db.totals();val bal=income-expense
  val c=MaterialCardView(this).apply{radius=dp(24).toFloat();cardElevation=dp(3).toFloat();setCardBackgroundColor(C.green)}
  val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(20),dp(20),dp(20))}
  box.addView(txt("TOTAL BALANCE",11f,0xFFC7DDD5.toInt(),true));box.addView(txt(money(bal),30f,C.white,true).apply{setPadding(0,dp(8),0,dp(14))})
  box.addView(View(this).apply{setBackgroundColor(0xFF47766C.toInt())},LinearLayout.LayoutParams(-1,dp(1)))
  val stats=LinearLayout(this).apply{orientation=0;setPadding(0,dp(13),0,0)}
  fun stat(title:String,value:Double)=LinearLayout(this).apply{orientation=1;addView(txt(title,10f,0xFFC7DDD5.toInt(),true));addView(txt(money(value),15f,C.white,true).apply{setPadding(0,dp(5),0,0)})}
  stats.addView(stat("INCOME",income),LinearLayout.LayoutParams(0,-2,1f));stats.addView(stat("SPENT",expense),LinearLayout.LayoutParams(0,-2,1f));box.addView(stats);c.addView(box);body.addView(c,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(16)})
  val metrics=LinearLayout(this).apply{orientation=0}
  fun metric(title:String,value:Double,fg:Int,bg:Int)=MaterialCardView(this).apply{radius=dp(18).toFloat();cardElevation=0f;strokeWidth=dp(1);strokeColor=C.line;setCardBackgroundColor(C.white);addView(LinearLayout(this@MainActivity).apply{orientation=1;setPadding(dp(14),dp(14),dp(10),dp(14));addView(txt(title,12f,C.muted,true));addView(txt(money(value),17f,fg,true).apply{setPadding(0,dp(8),0,0)})})}
  metrics.addView(metric("Income",income,C.green,C.mint),LinearLayout.LayoutParams(0,-2,1f).apply{rightMargin=dp(6)});metrics.addView(metric("Expenses",expense,C.red,0xFFFCEDEA.toInt()),LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(6)});body.addView(metrics,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)})
  val actions=card(14);actions.addView(txt("Quick actions",16f,C.ink,true))
  val ar=LinearLayout(this).apply{orientation=0}
  fun tile(icon:String,title:String,go:()->Unit)=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(4),dp(12),dp(4),dp(4));setOnClickListener{go()};addView(txt(icon,21f,C.green,true).apply{gravity=Gravity.CENTER;background=shape(C.mint,14);layoutParams=LinearLayout.LayoutParams(dp(46),dp(46))});addView(txt(title,11f,C.ink,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(8),0,0)})}
  ar.addView(tile("+","Expense"){transaction("Expense")},LinearLayout.LayoutParams(0,-2,1f));ar.addView(tile("↙","Income"){transaction("Income")},LinearLayout.LayoutParams(0,-2,1f));ar.addView(tile("▤","Instalment"){screen(103)},LinearLayout.LayoutParams(0,-2,1f));actions.addView(ar)
  add("Recent activity",18f,C.ink,true,20);val recent=db.recent().take(5);if(recent.isEmpty())empty("Nothing here yet","Your transactions will appear here.")
  else recent.forEach{transactionRow(it)}
  body.addView(txt("View all activity  →",13f,C.green,true).apply{gravity=Gravity.END;setPadding(0,dp(14),0,dp(8));setOnClickListener{screen(102)}})
 }
 private fun icon(cat:String)=when(cat.lowercase()){ "groceries"->"⌂";"utilities"->"ϟ";"fuel"->"◉";"transport"->"↗";"medical"->"+";"education"->"▤";"shopping"->"◇";"dining"->"♨";else->"•"}
 private fun transactionRow(a:Array<String>){
  val r=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(12),0,dp(12))}
  r.addView(txt(icon(a[1]),18f,C.green,true).apply{gravity=Gravity.CENTER;background=shape(C.mint,13);layoutParams=LinearLayout.LayoutParams(dp(44),dp(44))})
  val details=LinearLayout(this).apply{orientation=1;setPadding(dp(12),0,0,0);addView(txt(a[0],14f,C.ink,true));addView(txt(a[1]+" · "+a[4],11f,C.muted).apply{setPadding(0,dp(4),0,0)})}
  r.addView(details,LinearLayout.LayoutParams(0,-2,1f));r.addView(txt((if(a[3]=="Income")"+ " else "− ")+money(a[2].toDouble()),13f,if(a[3]=="Income")C.green else C.ink,true));body.addView(r);body.addView(View(this).apply{setBackgroundColor(C.line)},LinearLayout.LayoutParams(-1,dp(1)))
 }
 private fun empty(title:String,sub:String){val c=card(20);c.gravity=Gravity.CENTER;c.addView(txt("◌",30f,C.green,true).apply{gravity=Gravity.CENTER});c.addView(txt(title,16f,C.ink,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(8),0,dp(4))});c.addView(txt(sub,12f,C.muted).apply{gravity=Gravity.CENTER})}
 private fun activityPage(){
  heading("Activity","Your household money movement")
  val search=EditText(this).apply{hint="Search transactions";textSize=14f;setTextColor(C.ink);setHintTextColor(C.muted);isSingleLine=true;setPadding(dp(14),dp(10),dp(14),dp(10));background=shape(C.white,14)}
  body.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{topMargin=dp(16)})
  val list=LinearLayout(this).apply{orientation=1};body.addView(list)
  fun populate(q:String){list.removeAllViews();val items=db.recent().filter{it[0].contains(q,true)||it[1].contains(q,true)||it[4].contains(q,true)};if(items.isEmpty()){list.addView(txt("No matching transactions",13f,C.muted).apply{setPadding(0,dp(22),0,0)});return}
   items.forEach{a->val wrap=LinearLayout(this).apply{orientation=1};val r=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(12),0,dp(12))}
    r.addView(txt(icon(a[1]),17f,C.green,true).apply{gravity=Gravity.CENTER;background=shape(C.mint,12);layoutParams=LinearLayout.LayoutParams(dp(42),dp(42))})
    val info=LinearLayout(this).apply{orientation=1;setPadding(dp(12),0,0,0);addView(txt(a[0],14f,C.ink,true));addView(txt(a[1]+" · "+SimpleDateFormat("dd MMM, hh:mm a",Locale.ENGLISH).format(Date(a[5].toLong())),11f,C.muted).apply{setPadding(0,dp(4),0,0)})}
    r.addView(info,LinearLayout.LayoutParams(0,-2,1f));r.addView(txt((if(a[3]=="Income")"+ " else "− ")+money(a[2].toDouble()),13f,if(a[3]=="Income")C.green else C.ink,true));wrap.addView(r);wrap.addView(View(this).apply{setBackgroundColor(C.line)},LinearLayout.LayoutParams(-1,dp(1)));list.addView(wrap)
   }}
  search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){populate(s.toString())};override fun afterTextChanged(e:android.text.Editable?){}})
  populate("");body.addView(btn("+  Add transaction"){transaction("Expense")},LinearLayout.LayoutParams(-1,dp(52)).apply{topMargin=dp(20)})
 }
 private fun plansPage(){
  heading("Instalments","Plan purchases and understand the real cost")
  val plans=db.plans();val total=plans.sumOf{it[1].toDouble()+it[2].toDouble()+it[3].toDouble()};val paid=plans.sumOf{(it[1].toDouble()+it[2].toDouble()+it[3].toDouble())*it[5].toInt()/it[4].toInt()}
  val c=card(18);c.addView(txt("TOTAL PLANNED PAYMENTS",10f,C.muted,true));c.addView(txt(money(total),25f,C.ink,true).apply{setPadding(0,dp(6),0,dp(12))})
  val bar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=if(total>0)(paid/total*100).toInt()else 0;progressTintList=android.content.res.ColorStateList.valueOf(C.green);progressBackgroundTintList=android.content.res.ColorStateList.valueOf(C.mint)}
  c.addView(bar,LinearLayout.LayoutParams(-1,dp(7)));c.addView(txt(money(paid)+" paid  ·  "+money(total-paid)+" remaining",11f,C.muted).apply{setPadding(0,dp(8),0,0)})
  body.addView(btn("+  Calculate a new instalment"){planForm()},LinearLayout.LayoutParams(-1,dp(52)).apply{topMargin=dp(16)})
  add("Your plans",18f,C.ink,true,20);if(plans.isEmpty())empty("No instalment plans","Calculate a purchase to see the payment plan here.")
  plans.forEach{p->val amount=p[1].toDouble()+p[2].toDouble()+p[3].toDouble();val box=card(16);hrow(box,txt(p[0],15f,C.ink,true),txt(p[5]+"/"+p[4]+" paid",11f,C.green,true).apply{background=shape(C.mint,24);setPadding(dp(10),dp(6),dp(10),dp(6))});box.addView(txt(money(amount/p[4].toInt())+" / instalment",19f,C.green,true).apply{setPadding(0,dp(12),0,dp(4))});box.addView(txt("Total "+money(amount)+" · Markup "+money(p[2].toDouble())+" · Fees "+money(p[3].toDouble()),11f,C.muted));box.addView(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=p[4].toInt();progress=p[5].toInt();progressTintList=android.content.res.ColorStateList.valueOf(C.green)},LinearLayout.LayoutParams(-1,dp(6)).apply{topMargin=dp(12)})}
 }
 private fun insightsPage(){
  heading("Insights","See where your household money goes")
  val (inc,exp)=db.totals();val net=inc-exp;val c=card(18);c.addView(txt("THIS MONTH'S SAVINGS",10f,C.muted,true));c.addView(txt(money(net),28f,if(net>=0)C.green else C.red,true).apply{setPadding(0,dp(5),0,dp(4))});c.addView(txt(if(inc>0)String.format(Locale.ENGLISH,"You have kept %.1f%% of your income",net/inc*100)else"Add income to start seeing your savings rate.",11f,C.muted))
  add("Spending by category",18f,C.ink,true,22);val cats=db.categories();if(cats.isEmpty())empty("No spending data yet","Your category breakdown appears after you add expenses.");val maxAmount=cats.maxOfOrNull{it.second}?:1.0
  cats.forEach{(name,value)->val b=card(14);hrow(b,txt(name,13f,C.ink,true),txt(money(value),13f,C.ink,true));b.addView(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=(value/maxAmount*100).toInt();progressTintList=android.content.res.ColorStateList.valueOf(C.green2);progressBackgroundTintList=android.content.res.ColorStateList.valueOf(C.mint)},LinearLayout.LayoutParams(-1,dp(7)).apply{topMargin=dp(10)})}
  add("Monthly totals",18f,C.ink,true,22);val t=card(16);hrow(t,txt("Income",13f,C.muted),txt(money(inc),14f,C.green,true));hrow(t,txt("Expenses",13f,C.muted),txt(money(exp),14f,C.red,true));hrow(t,txt("Net balance",13f,C.ink,true),txt(money(net),15f,C.ink,true))
 }
 private fun transaction(kind:String){
  val d=Dialog(this);val panel=LinearLayout(this).apply{orientation=1;setPadding(dp(22),dp(18),dp(22),dp(18));background=shape(C.white,24)}
  panel.addView(txt(if(kind=="Income")"Add income" else "Add expense",22f,C.ink,true));panel.addView(txt("Record money coming in or going out",12f,C.muted).apply{setPadding(0,dp(5),0,dp(16))})
  fun field(h:String,number:Boolean=false)=EditText(this).apply{hint=h;textSize=14f;setTextColor(C.ink);setHintTextColor(C.muted);isSingleLine=true;setPadding(dp(12),dp(10),dp(12),dp(10));background=shape(C.bg,12);if(number)inputType=8194;panel.addView(this,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(9)})}
  val title=field("Description");val amount=field("Amount in PKR",true)
  val expenseCats=listOf("Groceries","Electricity","Gas","Water","Internet & Mobile","Rent","House Maintenance","Fuel","Transport","Medical","Education","Shopping","Dining","Personal Care","Subscriptions","Family & Kids","Other")
  val incomeCats=listOf("Salary","Business Income","Freelance / Consulting","Rental Income","Investment / Profit","Bonus","Commission","Gift","Refund","Other Income")
  val selectedCategory=arrayOf(if(kind=="Income")incomeCats[0] else expenseCats[0]);val selectedAccount=arrayOf("Cash");val selectedType=arrayOf(kind)
  fun adapter(items:List<String>)=object:ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,items){
   override fun getView(position:Int,convertView:View?,parent:ViewGroup):View=(super.getView(position,convertView,parent) as TextView).apply{setTextColor(C.ink);textSize=14f;gravity=Gravity.CENTER_VERTICAL;setBackgroundColor(C.white)}
   override fun getDropDownView(position:Int,convertView:View?,parent:ViewGroup):View=(super.getDropDownView(position,convertView,parent) as TextView).apply{setTextColor(C.ink);textSize=14f;gravity=Gravity.CENTER_VERTICAL;setBackgroundColor(C.white);setPadding(dp(14),dp(10),dp(14),dp(10))}
  }.also{it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)}
  fun label(caption:String){panel.addView(txt(caption,10f,C.muted,true).apply{setPadding(0,0,0,dp(3))})}
  label("TYPE");val typeSpinner=Spinner(this);typeSpinner.setAdapter(adapter(listOf("Expense","Income")));typeSpinner.setSelection(if(kind=="Income")1 else 0);typeSpinner.setPopupBackgroundDrawable(shape(C.white,12))
  panel.addView(typeSpinner,LinearLayout.LayoutParams(-1,dp(42)).apply{bottomMargin=dp(5)})
  label("CATEGORY");val categorySpinner=Spinner(this);categorySpinner.setAdapter(adapter(if(kind=="Income")incomeCats else expenseCats));categorySpinner.setPopupBackgroundDrawable(shape(C.white,12))
  panel.addView(categorySpinner,LinearLayout.LayoutParams(-1,dp(42)).apply{bottomMargin=dp(5)})
  typeSpinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
   override fun onNothingSelected(p:AdapterView<*>?){}
   override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){selectedType[0]=if(pos==1)"Income" else "Expense";val options=if(selectedType[0]=="Income")incomeCats else expenseCats;categorySpinner.setAdapter(adapter(options));selectedCategory[0]=options[0]}
  }
  categorySpinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
   override fun onNothingSelected(p:AdapterView<*>?){}
   override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){val options=if(selectedType[0]=="Income")incomeCats else expenseCats;selectedCategory[0]=options[pos.coerceIn(0,options.lastIndex)]}
  }
  label("PAID VIA");val accountSpinner=Spinner(this);accountSpinner.setAdapter(adapter(listOf("Cash","Bank","Credit card")));accountSpinner.setPopupBackgroundDrawable(shape(C.white,12))
  accountSpinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:AdapterView<*>?){};override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){selectedAccount[0]=listOf("Cash","Bank","Credit card")[pos]}}
  panel.addView(accountSpinner,LinearLayout.LayoutParams(-1,dp(42)).apply{bottomMargin=dp(5)})
  val actions=LinearLayout(this).apply{orientation=0};actions.addView(MaterialButton(this).apply{text="Back";isAllCaps=false;setOnClickListener{d.dismiss()}},LinearLayout.LayoutParams(0,dp(48),1f))
  actions.addView(MaterialButton(this).apply{text="Save transaction";isAllCaps=false;backgroundTintList=android.content.res.ColorStateList.valueOf(C.green);setTextColor(C.white);setOnClickListener{val v=amount.text.toString().toDoubleOrNull();if(title.text.isNullOrBlank()||v==null||v<=0){amount.error="Enter a valid amount";return@setOnClickListener};db.add(title.text.toString(),selectedCategory[0],v,selectedType[0],selectedAccount[0]);d.dismiss();screen(tab)}},LinearLayout.LayoutParams(0,dp(48),1.5f));panel.addView(actions)
  d.setContentView(panel);d.window?.setBackgroundDrawableResource(android.R.color.transparent);d.show();d.window?.setLayout(resources.displayMetrics.widthPixels-dp(28),ViewGroup.LayoutParams.WRAP_CONTENT)
 }
 private fun planForm(){
  val d=Dialog(this);val panel=LinearLayout(this).apply{orientation=1;setPadding(dp(22),dp(18),dp(22),dp(18));background=shape(C.white,24)}
  panel.addView(txt("Instalment calculator",21f,C.ink,true));panel.addView(txt("Know the full cost before committing.",12f,C.muted).apply{setPadding(0,dp(5),0,dp(12))})
  fun field(h:String,type:Int)=EditText(this).apply{hint=h;textSize=14f;setTextColor(C.ink);setHintTextColor(C.muted);isSingleLine=true;inputType=type;setPadding(dp(12),dp(8),dp(12),dp(8));background=shape(C.bg,12);panel.addView(this,LinearLayout.LayoutParams(-1,dp(46)).apply{bottomMargin=dp(8)})}
  val title=field("Purchase / plan name",1);val principal=field("Purchase amount (PKR)",8194);val rate=field("Total markup percentage",8194);val fee=field("Processing / other fee (PKR)",8194);val count=field("Number of instalments",2)
  val actions=LinearLayout(this).apply{orientation=0};actions.addView(MaterialButton(this).apply{text="Cancel";isAllCaps=false;setOnClickListener{d.dismiss()}},LinearLayout.LayoutParams(0,dp(48),1f))
  actions.addView(MaterialButton(this).apply{text="Calculate & save";isAllCaps=false;backgroundTintList=android.content.res.ColorStateList.valueOf(C.green);setTextColor(C.white);setOnClickListener{val p=principal.text.toString().toDoubleOrNull();val r=rate.text.toString().toDoubleOrNull();val f=fee.text.toString().toDoubleOrNull()?:0.0;val n=count.text.toString().toIntOrNull();if(title.text.isNullOrBlank()||p==null||p<=0||r==null||r<0||f<0||n==null||n<=0){AlertDialog.Builder(this@MainActivity).setMessage("Please enter valid values in all required fields.").setPositiveButton("OK",null).show();return@setOnClickListener};val m=p*r/100;val total=p+m+f;db.addPlan(title.text.toString(),p,m,f,n);d.dismiss();AlertDialog.Builder(this@MainActivity).setTitle("Your instalment estimate").setMessage("Purchase: "+money(p)+"\nMarkup: "+money(m)+"\nFees: "+money(f)+"\nTotal payable: "+money(total)+"\n\n"+n+" payments of "+money(total/n)).setPositiveButton("Done"){_,_->screen(103)}.show()}},LinearLayout.LayoutParams(0,dp(48),1.5f));panel.addView(actions)
  d.setContentView(panel);d.window?.setBackgroundDrawableResource(android.R.color.transparent);d.show();d.window?.setLayout(resources.displayMetrics.widthPixels-dp(28),ViewGroup.LayoutParams.WRAP_CONTENT)
 }
}

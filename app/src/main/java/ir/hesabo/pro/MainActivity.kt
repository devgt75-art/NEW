package ir.hesabo.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import ir.hesabo.pro.data.Customer
import ir.hesabo.pro.data.LedgerDatabase
import java.text.DecimalFormat

private val Ink = Color(0xFF0B1118)
private val Panel = Color(0xFF151F2A)
private val Raised = Color(0xFF202D39)
private val Teal = Color(0xFF4ADBC5)
private val Gold = Color(0xFFFFC66D)
private val Muted = Color(0xFF91A1AF)
private val Red = Color(0xFFFF7777)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = LedgerDatabase(this)
        setContent { HesaboApp(db) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HesaboApp(db: LedgerDatabase) {
    var tab by remember { mutableStateOf("خانه") }
    var customers by remember { mutableStateOf(db.customers()) }
    var query by remember { mutableStateOf("") }
    var active by remember { mutableStateOf<Customer?>(null) }
    var addCustomer by remember { mutableStateOf(false) }
    var addEntry by remember { mutableStateOf(false) }
    var entryType by remember { mutableStateOf("DEBT") }
    var version by remember { mutableIntStateOf(0) }
    fun reload() { customers = db.customers(query); version++ }
    val receivable = customers.sumOf { it.balance.coerceAtLeast(0) }
    val advance = customers.sumOf { (-it.balance).coerceAtLeast(0) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Teal, secondary = Gold, background = Ink, surface = Panel, onPrimary = Ink, onBackground = Color.White, onSurface = Color.White, error = Red)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = Ink,
                topBar = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("H E S A B O   P R O", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(active?.name ?: tab, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.size(44.dp).background(Raised, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Teal)
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        listOf("خانه" to Icons.Rounded.Dashboard, "اشخاص" to Icons.Rounded.People, "گزارش" to Icons.Rounded.QueryStats, "تنظیمات" to Icons.Rounded.Settings).forEach { item ->
                            NavigationBarItem(selected = tab == item.first && active == null, onClick = { active = null; tab = item.first }, icon = { Icon(item.second, null) }, label = { Text(item.first, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, indicatorColor = Teal.copy(alpha = .13f), selectedTextColor = Teal, unselectedTextColor = Muted))
                        }
                    }
                },
                floatingActionButton = {
                    if (tab == "اشخاص" && active == null) FloatingActionButton(onClick = { addCustomer = true }, containerColor = Teal, contentColor = Ink) { Icon(Icons.Rounded.PersonAdd, "مشتری جدید") }
                }
            ) { inset ->
                Box(Modifier.fillMaxSize().padding(inset)) {
                    when {
                        active != null -> CustomerScreen(db, active!!, version, { active = null; reload() }, { kind -> entryType = kind; addEntry = true }, { db.deleteCustomer(active!!.id); active = null; reload() })
                        tab == "خانه" -> HomeScreen(customers, receivable, advance, { tab = "اشخاص" }, { active = it })
                        tab == "اشخاص" -> PeopleScreen(customers, query, { query = it; reload() }, { active = it }, { addCustomer = true })
                        tab == "گزارش" -> ReportsScreen(customers.size, receivable, advance)
                        else -> SettingsScreen()
                    }
                }
            }
            if (addCustomer) CustomerDialog({ addCustomer = false }) { name, phone ->
                db.addCustomer(name, phone); addCustomer = false; reload()
            }
            if (addEntry && active != null) EntryDialog(entryType, { addEntry = false }) { amount, note ->
                db.addEntry(active!!.id, amount, entryType, note); addEntry = false; reload()
            }
        }
    }
}

@Composable
private fun HomeScreen(customers: List<Customer>, receivable: Long, advance: Long, onPeople: () -> Unit, onOpen: (Customer) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(22.dp)) {
                Text("مجموع مطالبات باز", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text(money(receivable), color = Teal, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                Text("تومان", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("تعداد مشتری", customers.size.toString(), Icons.Rounded.Groups, Modifier.weight(1f))
                    Metric("پیش‌پرداخت‌ها", money(advance), Icons.Rounded.Savings, Modifier.weight(1f))
                }
            }
        }
        item { Heading("دسترسی سریع", "مدیریت دفتر") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("دفتر مشتریان", Icons.Rounded.People, onPeople, Modifier.weight(1f))
                QuickTile("گزارش حساب", Icons.Rounded.Assessment, onPeople, Modifier.weight(1f))
            }
        }
        item { Heading("مشتریان اخیر", "آخرین حساب‌ها") }
        if (customers.isEmpty()) item { EmptyBox("هنوز حسابی ثبت نشده", "برای شروع، یک مشتری به دفتر اضافه کنید.", onPeople) }
        items(customers.take(5), key = { it.id }) { CustomerTile(it) { onOpen(it) } }
    }
}

@Composable
private fun PeopleScreen(customers: List<Customer>, query: String, onQuery: (String) -> Unit, onOpen: (Customer) -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(), placeholder = { Text("جست‌وجوی نام یا شماره") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = fieldColors())
        Spacer(Modifier.height(14.dp))
        if (customers.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyBox("دفتر شما خالی است", "اولین مشتری را ثبت کنید.", onAdd) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(customers, key = { it.id }) { CustomerTile(it) { onOpen(it) } }
            }
        }
    }
}

@Composable
private fun CustomerTile(customer: Customer, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(Raised, CircleShape), contentAlignment = Alignment.Center) { Text(customer.name.take(1), color = Teal, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(customer.name, fontWeight = FontWeight.SemiBold)
            Text(customer.phone.ifBlank { "شماره ثبت نشده" }, color = Muted, fontSize = 11.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(money(kotlin.math.abs(customer.balance)), color = if (customer.balance > 0) Gold else Teal, fontWeight = FontWeight.Bold)
            Text(if (customer.balance > 0) "بدهکار" else if (customer.balance < 0) "بستانکار" else "تسویه", color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Rounded.ChevronLeft, null, tint = Muted)
    }
}

@Composable
private fun CustomerScreen(db: LedgerDatabase, customer: Customer, version: Int, onBack: () -> Unit, onAdd: (String) -> Unit, onDelete: () -> Unit) {
    val entries = remember(customer.id, version) { db.entries(customer.id) }
    val balance = remember(customer.id, version) { db.customers().firstOrNull { it.id == customer.id }?.balance ?: 0L }
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, null); Text("بازگشت به دفتر") }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp)) {
            Text(customer.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(customer.phone.ifBlank { "شماره ثبت نشده" }, color = Muted)
            Spacer(Modifier.height(14.dp))
            Text("مانده حساب", color = Muted, fontSize = 12.sp)
            Text(money(kotlin.math.abs(balance)) + " تومان", fontSize = 27.sp, color = if (balance > 0) Gold else Teal, fontWeight = FontWeight.Bold)
            Text(if (balance > 0) "بدهکار" else if (balance < 0) "بستانکار" else "تسویه", color = Muted)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onAdd("DEBT") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) { Icon(Icons.Rounded.Add, null); Text("ثبت بدهی") }
            Button(onClick = { onAdd("PAYMENT") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Ink)) { Icon(Icons.Rounded.Payments, null); Text("ثبت پرداخت") }
        }
        Spacer(Modifier.height(16.dp))
        Heading("گردش حساب", entries.size.toString() + " تراکنش")
        if (entries.isEmpty()) EmptyBox("تراکنشی وجود ندارد", "اولین بدهی یا پرداخت را ثبت کنید.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(entries, key = { it.id }) { entry ->
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (entry.kind == "PAYMENT") Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward, null, tint = if (entry.kind == "PAYMENT") Teal else Gold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (entry.kind == "PAYMENT") "دریافت وجه" else "ثبت بدهی", fontWeight = FontWeight.Medium)
                        if (entry.note.isNotBlank()) Text(entry.note, color = Muted, fontSize = 11.sp)
                    }
                    Text((if (entry.kind == "PAYMENT") "−" else "+") + money(entry.amount), color = if (entry.kind == "PAYMENT") Teal else Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
        TextButton(onClick = { confirmDelete = true }, colors = ButtonDefaults.textButtonColors(contentColor = Red)) { Icon(Icons.Rounded.DeleteOutline, null); Text("حذف حساب و سوابق") }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("حذف حساب؟") }, text = { Text("تمام تراکنش‌های این مشتری نیز حذف می‌شوند.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("حذف", color = Red) } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("انصراف") } }, containerColor = Raised)
}

@Composable
private fun CustomerDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Raised, title = { Text("مشتری جدید") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("نام مشتری *") }, singleLine = true, colors = fieldColors())
            OutlinedTextField(phone, { phone = it }, label = { Text("شماره تماس") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), colors = fieldColors())
        }
    }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, phone) }) { Text("ذخیره") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
private fun EntryDialog(kind: String, onDismiss: () -> Unit, onSave: (Long, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Raised, title = { Text(if (kind == "DEBT") "ثبت بدهی" else "ثبت دریافت وجه") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit); error = null }, label = { Text("مبلغ به تومان *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors())
            OutlinedTextField(note, { note = it }, label = { Text("شرح تراکنش") }, colors = fieldColors())
            error?.let { Text(it, color = Red, fontSize = 12.sp) }
        }
    }, confirmButton = { TextButton(onClick = {
        val parsed = amount.toLongOrNull()
        if (parsed == null || parsed <= 0) error = "مبلغ معتبر و بیشتر از صفر وارد کنید." else onSave(parsed, note)
    }) { Text("ثبت تراکنش") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
private fun ReportsScreen(count: Int, receivable: Long, advance: Long) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Heading("گزارش دفتر", "خلاصه حساب‌های ثبت‌شده")
        Metric("مطالبات باز", money(receivable) + " تومان", Icons.Rounded.TrendingUp, Modifier.fillMaxWidth())
        Metric("پیش‌پرداخت‌ها", money(advance) + " تومان", Icons.Rounded.Savings, Modifier.fillMaxWidth())
        Metric("تعداد مشتریان", count.toString(), Icons.Rounded.People, Modifier.fillMaxWidth())
        Text("مبالغ از تراکنش‌های ذخیره‌شده روی همین دستگاه محاسبه می‌شوند.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Heading("تنظیمات", "حسابو Pro")
        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, null, tint = Teal); Spacer(Modifier.width(12.dp))
            Column { Text("حریم خصوصی"); Text("اطلاعات فقط روی دستگاه ذخیره می‌شود.", color = Muted, fontSize = 11.sp) }
        }
        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Verified, null, tint = Gold); Spacer(Modifier.width(12.dp))
            Column { Text("HESABO Pro · نسخه 1.0.0"); Text("نسخه توسعه اولیه", color = Muted, fontSize = 11.sp) }
        }
        Text("پشتیبان‌گیری، بازیابی و یادآوری سررسید در مراحل بعدی اضافه می‌شوند.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun Metric(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Row(modifier.background(Raised, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Teal, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
        Column { Text(label, color = Muted, fontSize = 11.sp); Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
    }
}
@Composable
private fun QuickTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit, modifier: Modifier) {
    Row(modifier.background(Panel, RoundedCornerShape(16.dp)).clickable(onClick = action).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Teal); Spacer(Modifier.width(8.dp)); Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
@Composable
private fun Heading(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}
@Composable
private fun EmptyBox(title: String, subtitle: String, action: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.Inbox, null, tint = Muted, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(10.dp)); Text(title, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
        if (action != null) { Spacer(Modifier.height(12.dp)); Button(onClick = action) { Text("رفتن به دفتر مشتریان") } }
    }
}
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(focusedBorderColor = Teal, unfocusedBorderColor = Muted.copy(alpha = .4f), focusedLabelColor = Teal, cursorColor = Teal)
private fun money(value: Long): String = DecimalFormat("#,###").format(value)

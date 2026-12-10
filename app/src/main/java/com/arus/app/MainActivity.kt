@file:OptIn(ExperimentalMaterial3Api::class)
package com.arus.app

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Acc(val id: Long, val name: String, val group: String, val init: Long, val target: Long)
data class Tx(val id: Long, val type: Int, val acc: Long, val to: Long, val cat: String, val amt: Long, val note: String, val date: Long)

val Y = Color(0xFFFFC400)
val INC = Color(0xFFD9A400)
val EXP = Color(0xFFE5484D)
val ID = Locale("id", "ID")
val GROUPS = listOf("Tunai", "Bank", "E-Wallet", "Tabungan", "Investasi", "Utang")
val CI = listOf("Gaji", "Bonus", "Hadiah", "Investasi", "Lainnya")
val CE = listOf("Makanan", "Transportasi", "Belanja", "Tagihan", "Hiburan", "Kesehatan", "Pendidikan", "Lainnya")
fun rp(n: Long) = (if (n < 0) "-" else "") + "Rp " + NumberFormat.getInstance(ID).format(Math.abs(n))
fun ld(d: Long): LocalDate = LocalDate.ofEpochDay(d)
fun ymLabel(y: YearMonth): String = y.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID))

class Store(ctx: Context) {
    val accs = mutableStateListOf<Acc>()
    val txs = mutableStateListOf<Tx>()
    private val file = File(ctx.filesDir, "arus.json")
    private val sp = ctx.getSharedPreferences("p", 0)
    var theme by mutableIntStateOf(sp.getInt("t", 0))
    init { try { load(file.readText()) } catch (e: Exception) { accs.add(Acc(1, "Tunai", "Tunai", 0, 0)) } }
    fun chooseTheme(v: Int) { theme = v; sp.edit().putInt("t", v).apply() }
    fun load(s: String) {
        val o = JSONObject(s); val a = o.getJSONArray("a"); val t = o.getJSONArray("t")
        val na = (0 until a.length()).map { i -> a.getJSONObject(i).let { x -> Acc(x.getLong("id"), x.getString("n"), x.getString("g"), x.getLong("i"), x.optLong("tg")) } }
        val nt = (0 until t.length()).map { i -> t.getJSONObject(i).let { x -> Tx(x.getLong("id"), x.getInt("ty"), x.getLong("a"), x.getLong("to"), x.getString("c"), x.getLong("m"), x.getString("no"), x.getLong("d")) } }
        accs.clear(); accs.addAll(na); txs.clear(); txs.addAll(nt)
    }
    fun json(): String = JSONObject().put("app", "arus")
        .put("a", JSONArray().apply { accs.forEach { put(JSONObject().put("id", it.id).put("n", it.name).put("g", it.group).put("i", it.init).put("tg", it.target)) } })
        .put("t", JSONArray().apply { txs.forEach { put(JSONObject().put("id", it.id).put("ty", it.type).put("a", it.acc).put("to", it.to).put("c", it.cat).put("m", it.amt).put("no", it.note).put("d", it.date)) } }).toString()
    fun save() { file.writeText(json()) }
    fun bal(id: Long): Long {
        var b = accs.firstOrNull { it.id == id }?.init ?: 0L
        for (t in txs) {
            if (t.type == 0 && t.acc == id) b += t.amt
            if (t.type == 1 && t.acc == id) b -= t.amt
            if (t.type == 2) { if (t.acc == id) b -= t.amt; if (t.to == id) b += t.amt }
        }
        return b
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val st = Store(this)
        setContent { ArusTheme(st.theme) { App(st) } }
    }
}

@Composable fun ArusTheme(mode: Int, c: @Composable () -> Unit) {
    val dark = if (mode == 0) isSystemInDarkTheme() else mode == 2
    val cs = if (dark) darkColorScheme(primary = Y, onPrimary = Color.Black, background = Color.Black, onBackground = Color(0xFFF7F3E3), surface = Color(0xFF16150F), onSurface = Color(0xFFF7F3E3), surfaceVariant = Color(0xFF23211A), onSurfaceVariant = Color(0xFF9B9783), outline = Color(0xFF2A2820), surfaceContainer = Color(0xFF16150F), surfaceContainerLow = Color(0xFF16150F))
    else lightColorScheme(primary = Y, onPrimary = Color.Black, background = Color(0xFFF5F3EA), onBackground = Color(0xFF161510), surface = Color.White, onSurface = Color(0xFF161510), surfaceVariant = Color(0xFFEDE9D8), onSurfaceVariant = Color(0xFF6E6A5B), outline = Color(0xFFE0DCCB), surfaceContainer = Color.White, surfaceContainerLow = Color.White)
    MaterialTheme(colorScheme = cs, content = c)
}

@Composable fun muted() = MaterialTheme.colorScheme.onSurfaceVariant
@Composable fun Title(t: String) = Text(t, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
@Composable fun Panel(m: Modifier = Modifier, c: @Composable ColumnScope.() -> Unit) = Card(m.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), content = c)
@Composable fun Chip(s: String, on: Boolean, f: () -> Unit) = FilterChip(selected = on, onClick = f, label = { Text(s) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Y, selectedLabelColor = Color.Black))
@Composable fun Sum(l: String, v: Long, c: Color, m: Modifier) = Column(m, horizontalAlignment = Alignment.CenterHorizontally) { Text(l, fontSize = 12.sp, color = muted()); Text(rp(v), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c) }
@Composable fun Num(v: String, f: (String) -> Unit, l: String) = OutlinedTextField(v, { f(it.filter(Char::isDigit)) }, label = { Text(l) }, prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
@Composable fun <T> Pick(title: String, opts: List<Pair<T, String>>, sel: T, on: (T) -> Unit) = Column {
    Text(title, fontSize = 12.sp, color = muted(), modifier = Modifier.padding(bottom = 4.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(opts) { o -> Chip(o.second, o.first == sel) { on(o.first) } } }
}
@Composable fun MonthBar(label: String, prev: () -> Unit, next: () -> Unit) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
    IconButton(prev) { Icon(Icons.Filled.ChevronLeft, "Sebelumnya") }
    Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    IconButton(next) { Icon(Icons.Filled.ChevronRight, "Berikutnya") }
}

@Composable fun App(st: Store) {
    var tab by remember { mutableIntStateOf(0) }
    var tx by remember { mutableStateOf<Tx?>(null) }
    var acc by remember { mutableStateOf<Acc?>(null) }
    val ctx = LocalContext.current
    val toast = { s: String -> Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show() }
    val exp = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) { ctx.contentResolver.openOutputStream(u)?.use { it.write(st.json().toByteArray()) }; toast("Cadangan tersimpan") }
    }
    val imp = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { try { st.load(ctx.contentResolver.openInputStream(u)!!.bufferedReader().use { it.readText() }); st.save(); toast("Data dipulihkan") } catch (e: Exception) { toast("File cadangan tidak valid") } }
    }
    val items = listOf("Transaksi" to Icons.Filled.Receipt, "Statistik" to Icons.Filled.BarChart, "Aset" to Icons.Filled.AccountBalanceWallet, "Pengaturan" to Icons.Filled.Settings)
    Scaffold(
        bottomBar = { NavigationBar { items.forEachIndexed { i, p -> NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(p.second, p.first) }, label = { Text(p.first, fontSize = 11.sp) }, colors = NavigationBarItemDefaults.colors(indicatorColor = Y, selectedIconColor = Color.Black)) } } },
        floatingActionButton = { if (tab == 0) FloatingActionButton(onClick = { tx = Tx(0, 1, st.accs.firstOrNull()?.id ?: 0L, 0L, "", 0L, "", LocalDate.now().toEpochDay()) }, containerColor = Y, contentColor = Color.Black) { Icon(Icons.Filled.Add, "Tambah transaksi") } }
    ) { p ->
        Box(Modifier.padding(p)) {
            when (tab) {
                0 -> TxTab(st) { tx = it }
                1 -> StatsTab(st)
                2 -> AssetTab(st) { acc = it }
                else -> SettingsTab(st, { acc = Acc(0, "", "Tunai", 0, 0) }, { exp.launch("arus-backup-${LocalDate.now()}.json") }, { imp.launch(arrayOf("application/json", "*/*")) })
            }
        }
    }
    tx?.let { TxSheet(st, it) { tx = null } }
    acc?.let { AccSheet(st, it) { acc = null } }
}

@Composable fun TxTab(st: Store, edit: (Tx) -> Unit) {
    var ym by remember { mutableStateOf(YearMonth.now()) }
    val l = st.txs.filter { YearMonth.from(ld(it.date)) == ym }.sortedByDescending { it.date }
    val inc = l.filter { it.type == 0 }.sumOf { it.amt }
    val ex = l.filter { it.type == 1 }.sumOf { it.amt }
    val nm = { id: Long -> st.accs.firstOrNull { it.id == id }?.name ?: "-" }
    LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Title("Transaksi") }
        item { MonthBar(ymLabel(ym), { ym = ym.minusMonths(1) }, { ym = ym.plusMonths(1) }) }
        item { Panel { Row(Modifier.padding(16.dp)) { Sum("Pendapatan", inc, INC, Modifier.weight(1f)); Sum("Pengeluaran", ex, EXP, Modifier.weight(1f)); Sum("Selisih", inc - ex, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)) } } }
        if (l.isEmpty()) item { Text("Belum ada transaksi bulan ini. Ketuk + untuk mencatat.", color = muted(), modifier = Modifier.padding(24.dp)) }
        l.groupBy { it.date }.forEach { (d, list) ->
            item { Text(ld(d).format(DateTimeFormatter.ofPattern("EEEE, d MMM", ID)), fontWeight = FontWeight.Bold, color = muted(), modifier = Modifier.padding(top = 8.dp)) }
            items(list, key = { it.id }) { t ->
                Panel(Modifier.clickable { edit(t) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (t.type == 2) "Transfer" else t.cat, fontWeight = FontWeight.SemiBold)
                            Text(if (t.type == 2) nm(t.acc) + " → " + nm(t.to) else nm(t.acc) + (if (t.note.isNotBlank()) " · " + t.note else ""), fontSize = 12.sp, color = muted())
                        }
                        Text(rp(t.amt), fontWeight = FontWeight.SemiBold, color = when (t.type) { 0 -> INC; 1 -> EXP; else -> MaterialTheme.colorScheme.onSurface })
                    }
                }
            }
        }
    }
}

@Composable fun Bars(a: List<Long>, b: List<Long>, m: Modifier) {
    val mx = maxOf(a.maxOrNull() ?: 0L, b.maxOrNull() ?: 0L, 1L).toFloat()
    val grid = MaterialTheme.colorScheme.outline
    Canvas(m) {
        val n = a.size; val sw = size.width / n; val bw = sw * 0.3f
        drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 2f)
        for (i in 0 until n) {
            val x = i * sw + sw / 2
            val ha = a[i] / mx * size.height; val hb = b[i] / mx * size.height
            drawRoundRect(INC, Offset(x - bw, size.height - ha), Size(bw, ha), CornerRadius(bw / 3))
            drawRoundRect(EXP, Offset(x, size.height - hb), Size(bw, hb), CornerRadius(bw / 3))
        }
    }
}

@Composable fun StatsTab(st: Store) {
    var mode by remember { mutableIntStateOf(0) }
    var ym by remember { mutableStateOf(YearMonth.now()) }
    var kind by remember { mutableIntStateOf(1) }
    val all = st.txs.filter { it.type < 2 }
    val sel = when (mode) { 0 -> all.filter { YearMonth.from(ld(it.date)) == ym }; 1 -> all.filter { ld(it.date).year == ym.year }; else -> all }
    val ys = all.map { ld(it.date).year }
    val y0 = ys.minOrNull() ?: LocalDate.now().year
    val keys = when (mode) { 0 -> (1..ym.lengthOfMonth()).toList(); 1 -> (1..12).toList(); else -> (y0..(ys.maxOrNull() ?: y0)).toList() }
    val key = { t: Tx -> ld(t.date).let { d -> when (mode) { 0 -> d.dayOfMonth; 1 -> d.monthValue; else -> d.year } } }
    val inc = keys.map { k -> sel.filter { it.type == 0 && key(it) == k }.sumOf { it.amt } }
    val ex = keys.map { k -> sel.filter { it.type == 1 && key(it) == k }.sumOf { it.amt } }
    val tot = sel.filter { it.type == kind }
    val sum = tot.sumOf { it.amt }
    val cats = tot.groupBy { it.cat }.map { it.key to it.value.sumOf { x -> x.amt } }.sortedByDescending { it.second }
    LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Title("Statistik") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Bulanan", "Tahunan", "Semua").forEachIndexed { i, s -> Chip(s, mode == i) { mode = i } } } }
        item {
            Panel {
                Column(Modifier.padding(16.dp)) {
                    if (mode == 2) Text("Semua waktu", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    else MonthBar(if (mode == 0) ymLabel(ym) else ym.year.toString(), { ym = if (mode == 0) ym.minusMonths(1) else ym.minusYears(1) }, { ym = if (mode == 0) ym.plusMonths(1) else ym.plusYears(1) })
                    Row(Modifier.padding(top = 8.dp)) { Sum("Pendapatan", inc.sum(), INC, Modifier.weight(1f)); Sum("Pengeluaran", ex.sum(), EXP, Modifier.weight(1f)) }
                    Bars(inc, ex, Modifier.fillMaxWidth().height(170.dp).padding(top = 12.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(keys.first().toString(), fontSize = 11.sp, color = muted()); Text(keys.last().toString(), fontSize = 11.sp, color = muted()) }
                }
            }
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Pengeluaran", kind == 1) { kind = 1 }; Chip("Pendapatan", kind == 0) { kind = 0 } } }
        if (cats.isEmpty()) item { Text("Belum ada data pada periode ini.", color = muted()) }
        items(cats) { c ->
            Panel {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.background(Y, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) { Text("${c.second * 100 / sum}%", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    Text(c.first, Modifier.weight(1f).padding(horizontal = 12.dp))
                    Text(rp(c.second), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable fun AssetTab(st: Store, edit: (Acc) -> Unit) {
    val b = st.accs.associate { it.id to st.bal(it.id) }
    val a = b.values.filter { it > 0 }.sum()
    val l = b.values.filter { it < 0 }.sum()
    LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Title("Aset") }
        item { Panel { Row(Modifier.padding(16.dp)) { Sum("Aset", a, INC, Modifier.weight(1f)); Sum("Liabilitas", l, EXP, Modifier.weight(1f)); Sum("Total", a + l, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)) } } }
        GROUPS.forEach { g ->
            val list = st.accs.filter { it.group == g }
            if (list.isNotEmpty()) {
                item { Text(g + "  ·  " + rp(list.sumOf { b[it.id] ?: 0L }), fontWeight = FontWeight.Bold, color = muted(), modifier = Modifier.padding(top = 8.dp)) }
                items(list, key = { it.id }) { x ->
                    val v = b[x.id] ?: 0L
                    Panel(Modifier.clickable { edit(x) }) {
                        Column(Modifier.padding(16.dp)) {
                            Row { Text(x.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(rp(v), fontWeight = FontWeight.SemiBold, color = if (v < 0) EXP else MaterialTheme.colorScheme.onSurface) }
                            if (x.target > 0) {
                                val p = (v.toFloat() / x.target).coerceIn(0f, 1f)
                                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(8.dp), color = Y, trackColor = MaterialTheme.colorScheme.outline, strokeCap = StrokeCap.Round)
                                Text("${(p * 100).toInt()}% dari target ${rp(x.target)}", fontSize = 12.sp, color = muted(), modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun Group(t: String, c: @Composable ColumnScope.() -> Unit) = Column {
    Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = muted(), modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
    Panel(c = c)
}
@Composable fun Item(ic: ImageVector, t: String, s: String, f: () -> Unit) = ListItem(headlineContent = { Text(t) }, supportingContent = { Text(s) }, leadingContent = { Icon(ic, null, tint = Y) }, trailingContent = { Icon(Icons.Filled.ChevronRight, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent), modifier = Modifier.clickable(onClick = f))

@Composable fun SettingsTab(st: Store, addAcc: () -> Unit, exp: () -> Unit, imp: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Title("Pengaturan")
        Group("Tampilan") { Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Sistem", "Terang", "Gelap").forEachIndexed { i, s -> Chip(s, st.theme == i) { st.chooseTheme(i) } } } }
        Group("Aset") { Item(Icons.Filled.Add, "Tambah aset", "Rekening, dompet, tabungan, dan lainnya", addAcc) }
        Group("Cadangan") {
            Item(Icons.Filled.FileUpload, "Ekspor data", "Simpan cadangan ke file JSON", exp)
            Item(Icons.Filled.FileDownload, "Impor data", "Pulihkan dari file cadangan", imp)
        }
    }
}

@Composable fun AccSheet(st: Store, a: Acc, close: () -> Unit) {
    var name by remember { mutableStateOf(a.name) }
    var g by remember { mutableStateOf(a.group) }
    var ini by remember { mutableStateOf(if (a.init != 0L) Math.abs(a.init).toString() else "") }
    var tg by remember { mutableStateOf(if (a.target > 0) a.target.toString() else "") }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (a.id == 0L) "Aset baru" else "Ubah aset", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text("Nama aset") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Pick("Kelompok", GROUPS.map { it to it }, g) { g = it }
            Num(ini, { ini = it }, "Saldo awal")
            Num(tg, { tg = it }, "Target tabungan (opsional)")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (a.id != 0L) OutlinedButton(onClick = { st.accs.removeAll { it.id == a.id }; st.txs.removeAll { it.acc == a.id || it.to == a.id }; st.save(); close() }) { Text("Hapus") }
                Button(onClick = {
                    val n = name.trim()
                    if (n.isNotEmpty()) {
                        val v = ini.toLongOrNull() ?: 0L
                        val na = Acc(if (a.id == 0L) System.currentTimeMillis() else a.id, n, g, if (g == "Utang") -v else v, tg.toLongOrNull() ?: 0L)
                        val i = st.accs.indexOfFirst { it.id == a.id }
                        if (i >= 0) st.accs[i] = na else st.accs.add(na)
                        st.save(); close()
                    }
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Y, contentColor = Color.Black)) { Text("Simpan") }
            }
        }
    }
}

@Composable fun TxSheet(st: Store, t: Tx, close: () -> Unit) {
    val ctx = LocalContext.current
    var type by remember { mutableIntStateOf(t.type) }
    var from by remember { mutableLongStateOf(t.acc) }
    var to by remember { mutableLongStateOf(if (t.to != 0L) t.to else st.accs.firstOrNull { it.id != t.acc }?.id ?: 0L) }
    var cat by remember { mutableStateOf(t.cat) }
    var amt by remember { mutableStateOf(if (t.amt > 0) t.amt.toString() else "") }
    var note by remember { mutableStateOf(t.note) }
    var day by remember { mutableLongStateOf(t.date) }
    val opts = st.accs.map { it.id to it.name }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Pendapatan", "Pengeluaran", "Transfer").forEachIndexed { i, s -> Chip(s, type == i) { type = i; cat = "" } } }
            Num(amt, { amt = it }, "Jumlah")
            Pick(if (type == 2) "Dari aset" else "Aset", opts, from) { from = it }
            if (type == 2) Pick("Ke aset", opts, to) { to = it }
            if (type < 2) Pick("Kategori", (if (type == 0) CI else CE).map { it to it }, cat) { cat = it }
            OutlinedButton(onClick = { val d = ld(day); DatePickerDialog(ctx, { _, y, m, dd -> day = LocalDate.of(y, m + 1, dd).toEpochDay() }, d.year, d.monthValue - 1, d.dayOfMonth).show() }, modifier = Modifier.fillMaxWidth()) { Text(ld(day).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID))) }
            OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (t.id != 0L) OutlinedButton(onClick = { st.txs.removeAll { it.id == t.id }; st.save(); close() }) { Text("Hapus") }
                Button(onClick = {
                    val a = amt.toLongOrNull() ?: 0L
                    if (a > 0 && from != 0L && (type != 2 || (to != 0L && to != from))) {
                        val nt = Tx(if (t.id == 0L) System.currentTimeMillis() else t.id, type, from, if (type == 2) to else 0L, if (type == 2) "" else cat.ifEmpty { "Lainnya" }, a, note.trim(), day)
                        val i = st.txs.indexOfFirst { it.id == t.id }
                        if (i >= 0) st.txs[i] = nt else st.txs.add(nt)
                        st.save(); close()
                    } else Toast.makeText(ctx, "Lengkapi jumlah dan aset", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Y, contentColor = Color.Black)) { Text("Simpan") }
            }
        }
    }
}

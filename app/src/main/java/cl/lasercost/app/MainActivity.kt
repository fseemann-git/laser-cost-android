package cl.lasercost.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private data class MaterialItem(
    val name: String, val thickness: String, val width: Double,
    val height: Double, val price: Double
) {
    val area get() = width * height
    val costPerCm2 get() = if (area > 0) price / area else 0.0
}

private data class MachineItem(
    val id: String,
    val name: String,
    val investment: Double,
    val months: Double,
    val hours: Double,
    val operation: Double,
    val labor: Double
) {
    val amortizationPerMinute: Double
        get() = if (months > 0.0 && hours > 0.0) investment / (months * hours * 60.0) else 0.0
}

private data class Quote(
    val kind: String, val quantity: Int, val total: Double, val unit: Double,
    val date: String
)

private fun money(value: Double): String =
    "$" + NumberFormat.getNumberInstance(Locale("es", "CL")).format(value.roundToLong())

private fun number(value: String): Double = value.replace(",", ".").toDoubleOrNull() ?: 0.0

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LaserCostApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaserCostApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("laser_cost", Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }

    var waste by remember { mutableStateOf(prefs.getString("waste", "15") ?: "15") }
    var overhead by remember { mutableStateOf(prefs.getString("overhead", "10") ?: "10") }
    var margin by remember { mutableStateOf(prefs.getString("margin", "35") ?: "35") }
    var vatEnabled by remember { mutableStateOf(prefs.getBoolean("vat", true)) }

    val machines = remember {
        mutableStateListOf<MachineItem>().apply {
            try {
                val arr = JSONArray(prefs.getString("machines", "[]") ?: "[]")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(MachineItem(o.getString("id"), o.getString("name"), o.optDouble("investment"),
                        o.optDouble("months"), o.optDouble("hours"), o.optDouble("operation"), o.optDouble("labor")))
                }
            } catch (_: Exception) { }
        }
    }
    var selectedMachineId by remember { mutableStateOf(prefs.getString("selected_machine_id", "") ?: "") }

    val materials = remember {
        mutableStateListOf<MaterialItem>().apply {
            val raw = prefs.getString("materials", "[]") ?: "[]"
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(MaterialItem(o.getString("name"), o.optString("thickness"),
                        o.optDouble("width"), o.optDouble("height"), o.optDouble("price")))
                }
            } catch (_: Exception) { }
        }
    }
    val history = remember {
        mutableStateListOf<Quote>().apply {
            try {
                val arr = JSONArray(prefs.getString("history", "[]") ?: "[]")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(Quote(o.getString("kind"), o.getInt("quantity"),
                        o.getDouble("total"), o.getDouble("unit"), o.getString("date")))
                }
            } catch (_: Exception) { }
        }
    }

    fun persist() {
        val ma = JSONArray()
        materials.forEach { ma.put(JSONObject().put("name", it.name).put("thickness", it.thickness)
            .put("width", it.width).put("height", it.height).put("price", it.price)) }
        val ha = JSONArray()
        history.forEach { ha.put(JSONObject().put("kind", it.kind).put("quantity", it.quantity)
            .put("total", it.total).put("unit", it.unit).put("date", it.date)) }
        val mc = JSONArray()
        machines.forEach { mc.put(JSONObject().put("id", it.id).put("name", it.name)
            .put("investment", it.investment).put("months", it.months).put("hours", it.hours)
            .put("operation", it.operation).put("labor", it.labor)) }
        prefs.edit().putString("waste", waste).putString("overhead", overhead)
            .putString("margin", margin).putBoolean("vat", vatEnabled)
            .putString("materials", ma.toString()).putString("history", ha.toString())
            .putString("machines", mc.toString()).putString("selected_machine_id", selectedMachineId).apply()
    }

    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Icon(Icons.Filled.Calculate, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Laser Cost", fontWeight = FontWeight.Bold) } }) },
            bottomBar = {
                NavigationBar {
                    val destinations = listOf(
                        Triple("Cotizar", Icons.Filled.Calculate, "Calcular costos y cotizar"),
                        Triple("Materiales", Icons.Filled.Category, "Administrar materiales"),
                        Triple("Máquina", Icons.Filled.Settings, "Configurar máquina"),
                        Triple("Historial", Icons.Filled.History, "Ver cotizaciones guardadas")
                    )
                    destinations.forEachIndexed { i, destination ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(destination.second, contentDescription = destination.third) },
                            label = { Text(destination.first) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                when (tab) {
                    0 -> CalculatorScreen(materials, machines, selectedMachineId,
                        { selectedMachineId = it; persist() }, waste, { waste = it; persist() },
                        overhead, { overhead = it; persist() }, margin, { margin = it; persist() },
                        vatEnabled, { vatEnabled = it; persist() }, onSave = { q ->
                            history.add(0, q); persist()
                        })
                    1 -> MaterialsScreen(materials, onChange = { persist() })
                    2 -> MachineScreen(machines, selectedMachineId,
                        onSelect = { selectedMachineId = it; persist() },
                        onChange = { persist() })
                    else -> HistoryScreen(history, onClear = { history.clear(); persist() })
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, onValue: (String) -> Unit,
                  modifier: Modifier = Modifier, suffix: String = "") {
    OutlinedTextField(value = value, onValueChange = onValue, label = { Text(label) },
        modifier = modifier.fillMaxWidth(), singleLine = true,
        trailingIcon = if (suffix.isNotEmpty()) ({ Text(suffix, modifier = Modifier.padding(end = 8.dp)) }) else null)
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), content = {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        content()
    })
}

@Composable
private fun ResultLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalculatorScreen(
    materials: List<MaterialItem>, machines: List<MachineItem>, selectedMachineId: String,
    onMachineSelected: (String) -> Unit, waste: String, setWaste: (String) -> Unit,
    overhead: String, setOverhead: (String) -> Unit,
    margin: String, setMargin: (String) -> Unit, vatEnabled: Boolean,
    setVatEnabled: (Boolean) -> Unit, onSave: (Quote) -> Unit
) {
    var kind by remember { mutableStateOf("Corte") }
    var selected by remember { mutableIntStateOf(-1) }
    var pieceW by remember { mutableStateOf("10") }
    var pieceH by remember { mutableStateOf("10") }
    var quantity by remember { mutableStateOf("1") }
    var laserMinutes by remember { mutableStateOf("10") }
    var prepMinutes by remember { mutableStateOf("5") }
    var otherCosts by remember { mutableStateOf("0") }
    var saved by remember { mutableStateOf(false) }
    var machineExpanded by remember { mutableStateOf(false) }
    val machine = machines.firstOrNull { it.id == selectedMachineId }
    val mat = materials.getOrNull(selected)
    val qty = number(quantity).toInt().coerceAtLeast(1)
    val time = number(laserMinutes).coerceAtLeast(0.0) + number(prepMinutes).coerceAtLeast(0.0)
    val materialCost = (mat?.costPerCm2 ?: 0.0) * number(pieceW) * number(pieceH) * qty *
        (1.0 + number(waste).coerceAtLeast(0.0) / 100.0)
    val depreciation = time * (machine?.amortizationPerMinute ?: 0.0)
    val operation = time * (machine?.operation ?: 0.0)
    val labor = time * (machine?.labor ?: 0.0) / 60.0
    val direct = materialCost + depreciation + operation + labor + number(otherCosts)
    val indirect = direct * number(overhead).coerceAtLeast(0.0) / 100.0
    val totalCost = direct + indirect
    val marginRate = (number(margin) / 100.0).coerceIn(0.0, 0.99)
    val net = totalCost / (1.0 - marginRate)
    val profit = net - totalCost
    val vat = if (vatEnabled) net * 0.19 else 0.0
    val total = net + vat

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Section("Máquina de trabajo") {
            if (machines.isEmpty()) {
                Text("Primero registra una máquina en la sección Máquina. No hay una máquina predeterminada.")
            } else {
                ExposedDropdownMenuBox(expanded = machineExpanded, onExpandedChange = { machineExpanded = it }) {
                    OutlinedTextField(value = machine?.name ?: "Seleccionar máquina",
                        onValueChange = {}, readOnly = true, label = { Text("Seleccionar máquina") },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = machineExpanded, onDismissRequest = { machineExpanded = false }) {
                        machines.forEach { item ->
                            DropdownMenuItem(text = { Text(item.name) }, onClick = {
                                onMachineSelected(item.id); machineExpanded = false; saved = false
                            })
                        }
                    }
                }
                if (machine != null) Text("Amortización: ${money(machine.amortizationPerMinute)} / min")
            }
        }
        Section("Tipo de trabajo") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Corte", "Grabado", "Corte + grabado").forEach { option ->
                    FilterChip(selected = kind == option, onClick = { kind = option; saved = false },
                        label = { Text(option) })
                }
            }
        }
        Section("Material") {
            if (materials.isEmpty()) Text("Agrega materiales en la sección Materiales. Por ahora el costo de material será $0.")
            else {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(value = if (mat == null) "Seleccionar material" else "${mat.name} · ${mat.thickness}",
                        onValueChange = {}, readOnly = true, label = { Text("Material y espesor") },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        materials.forEachIndexed { i, item ->
                            DropdownMenuItem(text = { Text("${item.name} · ${item.thickness}") },
                                onClick = { selected = i; expanded = false; saved = false })
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Ancho pieza (cm)", pieceW, { pieceW = it; saved = false }, Modifier.weight(1f))
                Field("Alto pieza (cm)", pieceH, { pieceH = it; saved = false }, Modifier.weight(1f))
            }
            Field("Cantidad de piezas", quantity, { quantity = it; saved = false })
            Text("Desperdicio estimado: ${waste}%")
            Text("El área rectangular puede sobreestimar piezas irregulares; no calcula anidamiento real.")
        }
        Section("Tiempo y otros costos") {
            Field("Tiempo total de láser del pedido (min)", laserMinutes, { laserMinutes = it; saved = false })
            Field("Tiempo de preparación (min)", prepMinutes, { prepMinutes = it; saved = false })
            Field("Otros costos directos (CLP)", otherCosts, { otherCosts = it; saved = false })
            Text("El tiempo de láser corresponde al pedido completo, no a cada unidad.")
        }
        Section("Parámetros de cotización") {
            Field("Desperdicio estimado (%)", waste, setWaste)
            Field("Gastos indirectos (%)", overhead, setOverhead)
            Field("Margen sobre precio neto (%)", margin, setMargin)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Aplicar IVA (19%)")
                Switch(checked = vatEnabled, onCheckedChange = setVatEnabled)
            }
            Text("El margen se calcula sobre el precio neto de venta y debe ser menor al 100%.")
        }
        Section("Cotización") {
            ResultLine("Costo material", money(materialCost))
            ResultLine("Costo por cm²", if (mat == null) "Sin material" else money(mat.costPerCm2))
            ResultLine("Amortización", money(depreciation))
            ResultLine("Operación y mantenimiento", money(operation))
            ResultLine("Mano de obra", money(labor))
            ResultLine("Otros costos", money(number(otherCosts)))
            ResultLine("Gastos indirectos (${overhead}%)", money(indirect))
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            ResultLine("Costo total", money(totalCost), true)
            ResultLine("Utilidad", money(profit))
            ResultLine("Precio neto", money(net))
            ResultLine("IVA ${if (vatEnabled) "(19%)" else "(excluido)"}", money(vat))
            ResultLine("PRECIO TOTAL", money(total), true)
            ResultLine("PRECIO POR UNIDAD", money(total / qty), true)
            Button(onClick = {
                val stamp = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CL")).format(java.util.Date())
                onSave(Quote(kind, qty, total, total / qty, stamp)); saved = true
            }, modifier = Modifier.fillMaxWidth(),
                enabled = machine != null && number(quantity) > 0 && marginRate < 1.0) {
                Icon(Icons.Filled.Save, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(if (saved) "Cotización guardada" else "Guardar cotización")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MaterialsScreen(materials: MutableList<MaterialItem>, onChange: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var thickness by remember { mutableStateOf("3 mm") }
    var width by remember { mutableStateOf("40") }
    var height by remember { mutableStateOf("40") }
    var price by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Materiales y espesores", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Button(onClick = { show = true }) { Icon(Icons.Filled.Add, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Agregar") }
        }
        Text("Cada combinación de material y espesor se guarda por separado.")
        LazyColumn {
            items(materials.toList()) { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${item.name} · ${item.thickness}", fontWeight = FontWeight.Bold)
                        Text("Plancha: ${item.width} × ${item.height} cm · Precio: ${money(item.price)}")
                        Text("Superficie: ${"%.2f".format(Locale.US, item.area)} cm²")
                        Text("Costo: ${money(item.costPerCm2)} / cm²", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { materials.remove(item); onChange() }) { Icon(Icons.Filled.Delete, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Eliminar") }
                    }
                }
            }
        }
    }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text("Nuevo material") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Field("Nombre", name, { name = it })
                Field("Espesor (ej. 3 mm)", thickness, { thickness = it })
                Field("Ancho plancha (cm)", width, { width = it })
                Field("Alto plancha (cm)", height, { height = it })
                Field("Precio plancha (CLP)", price, { price = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && number(width) > 0 && number(height) > 0 && number(price) >= 0) {
                    materials.add(MaterialItem(name.trim(), thickness.trim(), number(width), number(height), number(price)))
                    onChange(); show = false; name = ""; price = ""
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = { show = false }) { Text("Cancelar") } }
    )
}

@Composable
private fun MachineScreen(
    machines: MutableList<MachineItem>, selectedMachineId: String,
    onSelect: (String) -> Unit, onChange: () -> Unit
) {
    var show by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var investment by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("24") }
    var hours by remember { mutableStateOf("20") }
    var operation by remember { mutableStateOf("10") }
    var labor by remember { mutableStateOf("5000") }

    fun openEditor(machine: MachineItem? = null) {
        editingId = machine?.id
        name = machine?.name ?: ""
        investment = machine?.investment?.toString() ?: ""
        months = machine?.months?.toString() ?: "24"
        hours = machine?.hours?.toString() ?: "20"
        operation = machine?.operation?.toString() ?: "10"
        labor = machine?.labor?.toString() ?: "5000"
        show = true
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mis máquinas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Button(onClick = { openEditor() }) {
                Icon(Icons.Filled.Add, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Agregar")
            }
        }
        Text("Cada máquina conserva su propia inversión, uso y costos operativos.")
        if (machines.isEmpty()) Text("No hay máquinas registradas. Agrega una para poder cotizar.")
        LazyColumn {
            items(machines.toList(), key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = selectedMachineId == item.id, onClick = { onSelect(item.id) })
                            Column(Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold)
                                Text("Inversión: ${money(item.investment)} · ${item.hours} h/mes")
                            }
                        }
                        Text("Recuperación: ${item.months} meses · Amortización: ${money(item.amortizationPerMinute)}/min")
                        Text("Operación: ${money(item.operation)}/min · Mano de obra: ${money(item.labor)}/h")
                        Row {
                            TextButton(onClick = { openEditor(item) }) { Text("Editar") }
                            TextButton(onClick = {
                                machines.remove(item)
                                if (selectedMachineId == item.id) onSelect(machines.firstOrNull()?.id ?: "")
                                onChange()
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Spacer(Modifier.width(4.dp)); Text("Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(if (editingId == null) "Agregar máquina" else "Editar máquina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Field("Nombre de la máquina", name, { name = it })
                Field("Inversión inicial (CLP)", investment, { investment = it })
                Field("Plazo de recuperación (meses)", months, { months = it })
                Field("Uso estimado (horas mensuales)", hours, { hours = it })
                Field("Operación y mantenimiento (CLP/min)", operation, { operation = it })
                Field("Mano de obra (CLP/hora)", labor, { labor = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && number(investment) >= 0 && number(months) > 0 && number(hours) > 0) {
                    val item = MachineItem(editingId ?: java.util.UUID.randomUUID().toString(),
                        name.trim(), number(investment), number(months), number(hours),
                        number(operation), number(labor))
                    val index = machines.indexOfFirst { it.id == item.id }
                    if (index >= 0) machines[index] = item else machines.add(item)
                    if (selectedMachineId.isBlank()) onSelect(item.id)
                    onChange(); show = false
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = { show = false }) { Text("Cancelar") } }
    )
}

@Composable
private fun HistoryScreen(history: List<Quote>, onClear: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Cotizaciones guardadas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = onClear, enabled = history.isNotEmpty()) { Text("Vaciar") }
        }
        if (history.isEmpty()) Text("Todavía no hay cotizaciones guardadas.")
        LazyColumn {
            items(history) { q ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(q.kind, fontWeight = FontWeight.Bold)
                        Text(q.date)
                        Text("Cantidad: ${q.quantity}")
                        ResultLine("Total", money(q.total), true)
                        ResultLine("Por unidad", money(q.unit))
                    }
                }
            }
        }
    }
}

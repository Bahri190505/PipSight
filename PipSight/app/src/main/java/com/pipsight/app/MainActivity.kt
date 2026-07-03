package com.pipsight.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.pipsight.app.data.MonthlyPerformance
import com.pipsight.app.data.Trade
import com.pipsight.app.data.TradeDirection
import com.pipsight.app.data.TradeResult
import com.pipsight.app.network.EconomicEvent
import com.pipsight.app.ui.PipSightUiState
import com.pipsight.app.ui.PipSightViewModel
import com.pipsight.app.ui.PipSightViewModelFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PipSightRoot() }
    }
}

@Composable
fun PipSightRoot() {
    val context = LocalContext.current
    val container = (context.applicationContext as com.pipsight.app.PipSightApp).container
    val viewModel: PipSightViewModel = viewModel(
        factory = PipSightViewModelFactory(container.tradeRepository, container.calendarRepository)
    )
    val state by viewModel.uiState.collectAsState()

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color(0xFF20B486),
            secondary = Color(0xFFF0B83F),
            surface = Color(0xFFFFFFFF),
            background = Color(0xFFF3F6FA),
            onBackground = Color(0xFF17212B),
            onSurface = Color(0xFF17212B)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF3F6FA)) {
            PipSightScreen(state, viewModel)
        }
    }
}

@Composable
fun PipSightScreen(state: PipSightUiState, viewModel: PipSightViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Text(
                "septian ulum bahari",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                textAlign = TextAlign.Center,
                color = Color(0xFF9AA7B4),
                style = MaterialTheme.typography.labelSmall
            )
        },
        topBar = {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = Color(0xFF20B486), modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PipSight", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("Jurnal & Analisis Trading", color = Color(0xFF667383))
                    }
                }
                Spacer(Modifier.height(16.dp))
                TabRow(selectedTabIndex = selectedTab, containerColor = Color(0xFFFFFFFF), contentColor = Color(0xFF20B486)) {
                    listOf("Dashboard", "Logger", "Kalender").forEachIndexed { index, title ->
                        Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> DashboardTab(state, viewModel)
                1 -> LoggerTab(state, viewModel)
                else -> CalendarTab(state, viewModel)
            }
        }
    }
}

@Composable
fun DashboardTab(state: PipSightUiState, viewModel: PipSightViewModel) {
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroPanel(state)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Trades", state.stats.totalTrades.toString(), Modifier.weight(1f))
                MetricCard("Win-rate", "${(state.stats.winRate * 100).toInt()}%", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Avg R:R", String.format("%.2f", state.stats.averageRiskReward), Modifier.weight(1f))
                MetricCard("Open", state.stats.openTrades.toString(), Modifier.weight(1f))
            }
        }
        item {
            PerformanceChart(state.stats.monthlyPerformance)
        }
        item {
            SectionTitle("Trade Terbaru", Icons.Default.EditNote)
        }
        items(state.trades) { trade ->
            TradeCard(trade, onDelete = { viewModel.deleteTrade(trade) })
        }
    }
}

@Composable
fun HeroPanel(state: PipSightUiState) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(Color(0xFFE8FFF4), Color(0xFFFFF4D6), Color(0xFFEAF1FF))))
                .padding(18.dp)
        ) {
            Column {
                Text("Trading clarity starts here", color = Color(0xFF20B486), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Catat setup, ukur risiko, baca performa bulanan, dan evaluasi screenshot chart dalam satu jurnal.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(16.dp))
                Text("${state.trades.count { it.result == TradeResult.WIN }} winning setup tersimpan", color = Color(0xFF667383))
            }
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Color(0xFF667383), style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun PerformanceChart(data: List<MonthlyPerformance>) {
    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF))) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle("Performa Bulanan", Icons.Default.Analytics)
            Spacer(Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                val points = if (data.isEmpty()) listOf(0.0, 4.0, 2.0, 7.0, 5.0) else data.map { it.points }
                val maxValue = max(1.0, points.maxOf { kotlin.math.abs(it) })
                val stepX = size.width / max(1, points.lastIndex)
                val centerY = size.height / 2f
                drawLine(Color(0xFFE1E8EF), Offset(0f, centerY), Offset(size.width, centerY), strokeWidth = 2f)
                val path = Path()
                points.forEachIndexed { index, value ->
                    val x = index * stepX
                    val y = centerY - ((value / maxValue) * centerY * 0.8f).toFloat()
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(Color(0xFFF0B83F), radius = 5f, center = Offset(x, y))
                }
                drawPath(path, Color(0xFF20B486), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
            Text("Garis naik berarti akumulasi profit points membaik.", color = Color(0xFF667383), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoggerTab(state: PipSightUiState, viewModel: PipSightViewModel) {
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            viewModel.updateForm { form -> form.copy(screenshotUri = it.toString()) }
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Trade Logger", Icons.Default.EditNote)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.form.symbol, { viewModel.updateForm { f -> f.copy(symbol = it) } }, label = { Text("Symbol") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.form.lotSize, { viewModel.updateForm { f -> f.copy(lotSize = it) } }, label = { Text("Lot") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = state.form.direction == TradeDirection.BUY, onClick = { viewModel.updateForm { it.copy(direction = TradeDirection.BUY) } }, label = { Text("BUY") })
            FilterChip(selected = state.form.direction == TradeDirection.SELL, onClick = { viewModel.updateForm { it.copy(direction = TradeDirection.SELL) } }, label = { Text("SELL") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.form.entry, { viewModel.updateForm { f -> f.copy(entry = it) } }, label = { Text("Entry") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.form.exit, { viewModel.updateForm { f -> f.copy(exit = it) } }, label = { Text("Exit") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.form.stopLoss, { viewModel.updateForm { f -> f.copy(stopLoss = it) } }, label = { Text("Stop Loss") }, modifier = Modifier.weight(1f))
            OutlinedTextField(state.form.takeProfit, { viewModel.updateForm { f -> f.copy(takeProfit = it) } }, label = { Text("Take Profit") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.form.strategy, { viewModel.updateForm { f -> f.copy(strategy = it) } }, label = { Text("Strategi") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.form.notes, { viewModel.updateForm { f -> f.copy(notes = it) } }, label = { Text("Catatan Evaluasi") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        AttachmentBox(state.form.screenshotUri) { imagePicker.launch(arrayOf("image/*")) }
        Button(
            onClick = viewModel::saveTrade,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20B486)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Simpan Trade", color = Color(0xFF06120D), fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun AttachmentBox(uri: String?, onPick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = Color(0xFFF6C85F))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Attachment Setup", fontWeight = FontWeight.Bold)
                Text(if (uri == null) "Tap untuk unggah screenshot chart MetaTrader" else "Screenshot sudah dipilih", color = Color(0xFF667383))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarTab(state: PipSightUiState, viewModel: PipSightViewModel) {
    var selectedImpact by remember { mutableIntStateOf(0) }
    val filters = listOf("Semua", "High", "Medium", "Low")
    val filteredEvents = remember(state.events, selectedImpact) {
        val selected = filters[selectedImpact]
        if (selected == "Semua") state.events else state.events.filter { it.impact.equals(selected, ignoreCase = true) }
    }
    val groupedEvents = remember(filteredEvents) { filteredEvents.groupBy { it.groupLabel } }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Kalender Ekonomi", Icons.Default.CalendarMonth, Modifier.weight(1f))
                IconButton(onClick = viewModel::refreshCalendar) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color(0xFF20B486))
                }
            }
        }
        item {
            MarketImpactRadar(state.events)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                filters.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedImpact == index,
                        onClick = { selectedImpact = index },
                        label = { Text(label) }
                    )
                }
            }
        }
        if (state.loadingEvents) {
            item { Text("Mengambil kalender ekonomi realtime dan sumber resmi...", color = Color(0xFF667383)) }
        }
        groupedEvents.forEach { (group, events) ->
            item {
                Text(
                    group,
                    color = Color(0xFF7A8794),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            items(events) { event -> EventCard(event) }
        }
    }
}

@Composable
fun MarketImpactRadar(events: List<EconomicEvent>) {
    val highImpact = events.count { it.impact.equals("High", ignoreCase = true) }
    val upcoming = events.count { it.status.equals("Upcoming", ignoreCase = true) || it.status.equals("Today", ignoreCase = true) }
    val released = events.count { it.status.equals("Released", ignoreCase = true) }
    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 10.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Market Impact Radar", color = Color(0xFF20B486), fontWeight = FontWeight.Black)
            Text(
                "$upcoming upcoming event, $released released news, dan $highImpact high-impact item terpantau dari sumber resmi.",
                color = Color(0xFF17212B),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Isi FINNHUB_API_KEY untuk calendar feed realtime seperti broker app; Federal Reserve dan BLS tetap jadi fallback resmi.",
                color = Color(0xFF667383),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun TradeCard(trade: Trade, onDelete: () -> Unit) {
    val date = remember(trade.date) { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(trade.date)) }
    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (trade.screenshotUri != null) {
                AsyncImage(
                    model = trade.screenshotUri,
                    contentDescription = "Screenshot setup",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).background(Color(0xFFE7EDF4), RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(trade.symbol, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    Text(trade.result.name, color = resultColor(trade.result), fontWeight = FontWeight.Bold)
                }
                Text("${trade.direction} | R:R ${String.format("%.2f", trade.riskReward)} | $date", color = Color(0xFF667383))
                Text(trade.strategy, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFFF6B6B))
            }
        }
    }
}

@Composable
fun EventCard(event: EconomicEvent) {
    val uriHandler = LocalUriHandler.current
    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CountryBadge(event.countryCode)
                Column(Modifier.weight(1f)) {
                    Text(event.title, fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImpactBars(event.impact)
                        Text(event.time, color = Color(0xFF7A8794), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        event.status,
                        color = statusColor(event.status),
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        event.impact,
                        color = impactColor(event.impact),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NewsValue("Actual", event.actual ?: "-")
                NewsValue("Forecast", event.forecast ?: "-")
                NewsValue("Previous", event.previous ?: "-")
            }
            Text(event.tradingNote, color = Color(0xFF667383), style = MaterialTheme.typography.bodySmall)
            Text(
                "Source: ${event.source}",
                modifier = Modifier.clickable(enabled = event.sourceUrl.isNotBlank()) {
                    uriHandler.openUri(event.sourceUrl)
                },
                color = Color(0xFF20B486),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NewsValue(label: String, value: String) {
    Column(Modifier.width(96.dp)) {
        Text(label, color = Color(0xFF7A8794), style = MaterialTheme.typography.labelSmall)
        Text(value, color = Color(0xFF17212B), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CountryBadge(countryCode: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(countryColor(countryCode), RoundedCornerShape(21.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(countryCode.take(3), color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
        }
        Text(countryCode.take(3), color = Color(0xFF17212B), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ImpactBars(impact: String) {
    val active = when (impact.lowercase()) {
        "high" -> 3
        "medium" -> 2
        else -> 1
    }
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(18.dp)
                    .background(
                        if (index < active) impactColor(impact) else Color(0xFFD9E0E8),
                        RoundedCornerShape(3.dp)
                    )
            )
        }
    }
}

@Composable
fun SectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFF20B486))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
    }
}

fun resultColor(result: TradeResult): Color = when (result) {
    TradeResult.WIN -> Color(0xFF20B486)
    TradeResult.LOSS -> Color(0xFFFF6B6B)
    TradeResult.BREAK_EVEN -> Color(0xFFF6C85F)
    TradeResult.OPEN -> Color(0xFF667383)
}

fun impactColor(impact: String): Color = when (impact.lowercase()) {
    "high" -> Color(0xFFFF6B6B)
    "medium" -> Color(0xFFF6C85F)
    else -> Color(0xFF20B486)
}

fun statusColor(status: String): Color = when (status.lowercase()) {
    "upcoming" -> Color(0xFFF6C85F)
    "today" -> Color(0xFFFF6B6B)
    "released" -> Color(0xFF20B486)
    else -> Color(0xFF667383)
}

fun countryColor(countryCode: String): Color = when (countryCode.uppercase().take(3)) {
    "US" -> Color(0xFF4666D9)
    "JP" -> Color(0xFFD9345C)
    "EU", "EMU", "EA" -> Color(0xFF355AC8)
    "GB", "UK" -> Color(0xFF223B7A)
    "AU", "NZ" -> Color(0xFF1B4F9C)
    "CN" -> Color(0xFFE84141)
    "KR" -> Color(0xFF5869D8)
    "CA" -> Color(0xFFE24A4A)
    "CH" -> Color(0xFFE53E3E)
    else -> Color(0xFF20B486)
}

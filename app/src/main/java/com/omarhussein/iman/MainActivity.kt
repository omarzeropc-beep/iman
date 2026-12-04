package com.omarhussein.iman

import android.os.Bundle
import android.app.Activity
import android.Manifest
import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import java.text.SimpleDateFormat
import java.net.URL
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omarhussein.iman.ui.theme.ImanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PrayerRefreshScheduler.enqueue(this)
        setContent {
            var darkMode by remember { mutableStateOf(getSharedPreferences("iman_settings", MODE_PRIVATE).getBoolean("dark_mode", false)) }
            var prayerTimes by remember { mutableStateOf(readCachedPrayerTimes(this@MainActivity)) }
            var prayerLoading by remember { mutableStateOf(prayerTimes.isEmpty()) }
            var prayerError by remember { mutableStateOf(false) }
            var selectedCity by remember { mutableStateOf(getSharedPreferences("iman_settings", MODE_PRIVATE).getString("city", "القاهرة") ?: "القاهرة") }
            LaunchedEffect(selectedCity) {
                while (true) {
                    if (prayerTimes.isEmpty()) prayerLoading = true
                    prayerError = false
                    try {
                        val latestTimes = loadPrayerTimes(selectedCity)
                        prayerTimes = latestTimes
                        getSharedPreferences("iman_settings", MODE_PRIVATE).edit()
                            .putString("cached_prayer_times", JSONObject(latestTimes).toString())
                            .putString("cached_prayer_city", selectedCity)
                            .putString("cached_prayer_date", LocalDate.now().toString())
                            .apply()
                        schedulePrayerAlerts(this@MainActivity, latestTimes, getSharedPreferences("iman_settings", MODE_PRIVATE).getBoolean("prayer_alerts", false))
                    } catch (_: Exception) {
                        prayerError = true
                    } finally {
                        prayerLoading = false
                    }
                    delay(if (prayerError) 30 * 60 * 1000L else 6 * 60 * 60 * 1000L)
                }
            }
            ImanTheme(darkTheme = darkMode) {
                ImanHome(darkMode, { value -> darkMode = value; getSharedPreferences("iman_settings", MODE_PRIVATE).edit().putBoolean("dark_mode", value).apply() }, prayerTimes, prayerLoading, prayerError, selectedCity, { city -> selectedCity = city; getSharedPreferences("iman_settings", MODE_PRIVATE).edit().putString("city", city).apply() })
            }
        }
    }
}

private fun readCachedPrayerTimes(context: android.content.Context): Map<String, String> {
    val raw = context.getSharedPreferences("iman_settings", android.content.Context.MODE_PRIVATE)
        .getString("cached_prayer_times", null) ?: return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        json.keys().asSequence().associateWith { key -> json.getString(key) }
    }.getOrDefault(emptyMap())
}

private val Royal = Color(0xFF403052)
private val Champagne = Color(0xFFD6BD91)

@Composable
private fun ImanHome(darkMode: Boolean, onThemeChange: (Boolean) -> Unit, prayerTimes: Map<String, String>, prayerLoading: Boolean, prayerError: Boolean, selectedCity: String, onCityChange: (String) -> Unit) {
    var selected by remember { mutableStateOf("الرئيسية") }
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = ink.copy(alpha = .62f)
    val tabs = listOf(
        "الرئيسية" to Icons.Rounded.Home,
        "القرآن" to Icons.Rounded.AutoStories,
        "الأذكار" to Icons.Rounded.Mosque,
        "الإذاعة" to Icons.Rounded.Headphones,
        "المزيد" to Icons.Rounded.Settings
    )

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                if (darkMode) listOf(Color(0xFF17131D), Color(0xFF292033))
                else listOf(Color(0xFFF8F5FA), Color(0xFFECE5F1))
            )
        )
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 70.dp, end = 10.dp)
                .size(190.dp).blur(65.dp)
                .background(Champagne.copy(alpha = if (darkMode) .12f else .28f), CircleShape)
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("السلام عليكم", color = muted, fontSize = 14.sp)
                    Text("إيمان", color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("سكينةٌ في كل وقت", color = muted, fontSize = 13.sp)
                }
                GlassSurface {
                    Text("هـ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                }
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                when (selected) {
                    "الرئيسية" -> HomeContent(ink = ink, muted = muted, prayerTimes = prayerTimes, prayerLoading = prayerLoading, prayerError = prayerError, selectedCity = selectedCity)
                    "المزيد" -> SettingsContent(darkMode = darkMode, onThemeChange = onThemeChange, selectedCity = selectedCity, onCityChange = onCityChange, prayerTimes = prayerTimes, onNavigate = { selected = it })
                    "القبلة" -> QiblaContent(selectedCity)
                    "التقويم" -> CalendarContent()
                    "الأحاديث المحفوظة" -> SavedHadithContent()
                    "الأذكار" -> AdhkarContent(ink = ink, muted = muted)
                    "القرآن" -> QuranContent(ink = ink, muted = muted)
                    "الإذاعة" -> RadioContent(ink = ink, muted = muted)
                    else -> SectionPlaceholder(title = selected, ink = ink, muted = muted)
                }
            }

            GlassSurface(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { (label, icon) ->
                        val active = selected == label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clip(RoundedCornerShape(15.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = .12f) else Color.Transparent)
                                .clickable { selected = label }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(icon, contentDescription = label, tint = if (active) MaterialTheme.colorScheme.primary else muted, modifier = Modifier.size(21.dp))
                            Text(label, color = if (active) MaterialTheme.colorScheme.primary else muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(ink: Color, muted: Color, prayerTimes: Map<String, String>, prayerLoading: Boolean, prayerError: Boolean, selectedCity: String) {
    var nextPrayerName by remember { mutableStateOf("جاري التحديد") }
    var remainingTime by remember { mutableStateOf("--:--:--") }
    var progressFraction by remember { mutableStateOf(0f) }
    var nextPrayerClock by remember { mutableStateOf("--:--") }
    LaunchedEffect(prayerTimes) {
        while (true) {
            if (prayerTimes.isNotEmpty()) {
                val now = LocalDateTime.now()
                val ordered = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
                val moments = ordered.mapNotNull { name -> prayerTimes[name]?.take(5)?.let { raw ->
                    runCatching { name to LocalDateTime.of(LocalDate.now(), LocalTime.parse(raw, DateTimeFormatter.ofPattern("HH:mm"))) }.getOrNull()
                } }
                val upcoming = moments.map { (name, moment) -> name to if (moment.isAfter(now)) moment else moment.plusDays(1) }.minByOrNull { it.second }
                val previous = moments.map { (_, moment) -> if (moment.isAfter(now)) moment.minusDays(1) else moment }.maxOrNull()
                if (upcoming != null) {
                    nextPrayerName = upcoming.first
                    nextPrayerClock = upcoming.second.format(DateTimeFormatter.ofPattern("h:mm a", Locale("ar", "EG")))
                    val seconds = Duration.between(now, upcoming.second).seconds.coerceAtLeast(0)
                    remainingTime = "%02d:%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60, seconds % 60)
                    if (previous != null) {
                        val interval = Duration.between(previous, upcoming.second).seconds.coerceAtLeast(1)
                        progressFraction = (Duration.between(previous, now).seconds.coerceIn(0, interval).toFloat() / interval).coerceIn(0f, 1f)
                    }
                }
            }
            delay(1000)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.fillMaxWidth().height(365.dp)) {
            Box(Modifier.fillMaxWidth().height(225.dp).clip(RoundedCornerShape(30.dp)).background(
                Brush.verticalGradient(listOf(Color(0xFF32136F), Color(0xFF7042B3), Color(0xFFAD83D4)))
            )) {
                Box(Modifier.align(Alignment.TopStart).padding(start = 45.dp, top = 42.dp).size(34.dp).background(Color(0xFFEDE3FA), CircleShape))
                Box(Modifier.align(Alignment.TopStart).padding(start = 56.dp, top = 34.dp).size(34.dp).background(Color(0xFF4B267F), CircleShape))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 0.dp).width(92.dp).height(88.dp).background(Color(0xFF281052), RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp)))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 105.dp).width(32.dp).height(165.dp).background(Color(0xFF281052), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 94.dp, bottom = 108.dp).width(54.dp).height(8.dp).background(Color(0xFF281052), RoundedCornerShape(8.dp)))
                Column(Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 22.dp), horizontalAlignment = Alignment.End) {
                    Text("مواقيت الصلاة", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(selectedCity, color = Color.White, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = .18f)).padding(horizontal = 16.dp, vertical = 7.dp))
                }
                Text("إيمان · سكينةٌ في كل وقت", color = Color.White.copy(alpha = .8f), fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomStart).padding(18.dp))
            }
            Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp), shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الوقت المتبقي على صلاة $nextPrayerName", color = muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(7.dp))
                    Text(remainingTime, color = Color(0xFF7546B8), fontSize = 42.sp, fontWeight = FontWeight.Bold)
                    Text(if (prayerLoading) "جارٍ تحديث المواقيت" else "الأذان الساعة $nextPrayerClock", color = muted, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color(0xFFEDE5F5))) {
                        Box(Modifier.fillMaxWidth(progressFraction).height(7.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF9A68D2), Color(0xFF6032A5)))))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(if (prayerError) "نعرض آخر مواقيت محفوظة" else "تابع وقت الصلاة القادمة", color = muted, fontSize = 11.sp)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مواقيت اليوم", color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 5.dp) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 7.dp)) {
                    listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { index, name ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, color = ink, fontSize = 14.sp)
                            Text(prayerTimes[name] ?: if (prayerLoading) "..." else "--:--", color = Color(0xFF7546B8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (index != 5) androidx.compose.material3.HorizontalDivider(color = Color(0xFFEDE7F3))
                    }
                }
            }
            Text("المواقيت محسوبة لمدينة $selectedCity وفق طريقة الحساب المصرية", color = muted, fontSize = 11.sp)
        }
        HijriDateCard(ink = ink, muted = muted)
        DailyHadithContent()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("وردك اليوم", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾", color = ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Text("سورة الرعد · الآية ٢٨", color = muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun HijriDateCard(ink: Color, muted: Color) {
    var hijriDate by remember { mutableStateOf<String?>(null) }
    var dateLoading by remember { mutableStateOf(true) }
    val today = LocalDate.now()
    val gregorian = remember(today) {
        today.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("ar", "EG")))
    }
    LaunchedEffect(today) {
        dateLoading = true
        hijriDate = withContext(Dispatchers.Default) {
            runCatching {
                java.time.chrono.HijrahDate.from(today)
                    .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar", "EG"))) + " هـ"
            }.getOrNull()
        }
        dateLoading = false
    }
    GlassSurface(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("التاريخ الهجري", color = muted, fontSize = 11.sp)
                Text(
                    when {
                        dateLoading -> "جاري تحميل التاريخ…"
                        hijriDate != null -> hijriDate!!
                        else -> "تعذر تحميل التاريخ الهجري"
                    },
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("التاريخ الميلادي", color = muted, fontSize = 11.sp)
                Text(gregorian, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SettingsContent(darkMode: Boolean, onThemeChange: (Boolean) -> Unit, selectedCity: String, onCityChange: (String) -> Unit, prayerTimes: Map<String, String>, onNavigate: (String) -> Unit) {
    var showCityDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var alertsEnabled by remember { mutableStateOf(context.getSharedPreferences("iman_settings", android.content.Context.MODE_PRIVATE).getBoolean("prayer_alerts", false)) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("الإعدادات", color = MaterialTheme.colorScheme.onBackground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        GlassSurface(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clickable { onThemeChange(!darkMode) }.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("المظهر", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (darkMode) "الوضع الداكن مفعّل" else "الوضع الفاتح مفعّل", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 12.sp)
                }
                Text(if (darkMode) "داكن ●" else "فاتح ○", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        GlassSurface(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("تنبيهات الصلاة", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("تنبيه يومي عند دخول وقت كل صلاة", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 12.sp)
                }
                Switch(checked = alertsEnabled, onCheckedChange = { enabled ->
                    alertsEnabled = enabled
                    context.getSharedPreferences("iman_settings", android.content.Context.MODE_PRIVATE).edit().putBoolean("prayer_alerts", enabled).apply()
                    if (enabled && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        (context as? Activity)?.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
                    }
                    schedulePrayerAlerts(context, prayerTimes, enabled)
                })
            }
        }
        AdhanAudioSettings()
        GlassSurface(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clickable { showCityDialog = true }.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("مدينة المواقيت", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("المواقيت الحالية: $selectedCity", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 12.sp)
                }
                Text("تغيير", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("أدوات إسلامية", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("اتجاه القبلة", color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().clickable { onNavigate("القبلة") }.padding(vertical = 10.dp))
                Text("التقويم", color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().clickable { onNavigate("التقويم") }.padding(vertical = 10.dp))
                Text("الأحاديث المحفوظة", color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().clickable { onNavigate("الأحاديث المحفوظة") }.padding(vertical = 10.dp))
            }
        }
        Text("تقدر تغيّر المظهر والمدينة في أي وقت.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = .65f), fontSize = 13.sp)
        DailyHadithContent()
    }
    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("اختار المدينة") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    egyptianCities.keys.forEach { city ->
                        TextButton(onClick = { onCityChange(city); showCityDialog = false }) {
                            Text(if (city == selectedCity) "✓  $city" else city, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityDialog = false }) { Text("إغلاق") } }
        )
    }
}



private data class DailyHadith(val text: String, val source: String)

private val verifiedHadiths = listOf(
    DailyHadith("إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى.", "صحيح البخاري · كتاب بدء الوحي · حديث ١"),
    DailyHadith("من كان يؤمن بالله واليوم الآخر فليقل خيرًا أو ليصمت.", "صحيح البخاري · كتاب الأدب · حديث ٦٠١٨"),
    DailyHadith("يسّروا ولا تعسّروا، وبشّروا ولا تنفّروا.", "صحيح البخاري · كتاب العلم · حديث ٦٩"),
    DailyHadith("لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه.", "صحيح البخاري · كتاب الإيمان · حديث ١٣"),
    DailyHadith("المسلم من سلم المسلمون من لسانه ويده.", "صحيح البخاري · كتاب الإيمان · حديث ١٠")
)

@Composable
private fun DailyHadithContent() {
    val context = LocalContext.current
    val dayIndex = remember { (LocalDate.now().toEpochDay() % verifiedHadiths.size).toInt() }
    val hadith = verifiedHadiths[dayIndex]
    val prefs = remember { context.getSharedPreferences("iman_hadith", android.content.Context.MODE_PRIVATE) }
    var saved by remember { mutableStateOf(prefs.getBoolean("saved_$dayIndex", false)) }
    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("حديث اليوم", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(hadith.text, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, lineHeight = 31.sp)
            Text(hadith.source, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نسخ", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("حديث اليوم", "${hadith.text}\n${hadith.source}"))
                    Toast.makeText(context, "تم نسخ الحديث", Toast.LENGTH_SHORT).show()
                }.padding(8.dp))
                Text("مشاركة", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${hadith.text}\n${hadith.source}")
                    }
                    context.startActivity(Intent.createChooser(intent, "مشاركة حديث اليوم"))
                }.padding(8.dp))
                Text(if (saved) "محفوظ ✓" else "حفظ", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                    saved = !saved
                    prefs.edit().putBoolean("saved_$dayIndex", saved).apply()
                }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun SavedHadithContent() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("iman_hadith", android.content.Context.MODE_PRIVATE) }
    var refresh by remember { mutableStateOf(0) }
    val savedItems = remember(refresh) { verifiedHadiths.mapIndexedNotNull { index, hadith -> if (prefs.getBoolean("saved_$index", false)) index to hadith else null } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الأحاديث المحفوظة", color = MaterialTheme.colorScheme.onBackground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        if (savedItems.isEmpty()) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Text("لم تحفظ أحاديث بعد. اضغط «حفظ» في بطاقة حديث اليوم لإضافته هنا.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f), modifier = Modifier.padding(18.dp))
            }
        } else savedItems.forEach { (index, hadith) ->
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(hadith.text, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, lineHeight = 29.sp)
                    Text(hadith.source, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f), fontSize = 11.sp)
                    Text("إزالة من المحفوظات", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                        prefs.edit().remove("saved_$index").apply()
                        refresh++
                    }.padding(vertical = 6.dp))
                }
            }
        }
    }
}

private data class Dhikr(val title: String, val text: String, val target: Int)

private val dailyAdhkar = listOf(
    Dhikr("أذكار الصباح والمساء", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100),
    Dhikr("أذكار الصباح والمساء", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", 100),
    Dhikr("أذكار الصباح والمساء", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", 100),
    Dhikr("بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ", 3),
    Dhikr("بعد الصلاة", "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", 1),
    Dhikr("التسبيح", "سُبْحَانَ اللَّهِ", 33),
    Dhikr("التسبيح", "الْحَمْدُ لِلَّهِ", 33),
    Dhikr("التسبيح", "اللَّهُ أَكْبَرُ", 34),
    Dhikr("أذكار الصباح والمساء", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", 3),
    Dhikr("أذكار الصباح والمساء", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", 3),
    Dhikr("أذكار الصباح والمساء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ", 1),
    Dhikr("أذكار النوم", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", 1),
    Dhikr("أذكار النوم", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ", 3),
    Dhikr("أذكار الاستيقاظ", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَمَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ", 1),
    Dhikr("أذكار بعد الصلاة", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", 1)
)

@Composable
private fun AdhkarContent(ink: Color, muted: Color) {
    val context = LocalContext.current
    val counterPrefs = remember { context.getSharedPreferences("iman_adhkar", android.content.Context.MODE_PRIVATE) }
    var category by remember { mutableStateOf("الكل") }
    var counts by remember { mutableStateOf(List(dailyAdhkar.size) { counterPrefs.getInt("count_$it", 0).coerceIn(0, dailyAdhkar[it].target) }) }
    val categories = listOf("الكل", "أذكار الصباح والمساء", "بعد الصلاة", "أذكار بعد الصلاة", "التسبيح", "أذكار النوم", "أذكار الاستيقاظ")
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الأذكار والتسبيح", color = ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("اجعل لسانك رطبًا بذكر الله", color = muted, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { item ->
                Text(
                    item,
                    color = if (category == item) MaterialTheme.colorScheme.onPrimary else ink,
                    fontSize = 10.sp,
                    modifier = Modifier.clip(RoundedCornerShape(18.dp))
                        .background(if (category == item) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = .75f))
                        .clickable { category = item }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }
        dailyAdhkar.forEachIndexed { index, dhikr ->
            if (category == "الكل" || category == dhikr.title) {
                GlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(dhikr.title, color = muted, fontSize = 11.sp)
                        Text(dhikr.text, color = ink, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${counts[index]} / ${dhikr.target}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("إعادة", color = muted, fontSize = 12.sp, modifier = Modifier.clickable { counts = counts.toMutableList().also { it[index] = 0 }; counterPrefs.edit().putInt("count_$index", 0).apply() }.padding(8.dp))
                                Text(
                                    if (counts[index] >= dhikr.target) "اكتمل ✓" else "سبّح +",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .clickable {
                                            if (counts[index] < dhikr.target) {
                                                val updatedCount = counts[index] + 1
                                                counts = counts.toMutableList().also { it[index] = updatedCount }
                                                counterPrefs.edit().putInt("count_$index", updatedCount).apply()
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


private data class SurahInfo(val number: Int, val name: String, val ayahs: Int)
private data class ReciterInfo(val identifier: String, val name: String)

private suspend fun loadReciters(): List<ReciterInfo> = withContext(Dispatchers.IO) {
    val response = URL("https://api.alquran.cloud/v1/edition/format/audio?language=ar&type=versebyverse").openConnection().apply {
        connectTimeout = 12000
        readTimeout = 12000
    }.getInputStream().bufferedReader().use { it.readText() }
    val array = JSONObject(response).getJSONArray("data")
    List(array.length()) { index ->
        val item = array.getJSONObject(index)
        ReciterInfo(item.getString("identifier"), item.getString("name"))
    }
}

private suspend fun loadSurahAudio(number: Int, edition: String): List<String> = withContext(Dispatchers.IO) {
    val response = URL("https://api.alquran.cloud/v1/surah/$number/$edition").openConnection().apply {
        connectTimeout = 12000
        readTimeout = 12000
    }.getInputStream().bufferedReader().use { it.readText() }
    val array = JSONObject(response).getJSONObject("data").getJSONArray("ayahs")
    List(array.length()) { index -> array.getJSONObject(index).getString("audio") }
}

private fun readQuranSurahs(context: android.content.Context, assetName: String): org.json.JSONArray {
    val root = context.assets.open(assetName).bufferedReader().use { it.readText() }
    return JSONObject(root).getJSONObject("data").getJSONArray("surahs")
}

private suspend fun loadSurahList(context: android.content.Context): List<SurahInfo> = withContext(Dispatchers.IO) {
    val array = readQuranSurahs(context, "quran_uthmani.json")
    List(array.length()) { index ->
        val item = array.getJSONObject(index)
        SurahInfo(item.getInt("number"), item.getString("name"), item.getInt("numberOfAyahs"))
    }
}

private suspend fun loadTafsirVerses(context: android.content.Context, number: Int): List<String> = withContext(Dispatchers.IO) {
    val array = readQuranSurahs(context, "quran_muyassar.json")
    val surah = array.getJSONObject(number - 1).getJSONArray("ayahs")
    List(surah.length()) { index -> surah.getJSONObject(index).getString("text") }
}

private suspend fun loadSurahVerses(context: android.content.Context, number: Int): List<String> = withContext(Dispatchers.IO) {
    val array = readQuranSurahs(context, "quran_uthmani.json")
    val surah = array.getJSONObject(number - 1).getJSONArray("ayahs")
    List(surah.length()) { index -> surah.getJSONObject(index).getString("text") }
}

@Composable
private fun QuranContent(ink: Color, muted: Color) {
    val context = LocalContext.current
    val readingPrefs = remember { context.getSharedPreferences("iman_quran_reading", android.content.Context.MODE_PRIVATE) }
    var surahs by remember { mutableStateOf<List<SurahInfo>>(emptyList()) }
    var selectedSurah by remember { mutableStateOf(readingPrefs.getInt("last_surah", 1).coerceIn(1, 114)) }
    var verses by remember { mutableStateOf<List<String>>(emptyList()) }
    var tafsirVerses by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedAyah by remember { mutableStateOf<Int?>(readingPrefs.getInt("last_ayah", -1).takeIf { it >= 0 }) }
    var showTafsir by remember { mutableStateOf(false) }
    var tafsirLoading by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showReciterPicker by remember { mutableStateOf(false) }
    var reciters by remember { mutableStateOf(listOf(ReciterInfo("ar.alafasy", "مشاري العفاسي"))) }
    var selectedReciter by remember { mutableStateOf(readingPrefs.getString("last_reciter", "ar.alafasy") ?: "ar.alafasy") }
    var audioUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentAudioIndex by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var audioPosition by remember { mutableStateOf(0) }
    var audioDuration by remember { mutableStateOf(0) }
    val player = remember { MediaPlayer() }

    fun startAyahAudio(index: Int) {
        runCatching {
            currentAudioIndex = index
            player.reset()
            player.setOnPreparedListener { mediaPlayer ->
                mediaPlayer.start()
                audioDuration = mediaPlayer.duration.coerceAtLeast(0)
                audioPosition = 0
                preparing = false
                playing = true
            }
            player.setOnCompletionListener {
                if (index + 1 < audioUrls.size) startAyahAudio(index + 1)
                else { playing = false; paused = false; preparing = false; audioPosition = audioDuration }
            }
            player.setOnErrorListener { _, _, _ ->
                playing = false
                paused = false
                preparing = false
                error = true
                true
            }
            player.setDataSource(audioUrls[index])
            player.prepareAsync()
        }.onFailure {
            playing = false
            paused = false
            preparing = false
            error = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            if (runCatching { player.isPlaying }.getOrDefault(false)) {
                audioPosition = runCatching { player.currentPosition }.getOrDefault(audioPosition)
                audioDuration = runCatching { player.duration }.getOrDefault(audioDuration).coerceAtLeast(0)
            }
            delay(500)
        }
    }

    LaunchedEffect(selectedSurah, selectedAyah, selectedReciter) {
        readingPrefs.edit().putInt("last_surah", selectedSurah).putInt("last_ayah", selectedAyah ?: -1).putString("last_reciter", selectedReciter).apply()
    }

    LaunchedEffect(Unit) {
        try { surahs = loadSurahList(context) } catch (_: Exception) { error = true }
        try {
            val available = loadReciters()
            if (available.isNotEmpty()) {
                reciters = available
                if (available.none { it.identifier == selectedReciter }) selectedReciter = available.first().identifier
            }
        } catch (_: Exception) { }
    }

    LaunchedEffect(selectedSurah, selectedReciter) {
        loading = true
        error = false
        showTafsir = false
        try { verses = loadSurahVerses(context, selectedSurah) }
        catch (_: Exception) { error = true; verses = emptyList() }
        finally { loading = false }
        tafsirLoading = true
        try { tafsirVerses = loadTafsirVerses(context, selectedSurah) }
        catch (_: Exception) { tafsirVerses = emptyList() }
        finally { tafsirLoading = false }
        try { audioUrls = loadSurahAudio(selectedSurah, selectedReciter) }
        catch (_: Exception) { audioUrls = emptyList() }
        if (player.isPlaying || preparing || paused) {
            runCatching { player.stop() }
            preparing = false
            playing = false
            paused = false
            audioPosition = 0
            audioDuration = 0
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("المصحف الشريف", color = ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("تلاوة واستماع للقرآن الكريم", color = muted, fontSize = 13.sp)
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("السورة الحالية", color = muted, fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(surahs.firstOrNull { it.number == selectedSurah }?.name ?: "سورة الفاتحة", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(surahs.firstOrNull { it.number == selectedSurah }?.let { "${it.ayahs} آية" } ?: "جاري تحميل الفهرس", color = muted, fontSize = 12.sp)
                    }
                    Text("اختيار السورة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { showSurahPicker = true }.padding(10.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        when { preparing -> "جاري تجهيز التلاوة…"; playing -> "إيقاف مؤقت"; paused -> "متابعة التلاوة"; else -> "استمع إلى السورة" },
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                when {
                                    preparing -> {
                                        runCatching { player.reset() }
                                        preparing = false
                                        playing = false
                                        paused = false
                                    }
                                    playing -> {
                                        runCatching { player.pause() }
                                        playing = false
                                        paused = true
                                    }
                                    paused -> {
                                        runCatching { player.start() }
                                        playing = true
                                        paused = false
                                    }
                                    audioUrls.isEmpty() -> error = true
                                    else -> {
                                        preparing = true
                                        startAyahAudio((selectedAyah ?: 0).coerceIn(0, (audioUrls.size - 1).coerceAtLeast(0)))
                                    }
                                }
                            }.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                    Text(
                        reciters.firstOrNull { it.identifier == selectedReciter }?.name ?: "اختيار القارئ",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterVertically).clickable { showReciterPicker = true }
                    )
                }
                if (audioDuration > 0) {
                    Slider(
                        value = audioPosition.coerceIn(0, audioDuration).toFloat(),
                        onValueChange = { value ->
                            audioPosition = value.toInt()
                            if (!preparing && (playing || paused)) runCatching { player.seekTo(audioPosition) }
                        },
                        valueRange = 0f..audioDuration.toFloat(),
                        enabled = !preparing && (playing || paused)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatAudioTime(audioPosition), color = muted, fontSize = 11.sp)
                        Text(formatAudioTime(audioDuration), color = muted, fontSize = 11.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        "إيقاف التلاوة",
                        color = if (playing || paused || preparing) MaterialTheme.colorScheme.error else muted.copy(alpha = .45f),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable(enabled = playing || paused || preparing) {
                            runCatching { if (player.isPlaying) player.stop() else player.reset() }
                            playing = false
                            paused = false
                            preparing = false
                            audioPosition = 0
                            audioDuration = 0
                        }.padding(6.dp)
                    )
                }
                Text(
                    if (selectedAyah == null) "تفسير السورة كاملة" else "تفسير الآية رقم ${selectedAyah!! + 1}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        .clickable { showTafsir = !showTafsir }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
        }
        when {
            loading -> Text("جاري تحميل آيات السورة…", color = muted)
            error && verses.isEmpty() -> Text("تعذر تحميل المحتوى. تحقق من الاتصال وحاول مرة أخرى.", color = muted)
            else -> GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (selectedSurah != 1 && selectedSurah != 9) {
                        Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp, modifier = Modifier.fillMaxWidth())
                    }
                    verses.forEachIndexed { index, verse ->
                        Text(
                            "$verse  ﴿${index + 1}﴾",
                            color = if (selectedAyah == index) MaterialTheme.colorScheme.primary else ink,
                            fontSize = 21.sp,
                            lineHeight = 40.sp,
                            modifier = Modifier.fillMaxWidth().clickable { selectedAyah = index; showTafsir = true }
                        )
                    }
                }
            }
        }
        if (showTafsir) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (selectedAyah == null) "التفسير الميسر · السورة كاملة" else "التفسير الميسر · الآية ${selectedAyah!! + 1}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    when {
                        tafsirLoading -> Text("جاري تحميل التفسير…", color = muted)
                        tafsirVerses.isEmpty() -> Text("التفسير غير متاح حاليًا. حاول مرة أخرى لاحقًا.", color = muted)
                        selectedAyah != null && selectedAyah!! < tafsirVerses.size -> Text(tafsirVerses[selectedAyah!!], color = ink, fontSize = 16.sp, lineHeight = 28.sp)
                        else -> tafsirVerses.forEachIndexed { index, explanation ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("الآية ${index + 1}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(explanation, color = ink, fontSize = 15.sp, lineHeight = 26.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReciterPicker) {
        AlertDialog(
            onDismissRequest = { showReciterPicker = false },
            title = { Text("اختيار القارئ") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    reciters.forEach { reciter ->
                        TextButton(onClick = {
                            selectedReciter = reciter.identifier
                            showReciterPicker = false
                        }) {
                            Text(reciter.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReciterPicker = false }) { Text("إغلاق") } }
        )
    }

    if (showSurahPicker) {
        AlertDialog(
            onDismissRequest = { showSurahPicker = false },
            title = { Text("فهرس سور القرآن") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    if (surahs.isEmpty()) Text("جاري تحميل الفهرس…")
                    else surahs.forEach { surah ->
                        TextButton(onClick = { selectedSurah = surah.number; showSurahPicker = false }) {
                            Text("${surah.number}. ${surah.name}  ·  ${surah.ayahs} آية", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSurahPicker = false }) { Text("إغلاق") } }
        )
    }
}



@Composable
private fun CalendarContent() {
    val today = LocalDate.now()
    var displayedMonth by remember { mutableStateOf(today.withDayOfMonth(1)) }
    var selectedDate by remember { mutableStateOf(today) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ar", "EG")) }
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", Locale("ar", "EG")) }
    val firstDay = displayedMonth.withDayOfMonth(1)
    val offset = firstDay.dayOfWeek.value % 7
    val count = displayedMonth.lengthOfMonth()
    val cells = (0 until offset).map { 0 } + (1..count).toList()
    val hijriDate = remember(selectedDate) {
        runCatching {
            java.time.chrono.HijrahDate.from(selectedDate)
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar", "EG"))) + " هـ"
        }.getOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("التقويم", color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اليوم المحدد", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(selectedDate.format(dayFormatter), color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(hijriDate ?: "تعذر تحويل التاريخ الهجري على هذا الجهاز", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .68f), fontSize = 13.sp)
                if (selectedDate == today) Text("هذا هو تاريخ اليوم", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
            }
        }
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("السابق", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        displayedMonth = displayedMonth.minusMonths(1)
                    }.padding(8.dp))
                    Text(displayedMonth.format(monthFormatter), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("التالي", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        displayedMonth = displayedMonth.plusMonths(1)
                    }.padding(8.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("ح", "ن", "ث", "ر", "خ", "ج", "س").forEach {
                        Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        week.forEach { day ->
                            if (day == 0) {
                                Spacer(Modifier.size(36.dp))
                            } else {
                                val date = displayedMonth.withDayOfMonth(day)
                                val active = date == selectedDate
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { selectedDate = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        day.toString(),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.size(36.dp)) }
                    }
                }
                Text("اضغط على أي يوم لعرض تاريخه الهجري والميلادي.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 11.sp)
                Text("قد يختلف التاريخ الهجري يومًا حسب الرؤية الشرعية.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 11.sp)
            }
        }
    }
}

private fun qiblaBearing(latitude: Double, longitude: Double): Float {
    val kaabaLat = Math.toRadians(21.4225)
    val kaabaLon = Math.toRadians(39.8262)
    val lat = Math.toRadians(latitude)
    val deltaLon = kaabaLon - Math.toRadians(longitude)
    val y = kotlin.math.sin(deltaLon)
    val x = kotlin.math.cos(lat) * kotlin.math.tan(kaabaLat) - kotlin.math.sin(lat) * kotlin.math.cos(deltaLon)
    return ((Math.toDegrees(kotlin.math.atan2(y, x)) + 360.0) % 360.0).toFloat()
}

@Composable
private fun QiblaContent(city: String) {
    val context = LocalContext.current
    val coords = egyptianCities[city] ?: egyptianCities.getValue("القاهرة")
    val bearing = remember(city) { qiblaBearing(coords.first, coords.second) }
    var azimuth by remember { mutableStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val manager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        sensorAvailable = sensor != null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val matrix = FloatArray(9)
                val orientation = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                SensorManager.getOrientation(matrix, orientation)
                azimuth = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
    val relative = (bearing - azimuth + 360f) % 360f
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        Text("اتجاه القبلة", color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("الكعبة المشرفة", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.size(210.dp).border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = .25f), CircleShape), contentAlignment = Alignment.Center) {
                    Text("N", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f), modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
                    Text("➤", color = MaterialTheme.colorScheme.primary, fontSize = 66.sp, modifier = Modifier.rotate(relative))
                }
                Text("اتجاه القبلة من " + city + ": " + bearing.toInt() + "° من الشمال", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(if (sensorAvailable) "حرّك الهاتف ببطء حتى يشير السهم إلى اتجاه القبلة." else "مستشعر البوصلة غير متوفر؛ الاتجاه محسوب من موقع المدينة.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f), fontSize = 12.sp)
                Text("تأكد من معايرة بوصلة الهاتف وابتعد عن المعادن والمغناطيس.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun RadioContent(ink: Color, muted: Color) {
    val context = LocalContext.current
    var pageLoaded by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    val radioWebView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    pageLoaded = false
                    loadFailed = false
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    pageLoaded = true
                    loadFailed = false
                }
                @Suppress("DEPRECATION")
                override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                    loadFailed = true
                    pageLoaded = false
                }
            }
            webChromeClient = WebChromeClient()
            loadUrl("https://misrquran.gov.eg/")
        }
    }
    DisposableEffect(radioWebView) {
        onDispose {
            radioWebView.stopLoading()
            radioWebView.destroy()
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("إذاعة القرآن الكريم", color = ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("البث الرسمي من القاهرة", color = muted, fontSize = 13.sp)
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("استمع إلى إذاعة القرآن الكريم من مصدرها الرسمي", color = ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    when {
                        loadFailed -> "تعذر تحميل الموقع. تأكد من الاتصال ثم أعد المحاولة."
                        !pageLoaded -> "جاري تحميل صفحة الإذاعة..."
                        else -> "اضغط تشغيل داخل المشغل لبدء البث. لن يبدأ الصوت تلقائيًا."
                    },
                    color = muted,
                    fontSize = 12.sp
                )
                if (loadFailed) {
                    Text("إعادة المحاولة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            loadFailed = false
                            pageLoaded = false
                            radioWebView.reload()
                        }.padding(vertical = 6.dp))
                }
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(620.dp).clip(RoundedCornerShape(22.dp)),
            factory = { radioWebView }
        )
        Text("المصدر: الموقع الرسمي لإذاعة القرآن الكريم من القاهرة.", color = muted, fontSize = 11.sp)
    }
}

@Composable
private fun SectionPlaceholder(title: String, ink: Color, muted: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        GlassSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("القسم قيد التجهيز", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("هنضيف محتوى القسم وخصائصه بالتدريج ضمن تطوير تطبيق إيمان.", color = muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun GlassSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .12f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = .76f),
        shadowElevation = 8.dp
    ) { content() }
}


internal val egyptianCities = linkedMapOf(
    "القاهرة" to (30.0444 to 31.2357),
    "الجيزة" to (30.0131 to 31.2089),
    "الإسكندرية" to (31.2001 to 29.9187),
    "طنطا" to (30.7865 to 31.0004),
    "المنصورة" to (31.0409 to 31.3785),
    "الزقازيق" to (30.5877 to 31.5020),
    "الإسماعيلية" to (30.5965 to 32.2715),
    "بورسعيد" to (31.2653 to 32.3019),
    "السويس" to (29.9668 to 32.5498),
    "بني سويف" to (29.0661 to 31.0994),
    "المنيا" to (28.1099 to 30.7503),
    "أسيوط" to (27.1783 to 31.1859),
    "سوهاج" to (26.5591 to 31.6957),
    "قنا" to (26.1551 to 32.7160),
    "الأقصر" to (25.6872 to 32.6396),
    "أسوان" to (24.0889 to 32.8998),
    "شرم الشيخ" to (27.9158 to 34.3299),
    "الغردقة" to (27.2579 to 33.8116),
    "دمياط" to (31.4175 to 31.8144),
    "العريش" to (31.1321 to 33.8033)
)

internal fun calculatePrayerTimesLocal(city: String, date: LocalDate = LocalDate.now()): Map<String, String> {
    val coordinates = egyptianCities[city] ?: egyptianCities.getValue("القاهرة")
    val calculationParameters = CalculationMethod.EGYPTIAN.parameters
    calculationParameters.madhab = Madhab.SHAFI
    val prayerTimes = PrayerTimes(
        Coordinates(coordinates.first, coordinates.second),
        DateComponents(date.year, date.monthValue, date.dayOfMonth),
        calculationParameters
    )
    val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Cairo")
    }
    return mapOf(
        "الفجر" to formatter.format(prayerTimes.fajr),
        "الشروق" to formatter.format(prayerTimes.sunrise),
        "الظهر" to formatter.format(prayerTimes.dhuhr),
        "العصر" to formatter.format(prayerTimes.asr),
        "المغرب" to formatter.format(prayerTimes.maghrib),
        "العشاء" to formatter.format(prayerTimes.isha)
    )
}

internal suspend fun loadPrayerTimes(city: String): Map<String, String> =
    withContext(Dispatchers.Default) { calculatePrayerTimesLocal(city) }

private fun formatAudioTime(milliseconds: Int): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0) / 1000)
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}



@Composable
private fun AdhanAudioSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("iman_settings", android.content.Context.MODE_PRIVATE) }
    val prayerTargets = listOf("الافتراضي", "الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    var selectedPrayer by remember { mutableStateOf("الافتراضي") }
    var showPrayerPicker by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("adhan_audio_enabled", false)) }
    var selectedTrack by remember { mutableStateOf(prefs.getString("adhan_track_default", "adhan_makkah_mala") ?: "adhan_makkah_mala") }
    var previewId by remember { mutableStateOf<String?>(null) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    fun preferenceKey(prayer: String): String =
        if (prayer == "الافتراضي") "adhan_track_default" else "adhan_track_" + prayer
    DisposableEffect(Unit) {
        onDispose {
            previewPlayer?.let { player ->
                runCatching { if (player.isPlaying) player.stop() }
                runCatching { player.release() }
            }
        }
    }
    if (showPrayerPicker) {
        AlertDialog(
            onDismissRequest = { showPrayerPicker = false },
            title = { Text("اختار الصلاة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    prayerTargets.forEach { prayer ->
                        TextButton(onClick = {
                            selectedPrayer = prayer
                            selectedTrack = prefs.getString(preferenceKey(prayer), prefs.getString("adhan_track_default", "adhan_makkah_mala")) ?: "adhan_makkah_mala"
                            showPrayerPicker = false
                        }) { Text(prayer) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPrayerPicker = false }) { Text("إغلاق") } }
        )
    }
    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الأذان الصوتي", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("ملفات محفوظة داخل التطبيق وتعمل بدون إنترنت", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .62f), fontSize = 11.sp)
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    prefs.edit().putBoolean("adhan_audio_enabled", it).apply()
                })
            }
            Text("مكتبة الأذان · " + AdhanAudioCatalog.tracks.size + " تسجيلًا", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تخصيص صوت الأذان", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("اختار صلاة لتحديد تسجيل مختلف لها", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f), fontSize = 11.sp)
                }
                TextButton(onClick = { showPrayerPicker = true }) {
                    Text(selectedPrayer + "  ▾", color = MaterialTheme.colorScheme.primary)
                }
            }
            Text("الصوت المحدد: " + (AdhanAudioCatalog.tracks.firstOrNull { it.id == selectedTrack }?.title ?: "أذان مكة"), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
            AdhanAudioCatalog.tracks.forEach { track ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(track.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(track.region, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .55f), fontSize = 10.sp)
                    }
                    TextButton(onClick = {
                        if (previewId == track.id) {
                            previewPlayer?.let { player ->
                                runCatching { if (player.isPlaying) player.stop() }
                                runCatching { player.release() }
                            }
                            previewPlayer = null
                            previewId = null
                        } else {
                            previewPlayer?.let { player ->
                                runCatching { if (player.isPlaying) player.stop() }
                                runCatching { player.release() }
                            }
                            previewPlayer = null
                            val resourceId = track.resourceId(context)
                            if (resourceId == 0) Toast.makeText(context, "ملف الصوت غير موجود في نسخة البناء", Toast.LENGTH_SHORT).show()
                            else {
                                val player = MediaPlayer.create(context, resourceId)
                                if (player == null) Toast.makeText(context, "تعذر فتح ملف الصوت", Toast.LENGTH_SHORT).show()
                                else {
                                    previewPlayer = player
                                    previewId = track.id
                                    player.setOnCompletionListener {
                                        it.release()
                                        if (previewPlayer === it) previewPlayer = null
                                        previewId = null
                                    }
                                    player.start()
                                }
                            }
                        }
                    }) { Text(if (previewId == track.id) "إيقاف" else "استماع", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = {
                        selectedTrack = track.id
                        prefs.edit().putString(preferenceKey(selectedPrayer), track.id).apply()
                        Toast.makeText(context, "تم حفظ الصوت لـ " + selectedPrayer, Toast.LENGTH_SHORT).show()
                    }) { Text(if (selectedTrack == track.id) "مختار ✓" else "اختيار", color = MaterialTheme.colorScheme.primary) }
                }
            }
            Text("مصدر الملفات: Kiwifu/adhan-mp3 على GitHub. تُضمّن الملفات في APK أثناء البناء لتعمل أوفلاين. راجع المصدر والترخيص قبل النشر.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .55f), fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}


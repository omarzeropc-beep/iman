package com.omarhussein.iman

import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Duration
import java.time.format.DateTimeFormatter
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omarhussein.iman.ui.theme.ImanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var darkMode by remember { mutableStateOf(getSharedPreferences("iman_settings", MODE_PRIVATE).getBoolean("dark_mode", false)) }
            var prayerTimes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
            var prayerLoading by remember { mutableStateOf(true) }
            var prayerError by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                prayerLoading = true
                prayerError = false
                try { prayerTimes = loadCairoPrayerTimes() }
                catch (_: Exception) { prayerError = true }
                finally { prayerLoading = false }
            }
            ImanTheme(darkTheme = darkMode) {
                ImanHome(darkMode, { value -> darkMode = value; getSharedPreferences("iman_settings", MODE_PRIVATE).edit().putBoolean("dark_mode", value).apply() }, prayerTimes, prayerLoading, prayerError)
            }
        }
    }
}

private val Royal = Color(0xFF403052)
private val Champagne = Color(0xFFD6BD91)

@Composable
private fun ImanHome(darkMode: Boolean, onThemeChange: (Boolean) -> Unit, prayerTimes: Map<String, String>, prayerLoading: Boolean, prayerError: Boolean) {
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
                .padding(WindowInsets.statusBars.asPaddingValues())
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

            when (selected) {
                "الرئيسية" -> HomeContent(ink = ink, muted = muted, prayerTimes = prayerTimes, prayerLoading = prayerLoading, prayerError = prayerError)
                "المزيد" -> SettingsContent(darkMode = darkMode, onThemeChange = onThemeChange)
                else -> SectionPlaceholder(title = selected, ink = ink, muted = muted)
            }

            Spacer(Modifier.weight(1f))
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
private fun HomeContent(ink: Color, muted: Color, prayerTimes: Map<String, String>, prayerLoading: Boolean, prayerError: Boolean) {
    var nextPrayerName by remember { mutableStateOf("جاري التحديد") }
    var remainingTime by remember { mutableStateOf("--:--:--") }
    LaunchedEffect(prayerTimes) {
        while (true) {
            if (prayerTimes.isNotEmpty()) {
                val now = LocalDateTime.now()
                val ordered = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
                val upcoming = ordered.mapNotNull { name ->
                    prayerTimes[name]?.take(5)?.let { raw ->
                        runCatching {
                            val time = LocalTime.parse(raw, DateTimeFormatter.ofPattern("HH:mm"))
                            var dateTime = LocalDateTime.of(LocalDate.now(), time)
                            if (!dateTime.isAfter(now)) dateTime = dateTime.plusDays(1)
                            name to dateTime
                        }.getOrNull()
                    }
                }.minByOrNull { it.second }
                if (upcoming != null) {
                    nextPrayerName = upcoming.first
                    val seconds = Duration.between(now, upcoming.second).seconds.coerceAtLeast(0)
                    remainingTime = "%02d:%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60, seconds % 60)
                }
            }
            delay(1000)
        }
    }
    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("الصلاة القادمة", color = muted, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(if (prayerLoading) "جاري تحميل المواقيت" else nextPrayerName, color = ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("متبقي على الأذان", color = muted, fontSize = 13.sp)
                }
                Text(remainingTime, color = MaterialTheme.colorScheme.primary, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ink.copy(alpha = .10f))) {
                Box(Modifier.fillMaxWidth(.42f).height(5.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, Champagne))))
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مواقيت الصلاة", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        GlassSurface(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEach { name ->
                    val time = prayerTimes[name] ?: if (prayerLoading) "..." else "--:--"
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(name, color = muted, fontSize = 11.sp)
                        Text(time, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text(
            when {
                prayerLoading -> "جاري تحميل مواقيت الصلاة للقاهرة..."
                prayerError -> "تعذر الاتصال بخدمة المواقيت. تحقق من الإنترنت."
                else -> "المواقيت محسوبة للقاهرة وفق الهيئة المصرية العامة للمساحة"
            },
            color = muted,
            fontSize = 11.sp
        )
    }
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
    Text("صدقة جارية لأبي وأمي وزوجتي وأهلي", color = muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun SettingsContent(darkMode: Boolean, onThemeChange: (Boolean) -> Unit) {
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
        Text("تقدر تغيّر المظهر في أي وقت بالضغط على هذا الخيار.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = .65f), fontSize = 13.sp)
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


private suspend fun loadCairoPrayerTimes(): Map<String, String> = withContext(Dispatchers.IO) {
    val endpoint = URL("https://api.aladhan.com/v1/timings?latitude=30.0444&longitude=31.2357&method=5")
    val connection = endpoint.openConnection()
    connection.connectTimeout = 12000
    connection.readTimeout = 12000
    val response = connection.getInputStream().bufferedReader().use { it.readText() }
    val timings = JSONObject(response).getJSONObject("data").getJSONObject("timings")
    mapOf(
        "الفجر" to timings.getString("Fajr"),
        "الظهر" to timings.getString("Dhuhr"),
        "العصر" to timings.getString("Asr"),
        "المغرب" to timings.getString("Maghrib"),
        "العشاء" to timings.getString("Isha")
    )
}

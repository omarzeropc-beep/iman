package com.omarhussein.iman

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omarhussein.iman.ui.theme.ImanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ImanTheme { ImanHome() } }
    }
}

private val Royal = Color(0xFF403052)
private val Champagne = Color(0xFFD6BD91)

@Composable
private fun ImanHome() {
    var selected by remember { mutableStateOf("الرئيسية") }
    val tabs = listOf(
        Triple("الرئيسية", Icons.Rounded.Home, "Home"),
        Triple("القرآن", Icons.Rounded.AutoStories, "Quran"),
        Triple("الأذكار", Icons.Rounded.Mosque, "Dhikr"),
        Triple("الإذاعة", Icons.Rounded.Headphones, "Radio"),
        Triple("المزيد", Icons.Rounded.Settings, "More")
    )

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFF8F5FA), Color(0xFFECE5F1)))
        )
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 70.dp, end = 10.dp)
                .size(190.dp).blur(65.dp).background(Champagne.copy(alpha = .28f), CircleShape)
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("السلام عليكم", color = Royal.copy(alpha = .65f), fontSize = 14.sp)
                    Text("إيمان", color = Royal, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("سكينةٌ في كل وقت", color = Royal.copy(alpha = .62f), fontSize = 13.sp)
                }
                GlassSurface {
                    Text("هـ", color = Royal, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                }
            }

            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("الصلاة القادمة", color = Royal.copy(alpha = .72f), fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column {
                            Text("صلاة الظهر", color = Royal, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            Text("متبقي على الأذان", color = Royal.copy(alpha = .58f), fontSize = 13.sp)
                        }
                        Text("--:--", color = Royal, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Royal.copy(alpha = .10f))) {
                        Box(Modifier.fillMaxWidth(.42f).height(5.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Royal, Champagne))))
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("مواقيت الصلاة", color = Royal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("عرض الكل", color = Royal.copy(alpha = .65f), fontSize = 13.sp)
            }
            GlassSurface(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("الفجر" to "04:45", "الظهر" to "12:00", "العصر" to "03:15", "المغرب" to "05:40", "العشاء" to "07:00").forEach { (name, time) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(name, color = Royal.copy(alpha = .65f), fontSize = 11.sp)
                            Text(time, color = Royal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text("وردك اليوم", color = Royal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾", color = Royal, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Text("سورة الرعد · الآية ٢٨", color = Royal.copy(alpha = .58f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            GlassSurface(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { (label, icon, _) ->
                        val active = selected == label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (active) Royal.copy(alpha = .10f) else Color.Transparent)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(icon, contentDescription = label, tint = if (active) Royal else Royal.copy(alpha = .48f), modifier = Modifier.size(21.dp))
                            Text(label, color = if (active) Royal else Royal.copy(alpha = .55f), fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.border(1.dp, Color.White.copy(alpha = .82f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = .58f),
        shadowElevation = 8.dp
    ) { content() }
}

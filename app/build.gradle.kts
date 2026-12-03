import java.net.URLEncoder
import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val adhanFiles = listOf(
    "adhan_makkah_mala" to "Ali_Ibn_Ahmad_Mala_1_-_Al_Haram_Al_Maki_(علي_بن_أحمد_ملا_-_الحرم_المكي).mp3",
    "adhan_makkah_ramadan" to "Muhammad_Ramadan_Saad_-_Al_Haram_Al_Maki_(محمد_رمضان_سعد_-_الحرم_المكي).mp3",
    "adhan_makkah_fajr" to "Adhan_Fajr_Al_Haram_Al_Maki_(أذان_الفجر_الحرم_المكي).mp3",
    "adhan_madinah_1" to "Adhan_Al_Haram_Al_Madani_-_Al_Madinah_1_(أذان_الحرم_المدني_-_المدينة_المنورة).mp3",
    "adhan_madinah_2" to "Adhan_Al_Haram_Al_Madani_-_Al_Madinah_2_(أذان_الحرم_المدني_-_المدينة_المنورة).mp3",
    "adhan_madinah_fajr" to "Adhan_Fajr_Al_Haram_Al_Madani_(أذان_الفجر_الحرم_المدني).mp3",
    "adhan_egypt_fajr" to "Adhan_Fajr_Cairo_Egypt_(أذان_الفجر_القاهرة_مصر).mp3",
    "adhan_abdulbasit_1" to "Abdulbasit_Abdusamad_1_-_Egypt_(عبد_الباسط_عبد_الصمد_-_مصر).mp3",
    "adhan_abdulbasit_2" to "Abdulbasit_Abdusamad_2_-_Egypt_(عبد_الباسط_عبد_الصمد_-_مصر).mp3",
    "adhan_abdulbasit_fajr" to "Abdulbasit_Abdusamad_6_-_Fajr_Egypt_(عبد_الباسط_عبد_الصمد_-_فجر_مصر).mp3",
    "adhan_shuaisha" to "Abul_Ainain_Shuaisha_-_Cairo_(أبو_العينين_شعيشع_-_القاهرة).mp3",
    "adhan_minshawi" to "Mohamed_Siddiq_El-Minshawi_-_Egypt_1_(محمد_صديق_المنشاوي_-_مصر).mp3",
    "adhan_mustafa_ismail" to "Mustafa_Ismail_-_Egypt_(مصطفى_إسماعيل_-_مصر).mp3",
    "adhan_mah_banna" to "Mahmoud_Ali_Al_Banna_-_Cairo_(محمود_علي_البنا_-_القاهرة).mp3",
    "adhan_refaat" to "Muhammad_Refaat_-_Cairo_(محمد_رفعت_-_القاهرة).mp3",
    "adhan_nuinaa" to "Ahmed_Nuinaa_1_-_Egypt_(أحمد_نعينع_-_مصر).mp3",
    "adhan_nakshbandi" to "Sheikh_Al_Naqshbandi_(الشيخ_النقشبندى).mp3",
    "adhan_alafasy" to "Mishary_Rashid_Alafasy_1_-_Kuwait_(مشاري_راشد_العفاسي_-_الكويت).mp3",
    "adhan_alafasy_fajr" to "Mishary_Rashid_Alafasy_3_-_Fajr_Kuwait_(مشاري_راشد_العفاسي_-_فجر_الكويت).mp3",
    "adhan_aqsa" to "Adhan_Al_Aqsa_-_Jerusalem_(أذان_المسجد_الأقصى_-_القدس).mp3",
    "adhan_dubai" to "Adhan_Dubai_UAE_(أذان_دبي_الإمارات).mp3",
    "adhan_turkey" to "Adhan_Turkey_1_(أذان_تركيا).mp3",
    "adhan_indonesia" to "Adhan_Indonesia_(أذان_إندونيسيا).mp3",
    "adhan_morocco" to "Kamal_Muhammad_Al_Marush_2_-_Morocco_(كمال_محمد_المرعوش_-_المغرب).mp3",
    "adhan_pakistan" to "Adhan_Pakistan_(أذان_باكستان).mp3",
    "adhan_syria" to "Adhan_Syria_(أذان_سوريا).mp3",
    "adhan_tunisia" to "Adhan_Tunisia_(أذان_تونس).mp3",
    "adhan_algeria_fajr" to "Adhan_Fajr_Algeria_(أذان_الفجر_الجزائر).mp3",
    "adhan_kuwait" to "Adhan_Kuwait_(أذان_الكويت).mp3",
    "adhan_qatar" to "Ahmad_Al_Amade_1_-_Qatar_(أحمد_العمادي_-_قطر).mp3"
)
val downloadAdhanAssets by tasks.registering {
    val rawDir = layout.projectDirectory.dir("src/main/res/raw")
    outputs.dir(rawDir)
    val assetsDir = layout.projectDirectory.dir("src/main/assets")
    outputs.dir(assetsDir)
    doLast {
        val dir = rawDir.asFile
        dir.mkdirs()
        adhanFiles.forEach { (resourceName, sourceName) ->
            val target = dir.resolve("$resourceName.mp3")
            if (!target.exists() || target.length() == 0L) {
                val encoded = URLEncoder.encode(sourceName, "UTF-8").replace("+", "%20")
                val source = URL("https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/$encoded")
                source.openStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                check(target.length() > 1024L) { "Invalid adhan audio: $resourceName" }
                println("Downloaded offline adhan: $resourceName (${target.length()} bytes)")
            }
        }
        val assets = layout.projectDirectory.dir("src/main/assets").asFile
        assets.mkdirs()
        listOf(
            "quran_uthmani.json" to "https://api.alquran.cloud/v1/quran/quran-uthmani",
            "quran_muyassar.json" to "https://api.alquran.cloud/v1/quran/ar.muyassar"
        ).forEach { (fileName, address) ->
            val target = assets.resolve(fileName)
            if (!target.exists() || target.length() < 100_000L) {
                URL(address).openStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                check(target.length() > 100_000L) { "Invalid Quran data asset: $fileName" }
                println("Downloaded offline Quran data: $fileName (${target.length()} bytes)")
            }
        }
    }
}
tasks.named("preBuild").configure { dependsOn(downloadAdhanAssets) }
android {
    namespace = "com.omarhussein.iman"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.omarhussein.iman"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.batoulapps.adhan:adhan:1.2.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

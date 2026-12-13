package com.armdrive.ai

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import android.util.Size as AndroidSize
import android.view.ViewGroup
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.FullScreenContentCallback
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Publisher App Open Ad unit configured for ARM DRIVE AI.
        MobileAds.initialize(this) {
            val prefs = getSharedPreferences("arm_drive_ads_v1", MODE_PRIVATE)
            val isFirstLaunch = !prefs.getBoolean("has_opened_before", false)
            prefs.edit().putBoolean("has_opened_before", true).apply()

            if (isFirstLaunch) {
                setContent { ArmDriveQuiz() }
                return@initialize
            }

            var continued = false
            val handler = Handler(Looper.getMainLooper())
            val continueToApp = {
                if (!continued && !isFinishing) {
                    continued = true
                    handler.removeCallbacksAndMessages(null)
                    setContent { ArmDriveQuiz() }
                }
            }
            // Never block the user if an ad is unavailable or slow.
            handler.postDelayed({ continueToApp() }, 3500L)

            AppOpenAd.load(
                this,
                "ca-app-pub-9160338173466213/7985950466",
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        if (continued || isFinishing) return
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                continueToApp()
                            }

                            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                                continueToApp()
                            }
                        }
                        handler.removeCallbacksAndMessages(null)
                        ad.show(this@MainActivity)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        continueToApp()
                    }
                }
            )
        }
    }
}

@Composable
private fun ArmDriveQuiz() {
    var authenticated by remember { mutableStateOf(false) }
    if (!authenticated) { LoginScreen(onAuthenticated = { authenticated = true }); return }
    var showAssistant by remember { mutableStateOf(false) }
    var showResources by remember { mutableStateOf(false) }
    var showQuestionBank by remember { mutableStateOf(false) }

    BackHandler(enabled = showAssistant || showResources || showQuestionBank) {
        when { showAssistant -> showAssistant = false; showResources -> showResources = false; showQuestionBank -> showQuestionBank = false }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    if (showAssistant) { DriverAssistantScreen(onBack = { showAssistant = false }); return }
    if (showResources) { DriverResourcesScreen(onBack = { showResources = false }); return }
    if (showQuestionBank) { QuestionBankScreen(onBack = { showQuestionBank = false }); return }

    val variant = BuildConfig.FLAVOR
    MaterialTheme(colorScheme = darkColorScheme(
        primary = if (variant == "racing") Color(0xFF00D7FF) else Color(0xFF28A8FF),
        secondary = Color(0xFF18D6A0),
        background = Color(0xFF071321),
        surface = Color(0xFF102238)
    )) {
        SportHomeScreen(
            racing = variant == "racing",
            onTests = { showQuestionBank = true },
            onResources = { showResources = true },
            onAssistant = { showAssistant = true },
            onLogout = {
                authenticated = false
                context.getSharedPreferences("arm_drive_auth_v1", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("loggedOut", true).apply()
            }
        )
    }
}

@Composable
private fun SportHomeScreen(
    racing: Boolean,
    onTests: () -> Unit,
    onResources: () -> Unit,
    onAssistant: () -> Unit,
    onLogout: () -> Unit
) {
    val bg = Color(0xFF071321)
    val panel = if (racing) Color(0xFF102238) else Color(0xFF142A40)
    val accent = if (racing) Color(0xFF00D7FF) else Color(0xFF32A9FF)
    val heroPhoto = if (racing)
        "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?w=1400&q=85"
    else
        "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=1400&q=85"

    Scaffold(
        containerColor = bg,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(bg).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("ARM DRIVE AI", color = accent, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text(if (racing) "PERFORMANCE DRIVER ACADEMY" else "SMART DRIVER ACADEMY", color = Color(0xFF9EB5C9), fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                TextButton(onClick = onLogout) { Text("ԵԼՔ", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF0D1D2E)).padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⌂", color = accent, fontSize = 22.sp)
                    Text("Գլխավոր", color = accent, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onTests)) {
                    Text("▤", color = Color.LightGray, fontSize = 22.sp)
                    Text("Թեստեր", color = Color.LightGray, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onAssistant)) {
                    Text("✦", color = Color.LightGray, fontSize = 22.sp)
                    Text("AI", color = Color.LightGray, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onResources)) {
                    Text("◈", color = Color.LightGray, fontSize = 22.sp)
                    Text("Ռեսուրսներ", color = Color.LightGray, fontSize = 10.sp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            item {
                Box(Modifier.fillMaxWidth().height(226.dp)) {
                    coil.compose.AsyncImage(
                        model = heroPhoto,
                        contentDescription = "Սպորտային մեքենա",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6071321))))
                    )
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(if (racing) "DRIVE BEYOND LIMITS" else "ՎՍՏԱՀ ՎԱՐՈՒՄԸ ՍԿՍՎՈՒՄ Է ԱՅՍՏԵՂ",
                            color = Color.White, fontSize = if (racing) 11.sp else 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(if (racing) "Քո ճանապարհը։ Քո կանոնները։" else "Դարձիր վստահ վարորդ",
                            color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                        Text("Սովորիր • Փորձարկիր • Վստահ վարիր", color = Color(0xFFD8E8F7), fontSize = 12.sp)
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(14.dp)
                            .background(accent.copy(alpha = 0.92f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("AI POWERED", color = bg, fontSize = 9.sp, fontWeight = FontWeight.Black) }
                }
            }
            item {
                Text(if (racing) "CHOOSE YOUR DRIVE" else "ՔՈ ՈՒՍՈՒՄՆԱԿԱՆ ԿԵՆՏՐՈՆԸ",
                    color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SportFeatureCard(
                        modifier = Modifier.weight(1f), title = "Քննության թեստեր",
                        subtitle = "A • B • C • D • T", symbol = "▤",
                        color = Color(0xFF1676D2), onClick = onTests
                    )
                    SportFeatureCard(
                        modifier = Modifier.weight(1f), title = "Ուսուցում",
                        subtitle = "Կանոններ և բացատրություններ", symbol = "◉",
                        color = Color(0xFF078D78), onClick = onTests
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SportFeatureCard(
                        modifier = Modifier.weight(1f), title = "AI օգնական",
                        subtitle = "Ձայն և Live տեսախցիկ", symbol = "✦",
                        color = Color(0xFF7550C8), onClick = onAssistant
                    )
                    SportFeatureCard(
                        modifier = Modifier.weight(1f), title = "Վարորդի ռեսուրսներ",
                        subtitle = "Խորհուրդներ • ՀՔԲ", symbol = "◆",
                        color = Color(0xFFD66B2D), onClick = onResources
                    )
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = panel),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (racing) "YOUR DRIVER PROFILE" else "ՔՈ ԱՌԱՋԸՆԹԱՑԸ",
                                color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Պատրաստվիր քննությանը ամեն օր", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Շարունակիր ուսուցումը և ստուգիր գիտելիքներդ։", color = Color(0xFFB5C6D6), fontSize = 11.sp)
                        }
                        Text("➜", color = accent, fontSize = 28.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SportFeatureCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    symbol: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(142.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(symbol, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, color = Color.White.copy(alpha = 0.86f), fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun DriverAssistantScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    var live by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Տեսախցիկը դեռ միացված չէ։") }
    var lastDetection by remember { mutableStateOf("Սպասում է ճանաչման…") }
    var voiceEnabled by remember { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsStatus by remember { mutableStateOf("Инициализация русского голоса…") }
    val labeler = remember { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }
    val tts = remember {
        TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            ttsStatus = if (ttsReady) "Настройка русского голоса…" else "Не удалось запустить голосовой движок Android."
        }
    }
    LaunchedEffect(ttsReady) {
        if (ttsReady) {
            val languageResult = tts.setLanguage(Locale("ru", "RU"))
            tts.setSpeechRate(0.95f)
            ttsReady = languageResult != TextToSpeech.LANG_MISSING_DATA &&
                languageResult != TextToSpeech.LANG_NOT_SUPPORTED
            ttsStatus = if (ttsReady) "Русский голос готов" else "Русский голос не установлен. Установите русский TTS в настройках Android."
        }
    }
    var lastSpoken by remember { mutableStateOf("") }
    var lastSpokenAt by remember { mutableLongStateOf(0L) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(1f) }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
            labeler.close()
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1557A0))) {
        Scaffold(topBar = {
            Column(Modifier.fillMaxWidth().background(Color(0xFF12365A)).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("‹", color = Color.White, fontSize = 30.sp, modifier = Modifier.clickable { onBack() }.padding(end = 14.dp))
                    Column {
                        Text("AI VOICE DRIVER", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Live Camera • ARM DRIVE AI", color = Color(0xFFD8E8F7), fontSize = 12.sp)
                    }
                }
            }
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6))) {
                        Text("ՓՈՐՁՆԱԿԱՆ ՌԵԺԻՄ․ սա դեռ վարորդական անվտանգության համակարգ չէ։ Փորձարկիր միայն կանգնած մեքենայում։ Մի վստահիր դրան երթևեկության որոշումներ կայացնելիս։", Modifier.padding(14.dp), color = Color(0xFF674600), fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.Black)) {
                        if (cameraGranted && live) {
                            LiveRoadCamera(
                                lifecycleOwner = lifecycleOwner,
                                labeler = labeler,
                                onStatus = { status = it },
                                onCameraControl = { control, maxZoom ->
                                    cameraControl = control
                                    maxZoomRatio = maxZoom.coerceAtLeast(1f)
                                    zoomRatio = zoomRatio.coerceIn(1f, maxZoomRatio)
                                },
                                onLabels = { labels ->
                                    if (labels.isNotEmpty()) {
                                        lastDetection = labels.joinToString(" • ")
                                        val now = System.currentTimeMillis()
                                        val candidate = labels.joinToString("|")
                                        // Speak a detected category only once per continuous camera session.
                                        // Generic image labels are not reliable enough for distance or signal-state warnings.
                                        if (voiceEnabled && ttsReady && candidate != lastSpoken) {
                                            val spoken = labels.mapNotNull { label ->
                                                when (label) {
                                                    "Մեքենայի հնարավոր պատկեր" -> "Внимание. Возможно, впереди автомобиль."
                                                    "Մարդու հնարավոր պատկեր" -> "Внимание. Возможно, впереди пешеход."
                                                    "Ավտոբուսի հնարավոր պատկեր" -> "Внимание. Возможно, впереди автобус."
                                                    else -> null
                                                }
                                            }.distinct().joinToString(" ")
                                            if (spoken.isNotBlank()) {
                                                tts.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "armdrive-road-warning")
                                                lastSpoken = candidate
                                                lastSpokenAt = now
                                            }
                                        }
                                    }
                                }
                            )
                        } else {
                            Box(Modifier.fillMaxWidth().height(230.dp), contentAlignment = Alignment.Center) {
                                Text(if (!cameraGranted) "Տեսախցիկի թույլտվություն է անհրաժեշտ" else "Սեղմիր «Սկսել Live դիտարկումը»", color = Color.White)
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = {
                            if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
                            else {
                                live = !live
                                status = if (!live) "Live դիտարկումը միացված է…" else "Դիտարկումը դադարեցված է։"
                            }
                        }, modifier = Modifier.weight(1f)) { Text(if (live) "Դադարեցնել" else "Սկսել Live դիտարկումը") }
                        OutlinedButton(onClick = { voiceEnabled = !voiceEnabled }, modifier = Modifier.weight(1f)) {
                            Text(if (voiceEnabled) "Голос: ВКЛ" else "Голос: ВЫКЛ")
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Увеличение камеры", fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = {
                                    zoomRatio = (zoomRatio - 0.5f).coerceAtLeast(1f)
                                    cameraControl?.setZoomRatio(zoomRatio)
                                }, enabled = live && zoomRatio > 1f) { Text("−") }
                                Text(String.format(Locale.US, "%.1fx", zoomRatio), fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = {
                                    zoomRatio = (zoomRatio + 0.5f).coerceAtMost(maxZoomRatio)
                                    cameraControl?.setZoomRatio(zoomRatio)
                                }, enabled = live && zoomRatio < maxZoomRatio) { Text("+") }
                            }
                            Slider(value = zoomRatio, onValueChange = {
                                zoomRatio = it
                                cameraControl?.setZoomRatio(it)
                            }, valueRange = 1f..maxZoomRatio, enabled = live && maxZoomRatio > 1f)
                            Text("Zoom-ը մեծացնում է պատկերը, բայց ինքնին չի բարձրացնում հեռավոր նշանների ճանաչման ճշգրտությունը։", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Голосовое оповещение", fontWeight = FontWeight.Bold)
                            Text(ttsStatus, color = if (ttsReady) Color(0xFF087F65) else Color(0xFFB3261E), fontSize = 13.sp)
                            OutlinedButton(
                                onClick = {
                                    if (ttsReady) tts.speak("Проверка голосового оповещения. Впереди автомобиль. Впереди автобус. Впереди светофор.", TextToSpeech.QUEUE_FLUSH, null, "armdrive-voice-test")
                                },
                                enabled = ttsReady,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Проверить русский голос") }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("AI-ի վիճակը", fontWeight = FontWeight.Bold, color = Color(0xFF12365A))
                            Text(status, color = Color.DarkGray)
                            Text("Վերջին ճանաչումը՝ $lastDetection", color = Color(0xFF1557A0))
                            Text("Язык голосовых предупреждений: русский.", fontSize = 12.sp, color = Color.Gray)
                            Text("Оценка дистанции 5–100 м и распознавание дорожных знаков ещё не подключены. Приложение не должно озвучивать выдуманные значения расстояния.", fontSize = 12.sp, color = Color(0xFFB3261E))
                        }
                    }
                }
                item {
                    Text("Այս առաջին MVP-ն օգտագործում է ընդհանուր պատկերների պիտակավորում։ Այն կարող է մոտավոր ճանաչել մեքենայի, մարդու, ավտոբուսի կամ լուսացույցի նման պատկերներ, բայց դեռ չի չափում հեռավորությունը, չի հաշվում մեքենաները և չի որոշում լուսացույցի կարմիր/կանաչ վիճակը։", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun LiveRoadCamera(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    labeler: ImageLabeler,
    onStatus: (String) -> Unit,
    onCameraControl: (CameraControl, Float) -> Unit,
    onLabels: (List<String>) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(260.dp),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                try {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(AndroidSize(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    var lastFrame = 0L
                    analysis.setAnalyzer(executor) { proxy ->
                        val now = System.currentTimeMillis()
                        if (now - lastFrame < 1200L) proxy.close()
                        else {
                            lastFrame = now
                            analyzeRoadFrame(proxy, labeler, onStatus, onLabels)
                        }
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                    val maxZoom = camera.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                    onCameraControl(camera.cameraControl, maxZoom)
                    onStatus("Live տեսախցիկը աշխատում է։")
                } catch (e: Exception) {
                    onStatus("Տեսախցիկի միացման սխալ․ ${e.localizedMessage ?: "անհայտ սխալ"}")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
    DisposableEffect(Unit) { onDispose { executor.shutdown() } }
}

private fun analyzeRoadFrame(proxy: ImageProxy, labeler: ImageLabeler, onStatus: (String) -> Unit, onLabels: (List<String>) -> Unit) {
    val mediaImage = proxy.image
    if (mediaImage == null) { proxy.close(); return }
    val input = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
    labeler.process(input)
        .addOnSuccessListener { labels ->
            val detected = labels.filter { it.confidence >= 0.72f }.mapNotNull { label ->
                when (label.text.lowercase(Locale.ROOT)) {
                    "car", "vehicle", "automobile", "sports car" -> "Մեքենայի հնարավոր պատկեր"
                    "bus", "minibus" -> "Ավտոբուսի հնարավոր պատկեր"
                    "person", "human", "pedestrian" -> "Մարդու հնարավոր պատկեր"
                    "traffic light" -> "Լուսացույցի հնարավոր պատկեր"
                    else -> null
                }
            }.distinct()
            onStatus(if (detected.isEmpty()) "Կադրի վերլուծությունը կատարված է․ վստահելի օբյեկտ չի ճանաչվել։" else "AI-ն ճանաչել է հնարավոր օբյեկտներ։")
            if (detected.isNotEmpty()) onLabels(detected)
        }
        .addOnFailureListener { e -> onStatus("AI վերլուծության սխալ․ ${e.localizedMessage ?: "անհայտ սխալ"}") }
        .addOnCompleteListener { proxy.close() }
}

private fun makeBusSprite(source: Bitmap): Bitmap {
    // Crop the yellow bus from the original official illustration and remove pale road pixels,
    // leaving the actual illustrated vehicle as a transparent sprite.
    val left = (source.width * 0.23f).toInt().coerceAtLeast(0)
    val top = (source.height * 0.48f).toInt().coerceAtLeast(0)
    val right = (source.width * 0.67f).toInt().coerceAtMost(source.width)
    val bottom = source.height
    val sprite = Bitmap.createBitmap(source, left, top, right - left, bottom - top).copy(Bitmap.Config.ARGB_8888, true)
    for (y in 0 until sprite.height) {
        for (x in 0 until sprite.width) {
            val c = sprite.getPixel(x, y)
            val r = android.graphics.Color.red(c)
            val g = android.graphics.Color.green(c)
            val b = android.graphics.Color.blue(c)
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            // The road/background is pale and nearly neutral; preserve saturated yellow paint,
            // dark windows, tyres and outlines from the original bus.
            if (min > 165 && max - min < 42) sprite.setPixel(x, y, android.graphics.Color.TRANSPARENT)
        }
    }
    return sprite
}

@Composable
private fun OfficialDiagramAnimation(questionNumber: Int, correct: Boolean, sourceBitmap: Bitmap, runId: Int) {
    // Explicit replay: animation starts only after the learner presses the button.
    if (questionNumber != 2 && questionNumber != 7) return
    val progress = remember(questionNumber, correct, runId) { Animatable(0f) }
    var showingCorrection by remember(questionNumber, correct, runId) { mutableStateOf(false) }
    val busSprite = remember(sourceBitmap, questionNumber) {
        if (questionNumber == 7) makeBusSprite(sourceBitmap) else null
    }

    LaunchedEffect(questionNumber, correct, runId) {
        progress.snapTo(0f)
        showingCorrection = false
        if (!correct) {
            progress.animateTo(1f, animationSpec = tween(durationMillis = 2200))
            kotlinx.coroutines.delay(900)
            progress.snapTo(0f)
            showingCorrection = true
            progress.animateTo(1f, animationSpec = tween(durationMillis = 2200))
        } else {
            showingCorrection = true
            progress.animateTo(1f, animationSpec = tween(durationMillis = 2200))
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val p = progress.value
        val w = size.width
        val h = size.height
        fun xy(x: Float, y: Float) = Offset(w * x, h * y)
        val eased = p * p * (3f - 2f * p)
        val safeRun = correct || showingCorrection

        if (questionNumber == 7) {
            drawRect(Color(0xFFF1F1F1), topLeft = xy(0.235f, 0.49f), size = Size(w * 0.44f, h * 0.51f))
            val distance = if (safeRun) 0.045f else 0.315f
            val x = w * (0.235f + (if (safeRun) 0.0f else 0.015f * eased))
            val y = h * (0.49f - distance * eased)
            busSprite?.let {
                drawImage(it.asImageBitmap(), dstOffset = IntOffset(x.toInt(), y.toInt()), dstSize = IntSize((w * 0.43f).toInt(), (h * 0.49f).toInt()))
            }
            if (!safeRun && p > 0.78f) {
                val c = xy(0.61f, 0.25f)
                val r = 12f + 30f * ((p - 0.78f) / 0.22f).coerceIn(0f, 1f)
                drawCircle(Color(0xFFFFB300).copy(alpha = 0.8f), r, c)
                drawCircle(Color(0xFFE53935), r * 0.5f, c)
            }
        } else if (questionNumber == 2) {
            // Q2: animate a clearly visible bus overlay. Wrong answer: enter the junction
            // dangerously, pause, then replay the safe stop-before-junction maneuver.
            val stopPoint = xy(0.53f, 0.27f)
            val travel = if (safeRun) 0f else 0.48f * eased
            val busCenter = Offset(stopPoint.x, stopPoint.y + h * travel)
            val busW = w * 0.22f
            val busH = h * 0.42f
            val left = busCenter.x - busW / 2f
            val top = busCenter.y - busH / 2f
            // Direction-of-travel guide, visible behind the animated bus.
            drawLine(
                if (safeRun) Color(0xFF18A875) else Color(0xFFE53935),
                xy(0.53f, 0.08f), xy(0.53f, 0.88f),
                strokeWidth = 5f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
            // Yellow bus body, windshield, passenger windows and wheels.
            drawRoundRect(Color(0xFFFFC928), Offset(left, top), Size(busW, busH), androidx.compose.ui.geometry.CornerRadius(14f))
            drawRoundRect(Color(0xFF244B68), Offset(left + busW * 0.13f, top + busH * 0.10f), Size(busW * 0.74f, busH * 0.25f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawRoundRect(Color(0xFF244B68), Offset(left + busW * 0.13f, top + busH * 0.43f), Size(busW * 0.74f, busH * 0.25f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawRoundRect(Color(0xFF172B42), Offset(left - busW * 0.06f, top + busH * 0.16f), Size(busW * 0.10f, busH * 0.18f), androidx.compose.ui.geometry.CornerRadius(4f))
            drawRoundRect(Color(0xFF172B42), Offset(left + busW * 0.96f, top + busH * 0.16f), Size(busW * 0.10f, busH * 0.18f), androidx.compose.ui.geometry.CornerRadius(4f))
            if (safeRun) {
                drawLine(Color(0xFF18A875), xy(0.39f, 0.50f), xy(0.67f, 0.50f), strokeWidth = 9f)
                drawCircle(Color(0xFF18A875).copy(alpha = 0.22f + 0.25f * kotlin.math.sin(p * Math.PI).toFloat()), busW * 0.82f, stopPoint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8f))
            } else if (p > 0.72f) {
                val danger = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
                drawCircle(Color(0xFFE53935).copy(alpha = 0.70f), busW * (0.55f + 0.30f * danger), busCenter)
                drawLine(Color.Red, xy(0.40f, 0.62f), xy(0.66f, 0.84f), strokeWidth = 10f)
                drawLine(Color.Red, xy(0.66f, 0.62f), xy(0.40f, 0.84f), strokeWidth = 10f)
            }
        }
    }
}

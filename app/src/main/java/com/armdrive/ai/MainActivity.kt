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

private data class ExamQuestion(
    val number: Int,
    val text: String,
    val options: List<String>,
    val correct: Int,
    val page: Int = 0,
    val crop: Int = 0
)

private val questions = listOf(
    ExamQuestion(1, "Նշաններից ո՞րն է կոչվում «Արգելքի շրջանցումը ձախից»։", listOf("1", "2", "3", "4", "5"), 2, 0, 1),
    ExamQuestion(2, "Թույլատրվու՞մ է արդյոք ավտոբուսի վարորդին մուտք գործել խաչմերուկ տվյալ իրադրությունում։", listOf("Թույլատրվում է", "Արգելվում է", "Թույլատրվում է, եթե ավտոբուսը երթեւեկում է սահմանված երթուղով"), 1, 0, 2),
    ExamQuestion(3, "Նշված դեպքում ո՞ր գոտուց պետք է կատարվի աջ շրջադարձը։", listOf("Միայն երկրորդ գոտուց", "Միայն «A» գծանշումով նշված աջ եզրային գոտուց"), 1, 1, 3),
    ExamQuestion(4, "Խաչմերուկում կազմակերպված է շրջանաձեւ երթեւեկություն։ Երթեւեկելի մասը, որով մոտենում եք խաչմերուկին, ունի երթեւեկության երկու գոտի։ Խաչմերուկ մուտք գործելիս՝ շրջադարձ կատարելու համար ո՞ր գոտին եք պարտավոր զբաղեցնել։", listOf("Աջ գոտին", "Ձախ գոտին", "Կա՛մ աջ, կա՛մ ձախ գոտին"), 2),
    ExamQuestion(5, "Երկկողմ երթեւեկությամբ գծանշված ճանապարհներին, երեք գոտու առկայության դեպքում (բացառությամբ երթեւեկության դարձափոխային կարգավորմամբ ճանապարհների), որոնցից միջինն օգտագործվում է երկու ուղղություններով երթեւեկության համար, ձախ եզրային գոտի մուտք գործելը", listOf("Թույլատրվում է։", "Արգելվում է։", "Թույլատրվում է՝ միայն վազանցի, շրջանցման, ձախ շրջադարձի կամ հետադարձի համար։"), 1),
    ExamQuestion(6, "Հետադարձն արգելվում է", listOf("Հետիոտնային անցումների վրա։", "Թունելներում։", "Կամուրջների, ուղեկամուրջների, էստակադների վրա եւ դրանց տակ։", "Երկաթուղային գծանցներում։", "Թվարկած բոլոր դեպքերում։"), 4),
    ExamQuestion(7, "Թույլատրվու՞մ է դեղին ավտոբուսի վարորդին մուտք գործել խաչմերուկ։", listOf("Թույլատրվում է", "Արգելվում է", "Թույլատրվում է, եթե ավտոբուսը երթեւեկում է սահմանված երթուղով"), 1, 2, 4),
    ExamQuestion(8, "Հետադարձն արգելվում է, եթե ճանապարհի թեկուզ եւ մեկ ուղղությամբ տեսանելիությունը պակաս է", listOf("100 մ-ից։", "150 մ-ից։", "300 մ-ից։"), 0),
    ExamQuestion(9, "Դուք երթեւեկում եք երեք գոտի ունեցող երկկողմ երթեւեկությամբ ճանապարհով։ Ո՞ր դեպքում է թույլատրվում մուտք գործել միջին գոտի։", listOf("Միայն վազանցի դեպքում", "Միայն շրջանցման դեպքում", "Միայն ձախ շրջադարձի կամ հետադարձի դեպքում", "Թվարկած բոլոր դեպքերում"), 3),
    ExamQuestion(10, "Ճանապարհային նշանների, գծանշման եւ բաժանարար գոտու բացակայության դեպքում վարորդները երկկողմ երթեւեկությամբ ճանապարհների երթեւեկելի մասում գտնվող ճանապարհային կառույցների տարրերը պետք է շրջանցեն", listOf("Աջ կողմից։", "Ձախ կողմից։"), 0)
)

@Composable
private fun ArmDriveQuiz() {
    var authenticated by remember { mutableStateOf(false) }
    if (!authenticated) { LoginScreen(onAuthenticated = { authenticated = true }); return }
    var index by remember { mutableIntStateOf(0) }
    var answer by remember { mutableIntStateOf(-1) }
    var animationRun by remember { mutableIntStateOf(0) }
    var rightCount by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(0) }
    var showResult by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var showResources by remember { mutableStateOf(false) }
    var showQuestionBank by remember { mutableStateOf(false) }
    var pageImages by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }
    var imageStatus by remember { mutableStateOf("Բեռնում ենք պաշտոնական նկարները…") }

    BackHandler(enabled = showAssistant || showResources || showQuestionBank) {
        when { showAssistant -> showAssistant = false; showResources -> showResources = false; showQuestionBank -> showQuestionBank = false }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(context) {
        thread {
            try {
                val file = File(context.filesDir, "official-dt-group1.pdf")
                if (!file.exists() || file.length() < 100_000L) {
                    val connection = (URL("https://roadpolice.am/exam/dt/hy/1.pdf?v=1793943118").openConnection() as HttpURLConnection)
                    connection.connectTimeout = 20000
                    connection.readTimeout = 30000
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 ARM-DRIVE-AI")
                    connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                    connection.disconnect()
                }
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                val output = mutableMapOf<Int, Bitmap>()
                val crops = mapOf(
                    1 to Triple(0, intArrayOf(300, 295, 715, 570), 0),
                    2 to Triple(0, intArrayOf(215, 830, 805, 1140), 0),
                    3 to Triple(1, intArrayOf(215, 110, 805, 415), 0),
                    7 to Triple(2, intArrayOf(300, 110, 705, 415), 0)
                )
                for ((q, spec) in crops) {
                    val page = renderer.openPage(spec.first)
                    val full = Bitmap.createBitmap(1024, 1448, Bitmap.Config.ARGB_8888)
                    page.render(full, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val r = spec.second
                    output[q] = Bitmap.createBitmap(full, r[0], r[1], r[2]-r[0], r[3]-r[1])
                    page.close()
                    full.recycle()
                }
                renderer.close()
                fd.close()
                (context as? ComponentActivity)?.runOnUiThread {
                    pageImages = output
                    imageStatus = "Պաշտոնական PDF-ի նկարները բեռնված են"
                }
            } catch (e: Exception) {
                (context as? ComponentActivity)?.runOnUiThread {
                    imageStatus = "Նկարները չբեռնվեցին․ ստուգիր ինտերնետ կապը։"
                }
            }
        }
    }

    if (showAssistant) {
        DriverAssistantScreen(onBack = { showAssistant = false })
        return
    }
    if (showResources) {
        DriverResourcesScreen(onBack = { showResources = false })
        return
    }
    if (showQuestionBank) {
        QuestionBankScreen(onBack = { showQuestionBank = false })
        return
    }

    val q = questions[index]
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1557A0), secondary = Color(0xFF087F65))) {
        Scaffold(containerColor = Color(0xFFF3F6FA), topBar = {
            Column(Modifier.fillMaxWidth().background(Color(0xFF102A43)).padding(horizontal = 22.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ARM DRIVE AI", color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Վարորդի ուսուցման հարթակ", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Սովորիր • Փորձարկիր • Վստահ վարիր", color = Color(0xFFD7E8F5), fontSize = 13.sp)
            }
        }) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth().clickable { showQuestionBank = true }, colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(3.dp)) {
                        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) { Text("ԳԼԽԱՎՈՐ ԲԱԺԻՆ", color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Հարցաշարեր և քննություն", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold); Text("Ուսուցում ըստ խմբերի • 20 հարցանոց քննություն", color = Color(0xFFD7E8F5), fontSize = 12.sp) }; Text("›", color = Color.White, fontSize = 32.sp) }
                    }
                }
                item {
                    TextButton(onClick = { authenticated = false; context.getSharedPreferences("arm_drive_auth_v1", android.content.Context.MODE_PRIVATE).edit().putBoolean("loggedOut", true).apply() }, modifier = Modifier.fillMaxWidth()) { Text("ԵԼՔ") }
                }
                item {
                    Card(Modifier.fillMaxWidth().clickable { showResources = true }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(2.dp)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Text("🚘", fontSize = 24.sp); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("Վարորդի ռեսուրսներ", fontWeight = FontWeight.Bold, color = Color(0xFF18364D)); Text("Խորհուրդներ • ՀՔԲ • Նկարներ", fontSize = 12.sp, color = Color.Gray) }; Text("›", fontSize = 26.sp, color = Color(0xFF47718D)) } }
                }
                item {
                    Card(Modifier.fillMaxWidth().clickable { showAssistant = true }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(2.dp)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Text("🎙", fontSize = 24.sp); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("AI ձայնային օգնական", fontWeight = FontWeight.Bold, color = Color(0xFF18364D)); Text("Live տեսախցիկ • Փորձնական ռեժիմ", fontSize = 12.sp, color = Color.Gray) }; Text("›", fontSize = 26.sp, color = Color(0xFF47718D)) } }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Հարց ${index + 1} / 10", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Ճիշտ՝ $rightCount", color = Color(0xFF087F65), fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = { (index + 1) / 10f }, Modifier.fillMaxWidth())
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(q.text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color(0xFF172B42))
                            pageImages[q.number]?.let { bitmap ->
                                Box(Modifier.fillMaxWidth().heightIn(max = 230.dp)) {
                                    Image(bitmap.asImageBitmap(), contentDescription = "Պաշտոնական հարցի բնօրինակ նկար", modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp))
                                    if (answer != -1 && animationRun > 0) {
                                        OfficialDiagramAnimation(questionNumber = q.number, correct = answer == q.correct, sourceBitmap = bitmap, runId = animationRun)
                                    }
                                }
                            } ?: if (q.crop != 0) {
                                Text(imageStatus, color = Color.Gray, fontSize = 12.sp)
                            } else Unit
                            q.options.forEachIndexed { optionIndex, option ->
                                val isCorrect = optionIndex == q.correct
                                val bg = when {
                                    answer == -1 -> Color(0xFFF0F4F8)
                                    isCorrect -> Color(0xFFDDF4E9)
                                    answer == optionIndex -> Color(0xFFFFE4E4)
                                    else -> Color(0xFFF0F4F8)
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = answer == -1) {
                                        answer = optionIndex
                                        answered++
                                        if (isCorrect) rightCount++
                                    },
                                    colors = CardDefaults.cardColors(containerColor = bg),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${optionIndex + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                                        Text(option, modifier = Modifier.weight(1f))
                                        if (answer != -1 && isCorrect) Text("✓", color = Color(0xFF087F65), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        if (answer == optionIndex && !isCorrect) Text("✕", color = Color.Red, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                if (answer != -1) {
                    item {
                        val correct = answer == q.correct
                        Card(colors = CardDefaults.cardColors(containerColor = if (correct) Color(0xFFE4F5EC) else Color(0xFFFFEAEA))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (correct) "ՃԻՇՏ ՊԱՏԱՍԽԱՆ" else "ՍԽԱԼ ՊԱՏԱՍԽԱՆ", color = if (correct) Color(0xFF087F65) else Color(0xFFB3261E), fontWeight = FontWeight.ExtraBold)
                                Text(when {
                                    correct -> "Ապրե՛ս։ Ճիշտ տարբերակն ընտրեցիր։"
                                    q.number == 2 || q.number == 7 -> "Սխալ տարբերակ։ Սեղմիր «Դիտել անիմացիան»՝ վտանգավոր ընթացքն ու ճիշտ լուծումը տեսնելու համար։"
                                    else -> "Սխալ տարբերակ։ Այս հարցի անիմացիան դեռ պատրաստ չէ։"
                                })
                                Text("Պաշտոնական ճիշտ պատասխան՝ ${q.correct + 1}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (q.number == 2 || q.number == 7) {
                        item {
                            Button(onClick = { animationRun++ }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087F65))) {
                                Text("Դիտել անիմացիան ↻")
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                if (index == questions.lastIndex) showResult = true
                                else { index++; answer = -1; animationRun = 0 }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (index == questions.lastIndex) "Ավարտել թեստը" else "Հաջորդ հարցը") }
                    }
                }
                if (showResult) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF12365A))) {
                            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                                Text("Թեստն ավարտված է", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("Արդյունք՝ $rightCount / 10", color = Color.White, fontSize = 19.sp)
                                Button(onClick = { index = 0; answer = -1; rightCount = 0; answered = 0; showResult = false }) { Text("Կրկնել թեստը") }
                            }
                        }
                    }
                }
                item { Text("Աղբյուր՝ ՀՀ ՆԳՆ պաշտոնական D/T հարցաշար, Խումբ 1։", color = Color.Gray, fontSize = 11.sp) }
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

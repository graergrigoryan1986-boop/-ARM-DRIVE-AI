package com.armdrive.ai

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.unit.sp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArmDriveQuiz() }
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
    var index by remember { mutableIntStateOf(0) }
    var answer by remember { mutableIntStateOf(-1) }
    var rightCount by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(0) }
    var showResult by remember { mutableStateOf(false) }
    var pageImages by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }
    var imageStatus by remember { mutableStateOf("Բեռնում ենք պաշտոնական նկարները…") }

    LaunchedEffect(Unit) {
        thread {
            try {
                val file = File(androidx.compose.ui.platform.LocalContext.current.filesDir, "official-dt-group1.pdf")
            } catch (_: Exception) { }
        }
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

    val q = questions[index]
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1557A0), secondary = Color(0xFF087F65))) {
        Scaffold(containerColor = Color(0xFFF2F5F9), topBar = {
            Column(Modifier.fillMaxWidth().background(Color(0xFF12365A)).padding(16.dp)) {
                Text("ARM DRIVE AI", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Պաշտոնական թեստ • Խումբ 1 • D/T", color = Color(0xFFD8E8F7), fontSize = 13.sp)
            }
        }) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                                Image(bitmap.asImageBitmap(), contentDescription = "Պաշտոնական հարցի նկար", modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp))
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
                                RoadAnimation(correct = correct)
                                Text(if (correct) "Ապրե՛ս։ Ճիշտ տարբերակն ընտրեցիր։" else "Սխալ տարբերակ։ Դիտիր վտանգավոր ընթացքը և ճիշտ լուծումը։")
                                Text("Պաշտոնական ճիշտ պատասխան՝ ${q.correct + 1}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                if (index == questions.lastIndex) showResult = true
                                else { index++; answer = -1 }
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
private fun RoadAnimation(correct: Boolean) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(correct) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(if (correct) 1500 else 900))
        if (!correct) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(1500))
        }
    }
    Canvas(Modifier.fillMaxWidth().height(118.dp).background(Color(0xFFEAF0F4), RoundedCornerShape(10.dp))) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF707A83), topLeft = Offset(0f, h * .36f), size = Size(w, h * .30f))
        for (i in 1..7) {
            val x = w * i / 8f
            drawLine(Color.White, Offset(x, h * .49f), Offset(x + 18f, h * .49f), 4f)
        }
        val p = progress.value
        val y1 = h * .25f + (h * .28f * p)
        val y2 = h * .75f - (h * .28f * p)
        val firstColor = if (!correct && p < .65f) Color(0xFFE53935) else Color(0xFF16865D)
        drawRoundRect(firstColor, Offset(w * (.12f + .50f*p), y1), Size(40f, 22f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f))
        drawRoundRect(Color(0xFF1769AA), Offset(w * (.78f - .48f*p), y2), Size(40f, 22f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f))
        if (!correct && p < .65f) {
            drawLine(Color.Red, Offset(w*.47f,h*.34f), Offset(w*.55f,h*.66f), 7f)
            drawLine(Color.Red, Offset(w*.55f,h*.34f), Offset(w*.47f,h*.66f), 7f)
        } else {
            drawCircle(Color(0xFF18A66A), radius = 12f, center = Offset(w*.91f,h*.18f))
        }
    }
}

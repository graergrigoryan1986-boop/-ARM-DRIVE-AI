package com.armdrive.ai

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.random.Random

private data class BankQuestion(
    val id: String, val group: Int, val number: Int, val text: String,
    val options: List<String>, val correct: Int, val page: Int, val medical: Boolean
)
 
private val groupInfo = mapOf(
    1 to ("Մանևրներ և երթևեկության ընդհանուր կանոններ" to "Շրջադարձ, հետադարձ, վերադասավորում, երթևեկության գոտիներ և ճանապարհը զիջելու իրավիճակներ։"),
    2 to ("ՀՀ օրենք և վարորդական իրավունք" to "Ճանապարհային երթևեկության մասին օրենք, վարորդի ու ուղևորի իրավունքներ և պարտականություններ, վարորդական կարգեր։"),
    3 to ("Տրանսպորտային միջոցի տեխնիկական վիճակ" to "Անսարքություններ և այն պայմանները, որոնց դեպքում տրանսպորտային միջոցի շահագործումն արգելվում է։"),
    4 to ("Ճանապարհային նշաններ և գծանշումներ" to "Նախազգուշացնող, առաջնահերթության, արգելող, թելադրող և տեղեկատվական նշաններ, ճանապարհային գծանշումներ։"),
    5 to ("Խաչմերուկներ և առաջնահերթություն" to "Կարգավորվող ու չկարգավորվող խաչմերուկներ, երթևեկության հերթականություն և ճանապարհը զիջելու կանոններ։"),
    6 to ("Լուսացույց և կարգավորողի ազդանշաններ" to "Լուսացույցների ազդանշաններ, կարգավորողի դիրքեր և դրանցով երթևեկության կարգավորում։"),
    7 to ("Կանգառ, կայանում և երթևեկության գոտիներ" to "Կանգառի ու կայանման կանոններ, գոտիների ընտրություն և ճանապարհային գծանշումների կիրառություն։"),
    8 to ("Արագություն, քարշակում և բեռների փոխադրում" to "Արագության սահմանափակումներ, քարշակում, ուղևորների և բեռների փոխադրման կանոններ։"),
    9 to ("Վազանց, նախազգուշացնող ազդանշաններ և հատուկ իրավիճակներ" to "Վազանց, շրջադարձի ու վթարային ազդանշաններ, հատուկ տրանսպորտային միջոցներ և բարդ երթևեկային իրավիճակներ։"),
    10 to ("Առողջություն և առաջին օգնություն" to "Վթարի դեպքում տուժածի անվտանգություն, վնասվածքներ, արյունահոսություն, այրվածքներ և առաջին օգնության քայլեր։")
)
private fun groupTitle(group: Int): String = groupInfo[group]?.first ?: "Խումբ $group"
private fun groupDescription(group: Int): String = groupInfo[group]?.second.orEmpty()
private fun createMixedExam(bank: List<BankQuestion>, variant: Int): List<BankQuestion> {
    val seeded = kotlin.random.Random(variant * 7919 + 20261213)
    return bank.groupBy { it.group }.toSortedMap().values
        .flatMap { groupQuestions -> groupQuestions.shuffled(seeded).take(2) }
        .shuffled(seeded).take(20)
}

private fun loadArmenianBank(context: android.content.Context): List<BankQuestion> {
    val raw = context.assets.open("armenian_question_bank.json").bufferedReader().use { it.readText() }
    val root = JSONObject(raw).getJSONArray("questions")
    return (0 until root.length()).map { i ->
        val q = root.getJSONObject(i); val opts = q.getJSONArray("options")
        BankQuestion("${q.getInt("group")}-${q.getInt("number")}", q.getInt("group"), q.getInt("number"), q.getString("text"),
            (0 until opts.length()).map { opts.getString(it) }, q.getInt("correct"), q.getInt("page"), q.optBoolean("medical"))
    }
}

@Composable
fun QuestionBankScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val bank = remember { runCatching { loadArmenianBank(context) }.getOrDefault(emptyList()) }
    var mode by remember { mutableStateOf("menu") }
    var selectedGroup by remember { mutableIntStateOf(0) }
    var selectedQuestion by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var examQuestions by remember { mutableStateOf<List<BankQuestion>>(emptyList()) }
    var examTitle by remember { mutableStateOf("20 հարցանոց քննություն") }
    var answers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var finished by remember { mutableStateOf(false) }
    var showExplanation by remember { mutableStateOf(false) }
    val currentList = if (mode == "exam") examQuestions else bank.filter { selectedGroup == 0 || it.group == selectedGroup }
    val q = currentList.getOrNull(selectedQuestion)
    val score = examQuestions.count { answers[it.id] == it.correct }

    BackHandler(enabled = true) {
        if (mode != "menu") { mode = "menu"; finished = false; selectedQuestion = 0 }
        else onBack()
    }

    Scaffold(containerColor = Color(0xFFF4F7FB), topBar = {
        Column(Modifier.fillMaxWidth().background(Color(0xFF102A43)).padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text("ARM DRIVE AI", color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("A/B/C հարցաշարեր և քննություն", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = { if (mode == "menu") onBack() else { mode = "menu"; finished = false; selectedQuestion = 0 } }) { Text("‹  Վերադառնալ", color = Color(0xFFD7E8F5)) }
        }
    }) { pad ->
        when (mode) {
            "menu" -> LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(4.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ՔՈ ՎԱՐՈՐԴԱԿԱՆ ՃԱՆԱՊԱՐՀԸ", color = Color(0xFF9ED8C5), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
                            Text("Սովորիր թեմաներով։ Պատրաստվիր վստահ։", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("${bank.size} հարց • 10 ուսումնական թեմա • փորձնական քննություն", fontSize = 12.sp, color = Color(0xFFD7E8F5))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(color = Color(0xFF245B70), shape = RoundedCornerShape(30.dp)) { Text("10 ԽՈՒՄԲ", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                Surface(color = Color(0xFF245B70), shape = RoundedCornerShape(30.dp)) { Text("20 ՀԱՐՑԱՆՈՑ ՔՆՆՈՒԹՅՈՒՆ", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
                item { Text("Ուսուցման ռեժիմում պատասխանները բացատրվում են յուրաքանչյուր հարցից հետո։ Քննական ռեժիմում արդյունքը և ճիշտ պատասխանները երևում են միայն «ԱՎԱՐՏԵԼ»-ից հետո։", fontSize = 13.sp, color = Color.Gray) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("60 ԱՌԱՆՁԻՆ ՔՆՆԱԿԱՆ ՏԱՐԲԵՐԱԿ", color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Ընտրիր քո քննությունը", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Յուրաքանչյուր տարբերակ՝ 20 հարց բոլոր 10 խմբերից։ Անցողիկ շեմ՝ 18/20։", color = Color(0xFFD7E8F5), fontSize = 12.sp)
                        }
                    }
                }
                items((1..60).toList().chunked(3)) { rowVariants ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        rowVariants.forEach { variant ->
                            val accents = listOf(Color(0xFF247BA0), Color(0xFF6C63A8), Color(0xFF39856B), Color(0xFFB77936), Color(0xFF3572A5))
                            val accent = accents[(variant - 1) % accents.size]
                            Card(
                                Modifier.weight(1f).clickable {
                                    examTitle = "Քննական տարբերակ ${variant.toString().padStart(2, '0')}"
                                    examQuestions = createMixedExam(bank, variant)
                                    selectedQuestion = 0
                                    answers = emptyMap()
                                    finished = false
                                    mode = "exam"
                                },
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(17.dp),
                                elevation = CardDefaults.cardElevation(3.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(38.dp).background(accent.copy(alpha = .13f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                        Text(variant.toString().padStart(2, '0'), color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("ԹԵՍՏ", color = Color(0xFF526779), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("20 հարց", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        repeat(3 - rowVariants.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                item { Text("A/B/C ՀԱՐՑԱՇԱՐԵՐ՝ ԸՍՏ 10 ԽՄԲԵՐԻ", fontWeight = FontWeight.ExtraBold, color = Color(0xFF18364D), fontSize = 16.sp) }
                items((1..10).toList()) { g ->
                    val count = bank.count { it.group == g }
                    val accents = listOf(Color(0xFF247BA0), Color(0xFF6C63A8), Color(0xFF39856B), Color(0xFFB77936), Color(0xFF3572A5))
                    val accent = accents[(g - 1) % accents.size]
                    val symbols = listOf("↗", "§", "⚙", "⚑", "✣", "🚦", "P", "速度", "⇄", "✚")
                    Card(
                        Modifier.fillMaxWidth().clickable { selectedGroup = g; selectedQuestion = 0; selectedAnswer = -1; mode = "study" },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.size(48.dp).background(accent.copy(alpha = .12f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                Text(symbols[g - 1], color = accent, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("ԽՈՒՄԲ $g", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                Text(groupTitle(g), fontWeight = FontWeight.Bold, color = Color(0xFF18364D), fontSize = 15.sp)
                                Text(groupDescription(g), fontSize = 11.sp, color = Color(0xFF718397), lineHeight = 15.sp)
                                Text("$count հարց • Սկսել ուսուցումը", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text("›", color = accent, fontSize = 28.sp, fontWeight = FontWeight.Light)
                        }
                    }
                }
            }
            "study", "exam" -> {
                if (q == null) {
                    Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { Text("Հարցերը չեն բեռնվել։ Ստուգիր տվյալների բազան։") }
                } else if (mode == "exam" && finished) {
                    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("${examTitle.uppercase()} • ԱՎԱՐՏՎԱԾ Է", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp) }
                        item { Text("Արդյունք՝ $score / 20", fontSize = 24.sp, color = if (score >= 18) Color(0xFF087F65) else Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
                        item { Text(if (score >= 18) "ՀԱՋՈՂՈՒԹՅԱՄԲ ՀԱՆՁՆՎԱԾ Է" else "ՉԻ ՀԱՂԹԱՀԱՐՎԵԼ․ անհրաժեշտ է առնվազն 18 ճիշտ պատասխան", fontWeight = FontWeight.Bold) }
                        items(examQuestions) { item ->
                            val picked = answers[item.id]
                            Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${groupTitle(item.group)} • Հարց ${item.number}", color = Color.Gray, fontSize = 12.sp)
                                Text(item.text, fontWeight = FontWeight.SemiBold)
                                item.options.forEachIndexed { i, option ->
                                    Text("${i + 1}. $option", color = when { i == item.correct -> Color(0xFF087F65); i == picked -> Color(0xFFB3261E); else -> Color.DarkGray })
                                }
                                Text("Քո պատասխանը՝ ${picked?.plus(1) ?: "չի ընտրվել"} • Ճիշտ՝ ${item.correct + 1}", fontWeight = FontWeight.Bold)
                            } }
                        }
                        item { Button(onClick = { mode = "menu"; finished = false }, modifier = Modifier.fillMaxWidth()) { Text("ՎԵՐԱԴԱՌՆԱԼ") } }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F0F7)), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (mode == "exam") examTitle.uppercase() else groupTitle(q.group).uppercase(), color = Color(0xFF18364D), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(if (mode == "exam") "Քննական ընթացք" else "Ուսուցման ընթացք", color = Color(0xFF60798D), fontSize = 11.sp)
                                        Text("ՀԱՐՑ ${selectedQuestion + 1} / ${currentList.size}", color = Color(0xFF1557A0), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    LinearProgressIndicator(progress = { (selectedQuestion + 1f) / currentList.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF16865B), trackColor = Color(0xFFD3DFE9))
                                }
                            }
                        }
                        item { Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(q.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            if (q.medical) MedicalQuestionIllustration(q.text + " " + q.options.joinToString(" "))
                            q.options.forEachIndexed { i, option ->
                                val picked = if (mode == "exam") answers[q.id] else selectedAnswer
                                val bg = when { mode == "exam" && picked == i -> Color(0xFFDDF4E9); mode == "study" && selectedAnswer != -1 && i == q.correct -> Color(0xFFDDF4E9); mode == "study" && selectedAnswer == i && i != q.correct -> Color(0xFFFFE4E4); else -> Color(0xFFF4F7FA) }
                                Card(Modifier.fillMaxWidth().clickable(enabled = picked == null || picked == -1) {
                                    if (mode == "exam") answers = answers + (q.id to i) else { selectedAnswer = i; showExplanation = true }
                                }, colors = CardDefaults.cardColors(containerColor = bg)) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(30.dp).background(if (mode == "exam" && picked == i) Color(0xFF16865B) else Color(0xFFE3EAF1), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { Text("${i + 1}", color = if (mode == "exam" && picked == i) Color.White else Color(0xFF36536B), fontWeight = FontWeight.Bold) }; Spacer(Modifier.width(12.dp)); Text(option, Modifier.weight(1f), color = Color(0xFF20384D), fontWeight = if (mode == "exam" && picked == i) FontWeight.SemiBold else FontWeight.Normal); if (mode == "exam" && picked == i) Text("✓", color = Color(0xFF087F65), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold) }
                                }
                            }
                        } } }
                        if (mode == "study" && selectedAnswer != -1) {
                            item { if (q.medical) MedicalQuestionIllustration(q.text + " " + q.options[q.correct]) else RoadAnswerAnimation(q.text, selectedAnswer == q.correct) }
                            item { Card { Column(Modifier.padding(14.dp)) {
                                Text(if (selectedAnswer == q.correct) "ՃԻՇՏ ՊԱՏԱՍԽԱՆ ✓" else "ՍԽԱԼ ՊԱՏԱՍԽԱՆ ✕", fontWeight = FontWeight.ExtraBold, color = if (selectedAnswer == q.correct) Color(0xFF087F65) else Color(0xFFB3261E))
                                Text("Ճիշտ տարբերակ՝ ${q.correct + 1}. ${q.options[q.correct]}")
                            } } }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (mode == "exam") {
                                    OutlinedButton(onClick = { if (selectedQuestion > 0) selectedQuestion-- }, enabled = selectedQuestion > 0, modifier = Modifier.weight(1f)) { Text("Նախորդ") }
                                    Button(onClick = { if (selectedQuestion < 19) selectedQuestion++ else finished = true }, modifier = Modifier.weight(1f)) { Text(if (selectedQuestion == 19) "ԱՎԱՐՏԵԼ" else "Հաջորդ") }
                                } else {
                                    OutlinedButton(onClick = { if (selectedQuestion > 0) { selectedQuestion--; selectedAnswer = -1 } }, enabled = selectedQuestion > 0, modifier = Modifier.weight(1f)) { Text("Նախորդ") }
                                    Button(onClick = { if (selectedQuestion < currentList.lastIndex) selectedQuestion++ else mode = "menu"; selectedAnswer = -1 }, modifier = Modifier.weight(1f)) { Text("Հաջորդ հարցը") }
                                }
                            }
                        }
                        if (mode == "exam") item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F0F8)), shape = RoundedCornerShape(14.dp)) { Text("Ընտրված է՝ ${answers.size}/20 պատասխան։ Ընտրած տարբերակը նշվում է կանաչով։ Ճիշտ կամ սխալ լինելը կբացվի միայն քննության ավարտից հետո։", Modifier.padding(14.dp), color = Color(0xFF31536C), fontSize = 12.sp, fontWeight = FontWeight.Medium) } }
                    }
                }
            }
        }
    }
}


@Composable
private fun ExamEntryCard(kicker: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(kicker, color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Color(0xFFD7E8F5), fontSize = 12.sp)
            }
            Text("›", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
        }
    }
}

@Composable
private fun RoadAnswerAnimation(question: String, correct: Boolean) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(question, correct) { progress.snapTo(0f); progress.animateTo(1f, tween(1800)) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F0F7))) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("ՃԱՆԱՊԱՐՀԱՅԻՆ ԻՐԱՎԻՃԱԿ • ԱՆԻՄԱՑԻԱ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Canvas(Modifier.fillMaxWidth().height(155.dp)) {
                val roadTop = size.height * .2f; val roadBottom = size.height * .88f
                drawRect(Color(0xFF4B5563), Offset(0f, roadTop), Size(size.width, roadBottom-roadTop))
                for (i in 1..2) { val x=size.width*i/3f; var y=roadTop; while(y<roadBottom){drawLine(Color.White,Offset(x,y),Offset(x,y+17f),4f);y+=32f} }
                val x = size.width * (.12f + .72f * progress.value)
                val y = size.height*.57f
                drawRoundRect(if(correct) Color(0xFF16834A) else Color(0xFFC62828), Offset(x,y), Size(size.width*.15f,size.height*.18f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f))
                drawCircle(Color.White, 7f, Offset(x+size.width*.035f,y+size.height*.18f)); drawCircle(Color.White,7f,Offset(x+size.width*.12f,y+size.height*.18f))
                if (!correct) drawLine(Color.Red, Offset(x,y-20f), Offset(x+size.width*.15f,y+size.height*.22f), 6f)
            }
            Text(if (correct) "Ճիշտ ընթացքի ցուցադրում" else "Սխալ ընտրված տարբերակ․ համեմատիր ճիշտ պատասխանի հետ", fontSize = 12.sp)
        }
    }
}

@Composable
private fun MedicalQuestionIllustration(description: String) {
    val lower = description.lowercase()
    val type = when {
        "այրված" in lower || "սառեցնել այրվածքը" in lower -> 0
        "արյունահոս" in lower || "արյուն է հոսում" in lower || "արյունահոսությունը" in lower -> 1
        "շնչառ" in lower || "շնչուղի" in lower || "անգիտակից" in lower || "գիտակցությունը կորցրած" in lower -> 2
        "կոտրվածք" in lower || "անշարժաց" in lower || "ձեռքը" in lower -> 3
        "գլխի վնասվածք" in lower || "ողնաշարի" in lower || "գլուխն ու իրանը" in lower -> 4
        "կողքի" in lower || "կայուն կողքի" in lower || "ուշագնաց" in lower -> 5
        else -> 6
    }
    val labels = listOf(
        "ԱՅՐՎԱԾՔ • ՍԱՌԵՑՈՒՄ ՋՐՈՎ",
        "ԱՐՅՈՒՆԱՀՈՍՈՒԹՅՈՒՆ • ՈՒՂՂԱԿԻ ՃՆՇՈՒՄ",
        "ՇՆՉՈՒԹՅՈՒՆ • ՇՆՉՈՒՂԻՆԵՐԻ ՍՏՈՒԳՈՒՄ",
        "ԿՈՏՐՎԱԾՔ • ՎԵՐՋՈՒՅԹԻ ԱՆՇԱՐԺԱՑՈՒՄ",
        "ԳԼԽԻ ԵՎ ՈՂՆԱՇԱՐԻ ՎՆԱՍՎԱԾՔ",
        "ԿԱՅՈՒՆ ԿՈՂՔԻ ԴԻՐՔ",
        "ԱՌԱՋԻՆ ՕԳՆՈՒԹՅՈՒՆ • ԱՆՎՏԱՆԳՈՒԹՅՈՒՆ"
    )
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF4F0)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ԱՌԱՋԻՆ ՕԳՆՈՒԹՅՈՒՆ • ՈՒՍՈՒՑՈՂԱԿԱՆ ՊԱՏԿԵՐ", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF155B50))
            Canvas(Modifier.fillMaxWidth().height(190.dp).background(Color(0xFFF7FAFC), RoundedCornerShape(14.dp))) {
                val w=size.width; val h=size.height
                val skin=Color(0xFFFFD7B5); val blue=Color(0xFF2677B8); val dark=Color(0xFF24445D)
                drawLine(Color(0xFFDCE6ED), Offset(0f,h*.82f), Offset(w,h*.82f), 4f)
                when(type) {
                    0 -> {
                        drawRoundRect(skin, Offset(w*.18f,h*.42f), Size(w*.58f,h*.20f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(35f))
                        drawRoundRect(Color(0xFFE58B8B), Offset(w*.40f,h*.43f), Size(w*.20f,h*.18f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(20f))
                        drawLine(Color(0xFF8296A6), Offset(w*.16f,h*.13f), Offset(w*.16f,h*.36f), 9f)
                        drawLine(Color(0xFF8296A6), Offset(w*.16f,h*.13f), Offset(w*.31f,h*.13f), 9f)
                        for(i in 0..5) drawLine(Color(0xFF2699E8), Offset(w*(.25f+i*.07f),h*.16f), Offset(w*(.29f+i*.07f),h*.35f), 4f)
                        drawCircle(Color(0xFF2699E8), 5f, Offset(w*.52f,h*.32f))
                    }
                    1 -> {
                        drawRoundRect(skin, Offset(w*.14f,h*.46f), Size(w*.72f,h*.18f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(30f))
                        drawCircle(Color(0xFFC62828), 13f, Offset(w*.52f,h*.54f))
                        drawRoundRect(Color.White, Offset(w*.43f,h*.43f), Size(w*.22f,h*.20f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(9f))
                        drawLine(blue, Offset(w*.52f,h*.18f), Offset(w*.52f,h*.40f), 13f)
                        drawLine(blue, Offset(w*.52f,h*.28f), Offset(w*.40f,h*.39f), 11f)
                        drawLine(blue, Offset(w*.52f,h*.28f), Offset(w*.64f,h*.39f), 11f)
                    }
                    2,4 -> {
                        drawRoundRect(blue, Offset(w*.30f,h*.48f), Size(w*.48f,h*.22f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(24f))
                        drawCircle(skin, h*.12f, Offset(w*.27f,h*.52f))
                        drawLine(dark, Offset(w*.23f,h*.52f), Offset(w*.14f,h*.62f), 7f)
                        drawLine(blue, Offset(w*.42f,h*.68f), Offset(w*.35f,h*.83f), 10f)
                        drawLine(blue, Offset(w*.64f,h*.68f), Offset(w*.74f,h*.83f), 10f)
                        drawLine(Color(0xFF16865B), Offset(w*.12f,h*.25f), Offset(w*.26f,h*.25f), 7f)
                        drawLine(Color(0xFF16865B), Offset(w*.26f,h*.25f), Offset(w*.26f,h*.38f), 7f)
                        if(type==4) drawRoundRect(Color.White, Offset(w*.18f,h*.43f), Size(w*.20f,h*.18f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f))
                    }
                    3 -> {
                        drawRoundRect(skin, Offset(w*.23f,h*.43f), Size(w*.55f,h*.19f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(30f))
                        drawLine(blue, Offset(w*.32f,h*.22f), Offset(w*.66f,h*.70f), 15f)
                        drawLine(Color.White, Offset(w*.33f,h*.23f), Offset(w*.65f,h*.68f), 5f)
                        drawCircle(skin, 23f, Offset(w*.76f,h*.43f))
                    }
                    5 -> {
                        drawRoundRect(blue, Offset(w*.24f,h*.49f), Size(w*.54f,h*.18f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(30f))
                        drawCircle(skin, h*.11f, Offset(w*.22f,h*.53f))
                        drawLine(blue, Offset(w*.52f,h*.62f), Offset(w*.70f,h*.77f), 14f)
                        drawLine(blue, Offset(w*.48f,h*.62f), Offset(w*.36f,h*.78f), 14f)
                        drawLine(blue, Offset(w*.21f,h*.58f), Offset(w*.09f,h*.72f), 11f)
                    }
                    else -> {
                        drawRoundRect(Color(0xFFDFE9F0), Offset(w*.18f,h*.25f), Size(w*.64f,h*.50f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(24f))
                        drawCircle(Color(0xFF16865B), 34f, Offset(w*.50f,h*.49f))
                        drawLine(Color.White, Offset(w*.50f,h*.31f), Offset(w*.50f,h*.67f), 10f)
                        drawLine(Color.White, Offset(w*.32f,h*.49f), Offset(w*.68f,h*.49f), 10f)
                    }
                }
            }
            Text(labels[type], fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF155B50))
            Text("Նկարը ուսումնական սխեմա է․ իրական դեպքի ժամանակ նախ ապահովիր դեպքի վայրի անվտանգությունը և զանգիր 112։", fontSize = 10.sp, color = Color(0xFF61778A))
        }
    }
}

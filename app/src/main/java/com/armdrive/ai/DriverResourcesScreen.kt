package com.armdrive.ai

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HqbOffice(val region: String, val address: String)

private val hqbOffices = listOf(
    HqbOffice("Երևան", "Էրեբունի վարչական շրջան, Գաջեգործների փողոց, 76 շենք"),
    HqbOffice("Շիրակ • Գյումրի", "Թբիլիսյան խճուղի, 2/14"),
    HqbOffice("Լոռի • Վանաձոր", "Լոռվա-1 ՀՔԲ-ի տարածք"),
    HqbOffice("Արմավիր • Մեծամոր", "1-ին թաղամաս, վարչական շենք 1"),
    HqbOffice("Կոտայք • Նոր Գյուղ", "Ակունք համայնք, 1-ին փողոց, 7/1"),
    HqbOffice("Արարատ", "Մխչյան-Հովտաշեն 1"),
    HqbOffice("Արագածոտն • Աշտարակ", "Էջմիածնի խճուղի 2/1"),
    HqbOffice("Սյունիք • Կապան", "Գ. Արզումանյան փողոց, 128բ"),
    HqbOffice("Տավուշ • Իջևան", "Վասիլյան փողոց, 3"),
    HqbOffice("Գեղարքունիք • Սևան", "Լճաշենի խաչմերուկ"),
    HqbOffice("Գեղարքունիք • Մարտունի", "Մյասնիկյան փողոց, 100/1"),
    HqbOffice("Սյունիք • Գորիս", "Երևանյան խճուղի, 17/1"),
    HqbOffice("Վայոց ձոր • Եղեգնաձոր", "Երևանյան խճուղի, 3/2")
)

private data class DriverTip(val title: String, val body: String)

private val driverTips = listOf(
    DriverTip("Ամառ • չոր ճանապարհ", "Ստուգիր անվադողերի ճնշումը սառը վիճակում և պահպանիր արտադրողի նշած չափը։ Շոգին մեծացրու հետևելու հեռավորությունը, մի թող երեխաների կամ կենդանիների մեքենայում, իսկ երկար ճանապարհին պարբերաբար հանգստացիր։"),
    DriverTip("Ձմեռ • ձյուն և սառնամանիք", "Մեկնելուց առաջ մաքրիր ապակիները, հայելիները, լուսարձակներն ու տանիքը ձյունից։ Սկսիր սահուն, արգելակիր նախապես, մի կատարիր կտրուկ ղեկային շարժումներ։ Պահիր տաք հագուստ, լիցքավորված հեռախոս և անհրաժեշտության դեպքում ձյան շղթաներ։"),
    DriverTip("Անձրև և ջրային շերտ", "Նվազեցրու արագությունը, մի օգտագործիր կրուիզ-կոնտրոլը ջրով ծածկված ճանապարհին և մեծացրու հեռավորությունը։ Եթե ղեկը թեթևանում է ջրապլանավորման պատճառով, բաց թող գազը և պահիր ղեկը ուղիղ․ մի արգելակիր կտրուկ։"),
    DriverTip("Սառույց և սահք", "Ամենավտանգավորն է կամուրջների, ստվերոտ հատվածների ու առավոտյան ժամերին։ Գործիր սահուն։ Եթե մեքենայի հետևը սահում է, նայիր դեպի անվտանգ ուղղությունը և ղեկը մեղմ ուղղիր սահքի կողմը՝ խուսափելով կտրուկ արգելակումից։ ABS-ի դեպքում ուժեղ և շարունակական սեղմիր արգելակը։"),
    DriverTip("Առջևի քարշակ", "Քարշող անիվները առջևում են։ Արագացնելիս չափազանց շատ գազը կարող է առաջացնել առջևի առանցքի սահք։ Շրջադարձ մտիր չափավոր արագությամբ և արագացրու աստիճանաբար։"),
    DriverTip("Հետևի քարշակ", "Քարշող անիվները հետևում են։ Թաց կամ սառած ճանապարհին կտրուկ արագացումը կարող է հետևի մասը դուրս բերել։ Օգտագործիր նուրբ գազ և մի անջատիր կայունացման համակարգը հանրային ճանապարհին։"),
    DriverTip("Լիաքարշակ (4×4/AWD)", "Լիաքարշակը օգնում է մեկնարկել և արագացնել, բայց չի կրճատում արգելակման ճանապարհը։ Անվադողերի վիճակը և անվտանգ արագությունը շարունակում են վճռորոշ լինել։"),
    DriverTip("Բարձր կամ ցածր կախոց (подвеска)", "Բարձրացված մեքենան կարող է ունենալ ավելի բարձր ծանրության կենտրոն և շրջվելու մեծացած ռիսկ։ Չափազանց ցածր կախոցը կարող է վնասվել փոսերից և փոխել երկրաչափությունը։ Փոփոխությունները կատարիր մասնագետի մոտ՝ պահպանելով արտադրողի թույլատրած չափերն ու լուսարձակների կարգավորումը։"),
    DriverTip("Ձմեռային և ամառային անվադողեր", "Փոխիր ըստ եղանակային պայմանների, ոչ միայն օրացույցի։ Երբ ջերմաստիճանը կայունորեն մոտենում է +7°C-ից ցածրին՝ դիտարկիր ձմեռային անվադողեր, իսկ կայուն տաք եղանակին՝ ամառային։ Ստուգիր քայլքի խորությունը, արտադրության տարեթիվը, վնասվածքները և բոլոր անիվների համապատասխանությունը։ ՀՀ-ում պարտադիր պահանջների/ժամկետների մասին հավելվածում պետք է հղում տրվի գործող իրավական ակտին՝ մինչև հրապարակումը իրավաբանորեն ստուգված։"),
    DriverTip("Վառելիքը վերջանում է", "Մի կանգնիր երթևեկելի գոտում, եթե հնարավոր է անվտանգ դուրս գալ։ Միացրու վթարային ազդանշանը, կանգնիր հնարավորինս աջ՝ անվտանգ վայրում, տեղադրիր վթարային կանգառի նշանը օրենքով պահանջվող հեռավորության վրա և օգնություն կանչիր։ Մի քայլիր երթևեկելի մասով։"),
    DriverTip("Անվադողի վնասում", "Անվտանգության դեպքում դանդաղեցրու առանց կտրուկ արգելակման, միացրու վթարային ազդանշանը և կանգնիր հարթ ու անվտանգ տեղում։ Փոխիր անիվը միայն եթե դա կարելի է անել երթևեկությունից հեռու։ Մայրուղում կամ վտանգավոր վայրում դիմիր ճանապարհային օգնության։"),
    DriverTip("Վահանակի կարմիր ազդանշաններ", "Կարմիր յուղի ճնշման, գերտաքացման կամ արգելակային համակարգի նախազգուշացումը սովորաբար պահանջում է անվտանգ կանգ և շարժիչի անջատում՝ ըստ մեքենայի ձեռնարկի։ Մի շարունակիր ճանապարհը, մինչև պատճառը չստուգվի։"),
    DriverTip("Վահանակի դեղին/նարնջագույն ազդանշաններ", "Check Engine, ABS, airbag, TPMS և կայունացման համակարգի նշանները ցույց են տալիս անսարքություն կամ սահմանափակում։ Կարդա մեքենայի ձեռնարկը, ստուգիր պատճառը ախտորոշմամբ և հնարավորինս շուտ դիմիր մասնագետի։ Թարթող Check Engine-ի դեպքում նվազեցրու բեռը և կանգնիր անվտանգ վայրում։"),
    DriverTip("Կանաչ և կապույտ ազդանշաններ", "Սովորաբար տեղեկացնում են միացված գործառույթի մասին, օրինակ՝ շրջադարձի ցուցիչ, լույսեր կամ հեռահար լույսեր։ Կապույտ հեռահար լույսերը փոխիր մոտակա լույսերի, երբ կարող են կուրացնել մյուս վարորդներին։ Նշանների ճշգրիտ իմաստը ստուգիր հենց քո մեքենայի ձեռնարկում։"),
    DriverTip("Պարեկը կանգնեցրել է մեքենան", "Կանգնիր անվտանգ տեղում, մնա հանգիստ, ձեռքերդ պահիր տեսանելի դիրքում և կատարիր օրինական պահանջները։ Կարող ես քաղաքավարի հարցնել կանգնեցման պատճառը և ծառայողի տվյալները։ Փաստաթղթերը ներկայացրու օրենքով սահմանված կարգով։ Մի առաջարկիր և մի տուր կաշառք։ Եթե համաձայն չես արձանագրության հետ, նշիր առարկությունդ և օգտվիր բողոքարկման կարգից։ Հստակ լիազորություններն ու պահանջվող ընթացակարգը պետք է ցուցադրվեն գործող ՀՀ օրենքի հղումով։"),
    DriverTip("Վթարի դեպքում", "Նախ ապահովիր մարդկանց անվտանգությունը, կանգնեցրու մեքենան, միացրու վթարային ազդանշանը և տեղադրիր վթարային կանգառի նշանը։ Վնասվածքների դեպքում զանգիր շտապ օգնություն և ոստիկանություն։ Մի տեղափոխիր մեքենան կամ առարկաները, եթե դա չի պահանջվում մարդկանց անվտանգությունն ապահովելու կամ օրենքով նախատեսված դեպքով։ Լուսանկարիր ընդհանուր տեսարանը, համարանիշները, վնասները, նշաններն ու ճանապարհի հետքերը՝ առանց վտանգ ստեղծելու։")
)

@Composable
fun DriverResourcesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var savedFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var message by remember { mutableStateOf("Նկարները պահվում են հավելվածի անձնական տարածքում։") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTipCategory by remember { mutableIntStateOf(-1) }

    fun refreshGallery() {
        val dir = File(context.filesDir, "accident_photos")
        savedFiles = dir.listFiles()?.filter { it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp") }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    LaunchedEffect(Unit) { refreshGallery() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val dir = File(context.filesDir, "accident_photos").apply { mkdirs() }
                    var count = 0
                    uris.forEach { uri ->
                        try {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
                            val target = File(dir, "ACCIDENT_$stamp.jpg")
                            context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                            if (target.exists() && target.length() > 0) count++
                        } catch (_: Exception) { }
                    }
                    count
                }
                refreshGallery()
                message = "Պահպանվեց $result նկար։ Բնօրինակ ֆայլը չի փոփոխվել։"
            }
        }
    }

    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(Color(0xFF12365A)).padding(16.dp)) {
                Text("ARM DRIVE AI", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Վարորդի ուղեցույց և օգտակար ծառայություններ", color = Color(0xFFD8E8F7))
                TextButton(onClick = onBack) { Text("← Վերադառնալ", color = Color.White) }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab) {
                listOf("Խորհուրդներ", "ՀՔԲ հասցեներ", "ՆԿԱՐՆԵՐ").forEachIndexed { index, label ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(label) })
                }
            }
            when (selectedTab) {
                0 -> {
                    val tipCategories = listOf(
                        Triple("Եղանակ և ճանապարհ", "Ամառ, ձմեռ, անձրև, սառույց", "☀"),
                        Triple("Մեքենայի կառավարում", "Քարշակ, կախոց և անվադողեր", "⚙"),
                        Triple("Անվտանգ կանգառ", "Վառելիք, անվադողի վնասում", "△"),
                        Triple("Օրենք և արտակարգ դեպքեր", "Պարեկ, վթար և գործողություններ", "＋"),
                        Triple("Վահանակի նշաններ", "Կարմիր, դեղին, կանաչ և կապույտ ազդանշաններ", "◉")
                    )
                    val categoryTips = listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7, 8), listOf(9, 10), listOf(13, 14), listOf(11, 12))
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (selectedTipCategory == -1) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(24.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Text("ARM DRIVE AI • DRIVER GUIDE", color = Color(0xFF9ED8C5), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                                        Text("Վարորդի խելացի ուղեցույց", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Ընտրիր թեման և բացիր քեզ անհրաժեշտ խորհուրդները։", color = Color(0xFFD7E8F5), fontSize = 13.sp)
                                        Text("15 խորհուրդ • 5 հիմնական բաժին", color = Color(0xFF9ED8C5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            items(tipCategories.indices.toList().chunked(2)) { rowItems ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                    rowItems.forEach { index ->
                                        val colors = listOf(Color(0xFF247BA0), Color(0xFF39856B), Color(0xFFB77936), Color(0xFF6C63A8))
                                        val accent = colors[index]
                                        Card(Modifier.weight(1f).height(158.dp).clickable { selectedTipCategory = index }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(3.dp)) {
                                            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                                Box(Modifier.size(42.dp).background(accent.copy(alpha = .13f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                                    Text(tipCategories[index].third, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(tipCategories[index].first, color = Color(0xFF18364D), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                                    Text(tipCategories[index].second, color = Color(0xFF718397), fontSize = 10.sp)
                                                    Text("${categoryTips[index].size} խորհուրդ  ›", color = accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                            item { Text("Ուսումնական ուղեցույց է․ մեքենայի կոնկրետ ազդանշանների և պարտադիր իրավական պահանջների համար ստուգիր արտադրողի ձեռնարկն ու գործող ՀՀ իրավական ակտերը։", color = Color.Gray, fontSize = 12.sp) }
                        } else {
                            val category = tipCategories[selectedTipCategory]
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF123B5D)), shape = RoundedCornerShape(20.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        TextButton(onClick = { selectedTipCategory = -1 }) { Text("← Բոլոր բաժինները", color = Color(0xFF9ED8C5)) }
                                        Text(category.first, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(category.second, color = Color(0xFFD7E8F5), fontSize = 12.sp)
                                    }
                                }
                            }
                            items(categoryTips[selectedTipCategory]) { tipIndex ->
                                val tip = driverTips[tipIndex]
                                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(tip.title, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1557A0), fontSize = 16.sp)
                                        if (tipIndex == 11 || tipIndex == 12) {
                                            DashboardSignalGallery(showYellow = tipIndex == 11)
                                        }
                                        Text(tip.body, color = Color(0xFF263746), fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("ՀԱՇՎԱՌՄԱՆ-ՔՆՆԱԿԱՆ ԲԱԺԻՆՆԵՐ (ՀՔԲ)", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF12365A)) }
                    item { Text("Հերթագրում՝ roadpolice.am կամ Earlyone։ Տեղեկատու հեռախոս՝ 060 83-83-02։ Աշխատանքային ժամերը և ծառայության մատչելիությունը նախապես ճշտիր։", fontSize = 13.sp, color = Color.Gray) }
                    items(hqbOffices) { office ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                                Text(office.region, fontWeight = FontWeight.Bold, color = Color(0xFF1557A0))
                                Text(office.address, fontSize = 14.sp)
                            }
                        }
                    }
                    item { Text("Պաշտոնական հասցեների աղբյուր՝ mia.gov.am/registration-and-examination-departments", fontSize = 11.sp, color = Color.Gray) }
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("ՎԹԱՐԻ ՆԿԱՐՆԵՐ", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF12365A))
                        Text("Ընտրիր նկարներ հեռախոսի պատկերասրահից։ Հավելվածը կպահի պատճենը և կցուցադրի ամսաթիվ/ժամը։ Նկարների բնօրինակները չեն խմբագրվում։", fontSize = 13.sp, color = Color.Gray)
                        Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) { Text("＋ Ավելացնել նկարներ հեռախոսից") }
                        Text(message, color = Color(0xFF087F65), fontSize = 12.sp)
                    }
                    if (savedFiles.isEmpty()) item { Text("Դեռ պահպանված նկարներ չկան։", color = Color.Gray) }
                    items(savedFiles, key = { it.name }) { file ->
                        val bitmap = remember(file.absolutePath, file.lastModified()) { BitmapFactory.decodeFile(file.absolutePath) }
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Պահպանված վթարի նկար", modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp))
                                Text(SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault()).format(Date(file.lastModified())), color = Color(0xFF1557A0), fontWeight = FontWeight.Bold)
                                Text(file.name, fontSize = 11.sp, color = Color.Gray)
                                TextButton(onClick = { file.delete(); refreshGallery(); message = "Նկարը ջնջվեց հավելվածի անձնական պահոցից։" }) { Text("Ջնջել նկարը") }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun DashboardSignalGallery(showYellow: Boolean) {
    val signals = if (showYellow) listOf(
        Triple("ENGINE", "Շարժիչի անսարքություն", Color(0xFFD58B19)),
        Triple("ABS", "Հակաբլոկավորման համակարգ", Color(0xFFD58B19)),
        Triple("AIRBAG", "Անվտանգության բարձիկ", Color(0xFFD58B19)),
        Triple("TPMS", "Անվադողի ճնշում", Color(0xFFD58B19)),
        Triple("ESP", "Կայունացման համակարգ", Color(0xFFD58B19)),
        Triple("⚙", "Փոխանցման համակարգ", Color(0xFFD58B19))
    ) else listOf(
        Triple("OIL", "Յուղի ճնշում", Color(0xFFC62828)),
        Triple("TEMP", "Շարժիչի գերտաքացում", Color(0xFFC62828)),
        Triple("(!)", "Արգելակային համակարգ", Color(0xFFC62828)),
        Triple("BAT", "Մարտկոցի լիցքավորում", Color(0xFFC62828)),
        Triple("BELT", "Անվտանգության գոտի", Color(0xFF247BA0)),
        Triple("HIGH", "Հեռահար լույսեր", Color(0xFF247BA0))
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (showYellow) "ԴԵՂԻՆ / ՆԱՐՆՋԱԳՈՒՅՆ ԱԶԴԱՆՇԱՆՆԵՐ" else "ԿԱՐՄԻՐ ԵՎ ՏԵՂԵԿԱՏՎԱԿԱՆ ԱԶԴԱՆՇԱՆՆԵՐ", color = Color(0xFF61778A), fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
        signals.chunked(2).forEach { rowSignals ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowSignals.forEach { signal ->
                    Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F6F9)), shape = RoundedCornerShape(13.dp)) {
                        Row(Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(42.dp).background(signal.third.copy(alpha = .12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Text(signal.first, color = signal.third, fontSize = if (signal.first.length > 4) 8.sp else 12.sp, fontWeight = FontWeight.Black)
                            }
                            Text(signal.second, color = Color(0xFF263746), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (rowSignals.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text("Նշանի ճշգրիտ իմաստը կարող է տարբերվել ըստ մեքենայի մոդելի․ համեմատիր մեքենայի ձեռնարկի հետ։ Կարմիր նախազգուշացման դեպքում սովորաբար պետք է անվտանգ կանգնել։", color = Color(0xFF7B8792), fontSize = 11.sp)
    }
}

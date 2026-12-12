package com.armdrive.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ArmDriveApp() } }
}
private enum class Screen { HOME, RULES, TEST, SCENE, PROGRESS }
private enum class Lang { HY, RU, EN }

@Composable private fun ArmDriveApp() {
 var lang by remember { mutableStateOf(Lang.HY) }
 var category by remember { mutableStateOf("B") }
 var screen by remember { mutableStateOf(Screen.HOME) }
 var selected by remember { mutableStateOf<Int?>(null) }
 var total by remember { mutableIntStateOf(0) }
 var correct by remember { mutableIntStateOf(0) }
 val hy=lang==Lang.HY; val ru=lang==Lang.RU
 fun tr(h:String,r:String,e:String)=if(hy) h else if(ru) r else e
 MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF1456A0),secondary=Color(0xFF008B72))) {
  Scaffold(containerColor=Color(0xFFF3F6FA)){ pad ->
   LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
    item {
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
      Column { Text("ARM DRIVE AI",fontSize=25.sp,fontWeight=FontWeight.ExtraBold,color=Color(0xFF12365A)); Text(tr("Քո թվային վարորդական հրահանգիչը","Твой цифровой инструктор","Your digital driving instructor"),color=Color.Gray,fontSize=12.sp) }
      Row { listOf(Lang.HY to "ՀՅ",Lang.RU to "RU",Lang.EN to "EN").forEach{(l,s)->Text(s,Modifier.clickable{lang=l}.background(if(lang==l) Color(0xFFD7E8FA) else Color.Transparent,RoundedCornerShape(8.dp)).padding(8.dp),fontWeight=FontWeight.Bold)} }
     }
    }
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF12365A)),shape=RoundedCornerShape(16.dp)){
      Column(Modifier.padding(14.dp)){
       Text(tr("Ընտրիր վարորդական կարգը","Выбери категорию","Choose licence category"),color=Color.White)
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        listOf("A","B","C","D","BE","CE","DE","AM").forEach{c->FilterChip(selected=category==c,onClick={category=c},label={Text(c)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Color(0xFF9BE0CE),labelColor=Color.White))}
       }
      }
     }
    }
    if(screen==Screen.HOME){
     item{Tile("📘",tr("Ճանապարհային կանոններ","Правила дорожного движения","Traffic rules"),tr("Նշաններ, գծանշումներ և կանոններ","Знаки, разметка и правила","Signs, markings and rules")){screen=Screen.RULES}}
     item{Tile("📝",tr("Քննության թեստեր","Экзаменационные тесты","Practice exams"),tr("Ստուգիր գիտելիքներդ","Проверь свои знания","Check your knowledge")){screen=Screen.TEST;selected=null}}
     item{Tile("🚦",tr("Ճանապարհային իրավիճակներ","Дорожные ситуации","Road situations"),tr("Սովորիր տեսողական օրինակներով","Учись на наглядных примерах","Learn with visual examples")){screen=Screen.SCENE}}
     item{Tile("📈",tr("Իմ առաջընթացը","Мой прогресс","My progress"),tr("Ճիշտ պատասխաններ՝ $correct / $total","Верных ответов: $correct / $total","Correct answers: $correct / $total")){screen=Screen.PROGRESS}}
    } else {
     item{TextButton(onClick={screen=Screen.HOME}){Text("← "+tr("Վերադառնալ","Назад","Back"))};Text(when(screen){Screen.RULES->tr("Ճանապարհային կանոններ","Правила","Traffic rules");Screen.TEST->tr("Քննության թեստեր","Тесты","Practice test");Screen.SCENE->tr("Ճանապարհային իրավիճակներ","Ситуации","Road situations");else->tr("Իմ առաջընթացը","Прогресс","Progress")},fontSize=22.sp,fontWeight=FontWeight.Bold)}
     when(screen){
      Screen.RULES->item{Panel(tr("Ուսումնական բաժին","Учебный раздел","Learning section"),tr("Ճանապարհային նշաններ • գծանշումներ • խաչմերուկներ • առավելության իրավունք • կանգառ և կայանում","Дорожные знаки • разметка • перекрёстки • преимущество • остановка и стоянка","Road signs • markings • intersections • right of way • stopping and parking"),tr("Բովանդակությունը կհամալրվի ՀՀ գործող պաշտոնական աղբյուրներով ստուգումից հետո։","Материалы будут добавлены после проверки по официальным источникам РА.","Content will be added after verification against official Armenian sources."))}
      Screen.TEST->item{
       Panel(tr("Նկարով հարց • Խաչմերուկ","Вопрос с рисунком • Перекрёсток","Picture question • Intersection"),tr("Ո՞ր մեքենան պետք է անցնի առաջինը։ Կապույտը գլխավոր ճանապարհով է, կարմիրը՝ երկրորդական ճանապարհից։","Какой автомобиль должен проехать первым? Синий едет по главной дороге, красный — со второстепенной.","Which car should go first? Blue is on the main road; red is entering from the side road."),"Կարգ՝ $category")
       IntersectionQuestion(selected)
       val opts=listOf(tr("Կապույտ մեքենան (A)","Синий автомобиль (A)","Blue car (A)"),tr("Կարմիր մեքենան (B)","Красный автомобиль (B)","Red car (B)"),tr("Ով ավելի արագ մոտենա","Кто подъедет быстрее","Whichever arrives faster"))
       opts.forEachIndexed{i,s->Card(Modifier.fillMaxWidth().padding(vertical=4.dp).clickable{if(selected==null){selected=i;total++;if(i==0)correct++}},colors=CardDefaults.cardColors(containerColor=if(selected==i)Color(0xFFDCEFE8) else Color.White)){Text(listOf("A. ","B. ","C. ")[i]+s,Modifier.padding(15.dp))}}
       if(selected!=null){
        Text(if(selected==0)tr("Ճիշտ պատասխան։ Սկզբում անցնում է կապույտ մեքենան։","Правильный ответ. Сначала проезжает синий автомобиль.","Correct. The blue car goes first." ) else tr("Սխալ պատասխան։ Տես՝ ինչ վտանգավոր իրավիճակ կարող է առաջանալ, ապա՝ ճիշտ հերթականությունը։","Неверно. Сначала показана опасная ситуация, затем правильная очередность.","Incorrect. First see the unsafe situation, then the correct order."),fontWeight=FontWeight.Bold,color=if(selected==0)Color(0xFF087A55) else Color.Red)
        Text(tr("Պատճառը՝ կապույտ մեքենան գլխավոր ճանապարհով է, իսկ կարմիրը պետք է զիջի ճանապարհը։","Причина: синий автомобиль движется по главной дороге, красный обязан уступить.","Reason: the blue car is on the main road; the red car must yield." ))
        Button(onClick={selected=null}){Text(tr("Հաջորդ հարցը","Следующий вопрос","Next question"))}
       }
       Text(tr("Ուսումնական օրինակ է․ ճանապարհային նշաններն ու իրական իրավիճակը միշտ պետք է ստուգել։ Սա պաշտոնական քննական հարց չէ։","Учебный пример. Всегда проверяй реальные знаки и ситуацию. Это не официальный экзаменационный вопрос.","Learning example only. Always check actual signs and conditions. Not an official exam question."),fontSize=11.sp,color=Color.Gray)
      }
      Screen.SCENE->item{Panel(tr("Խաչմերուկի սխեմա","Схема перекрёстка","Intersection sketch"),tr("Դիտիր ճանապարհային միջավայրը։","Изучи дорожную обстановку.","Observe the road environment."),tr("Վարժության նպատակ՝ նկատել երթևեկության մասնակիցներին և գնահատել իրավիճակը։","Цель — заметить участников движения и оценить ситуацию.","Goal: identify road users and assess the situation."));Intersection()}
      Screen.PROGRESS->item{Panel(tr("Արդյունքներ","Результаты","Results"),"$correct / $total",tr("Ընտրված կարգ՝ $category","Выбранная категория: $category","Selected category: $category"))}
      else->Unit
     }
    }
    item{Text("MVP 0.1.0 • Android",fontSize=11.sp,color=Color.Gray)}
   }
  }
 }
}
@Composable private fun Tile(icon:String,title:String,subtitle:String,onClick:()->Unit){
 Card(Modifier.fillMaxWidth().clickable(onClick=onClick),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
  Row(Modifier.padding(17.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(48.dp).background(Color(0xFFE8F1FF),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Text(icon,fontSize=24.sp)};Spacer(Modifier.width(13.dp));Column{Text(title,fontWeight=FontWeight.Bold,fontSize=16.sp);Text(subtitle,color=Color.Gray,fontSize=12.sp)}}
 }
}
@Composable private fun Panel(title:String,body:String,note:String){
 Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.padding(17.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){Text(title,color=Color(0xFF1456A0),fontWeight=FontWeight.Bold);Text(body,fontSize=18.sp,fontWeight=FontWeight.SemiBold);Text(note,fontSize=12.sp,color=Color.Gray)}}
}

@Composable private fun IntersectionQuestion(selected:Int?){
 val progress= remember { Animatable(0f) }
 LaunchedEffect(selected){
  progress.snapTo(0f)
  if(selected!=null) progress.animateTo(1f, animationSpec=tween(durationMillis=3200))
 }
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Canvas(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFE5F0E7))){
   val w=size.width; val h=size.height; val road=Color(0xFF555B63); val p=progress.value
   drawRect(road,Offset(w*.36f,0f),Size(w*.28f,h))
   drawRect(road,Offset(0f,h*.36f),Size(w,h*.28f))
   for(i in 0..5){val y=i*h/6f;drawLine(Color.White,Offset(w*.5f,y),Offset(w*.5f,y+13),3f);val x=i*w/6f;drawLine(Color.White,Offset(x,h*.5f),Offset(x+13,h*.5f),3f)}
   // Correct: blue passes first, then red. Wrong: both enter together and collide.
   val blueTravel=when { selected==null -> 0f; selected==0 -> (p*2f).coerceIn(0f,1f); else -> (p*2f).coerceIn(0f,1f) }
   val redTravel=when { selected==null -> 0f; selected==0 -> ((p-.5f)*2f).coerceIn(0f,1f); else -> (p*2f).coerceIn(0f,1f) }
   val blueY=h*(.76f-.58f*blueTravel)
   val redX=w*(.12f+.72f*redTravel)
   drawRoundRect(Color(0xFF1976D2),Offset(w*.425f,blueY),Size(w*.15f,h*.12f),androidx.compose.ui.geometry.CornerRadius(12f))
   drawRoundRect(Color(0xFFE53935),Offset(redX,h*.425f),Size(w*.15f,h*.15f),androidx.compose.ui.geometry.CornerRadius(12f))
   // Impact flash, sparks and a clear collision marker on the incorrect answer.
   if(selected!=null && selected!=0 && p>=.48f && p<=.88f){
    val pulse=if(p<.58f) (p-.48f)/.10f else (1f-(p-.58f)/.30f).coerceIn(0f,1f)
    val c=Offset(w*.5f,h*.5f)
    drawCircle(Color(0xFFFFB300).copy(alpha=pulse*.75f),34f+22f*pulse,c)
    drawCircle(Color(0xFFE53935).copy(alpha=pulse*.28f),58f+18f*pulse,c)
    for(i in 0..7){
     val angle=i*0.785398f
     val start=Offset(c.x+kotlin.math.cos(angle)*24f,c.y+kotlin.math.sin(angle)*24f)
     val end=Offset(c.x+kotlin.math.cos(angle)*58f,c.y+kotlin.math.sin(angle)*58f)
     drawLine(Color(0xFFFF6D00).copy(alpha=pulse),start,end,5f)
    }
    drawLine(Color.White.copy(alpha=pulse),Offset(c.x-17f,c.y-17f),Offset(c.x+17f,c.y+17f),7f)
    drawLine(Color.White.copy(alpha=pulse),Offset(c.x+17f,c.y-17f),Offset(c.x-17f,c.y+17f),7f)
   }
   // Red warning border appears after the collision.
   if(selected!=null && selected!=0 && p>.58f){
    drawRoundRect(Color(0xFFE53935).copy(alpha=((p-.58f)/.3f).coerceIn(0f,.8f)),Offset(5f,5f),Size(w-10f,h-10f),androidx.compose.ui.geometry.CornerRadius(18f),style=androidx.compose.ui.graphics.drawscope.Stroke(width=7f))
   }
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
   Text("🟦 A • "+if(selected==null)"Գլխավոր ճանապարհ" else "Կապույտ մեքենա",fontSize=12.sp,color=Color(0xFF1456A0),fontWeight=FontWeight.Bold)
   Text("🟥 B • Երկրորդական",fontSize=12.sp,color=Color(0xFFE53935),fontWeight=FontWeight.Bold)
  }
  if(selected!=null){
   Text(if(selected==0)"Ճիշտ հերթականություն՝ A → B" else "💥 ԲԱԽՈՒՄ․ երկու մեքենաները միաժամանակ մտան խաչմերուկ։",fontSize=14.sp,fontWeight=FontWeight.ExtraBold,color=if(selected==0)Color(0xFF087A55) else Color(0xFFD00000))
   if(selected!=0) Text("Ճիշտ տարբերակ՝ A-ն անցնում է առաջինը, B-ն սպասում է և զիջում ճանապարհը։",fontSize=13.sp,color=Color(0xFF12365A),fontWeight=FontWeight.SemiBold)
  }
 }
}
@Composable private fun Intersection(){
 Canvas(Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFE5F0E7),RoundedCornerShape(16.dp))){
  val road=Color(0xFF555B63)
  drawRect(road,Offset(size.width*.38f,0f),Size(size.width*.24f,size.height))
  drawRect(road,Offset(0f,size.height*.38f),Size(size.width,size.height*.24f))
  for(i in 0..5){val p=i*size.height/6f;drawLine(Color.White,Offset(size.width*.5f,p),Offset(size.width*.5f,p+14),4f);val x=i*size.width/6f;drawLine(Color.White,Offset(x,size.height*.5f),Offset(x+14,size.height*.5f),4f)}
  drawCircle(Color(0xFF1976D2),13f,Offset(size.width*.5f,size.height*.18f));drawCircle(Color(0xFFE53935),13f,Offset(size.width*.18f,size.height*.5f))
 }
}

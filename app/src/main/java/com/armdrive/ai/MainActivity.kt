package com.armdrive.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
       Panel(tr("Ուսումնական օրինակ","Учебный пример","Learning sample"),tr("Ինչպե՞ս պետք է վարվի վարորդը խաչմերուկին մոտենալիս։","Как действовать при приближении к перекрёстку?","What should a driver do when approaching an intersection?"),"Կարգ՝ $category")
       val opts=listOf(tr("Նվազեցնել արագությունը և գնահատել իրավիճակը","Снизить скорость и оценить ситуацию","Slow down and assess the situation"),tr("Արագացնել՝ առաջինն անցնելու համար","Ускориться, чтобы проехать первым","Speed up to pass first"),tr("Անտեսել նշանները","Игнорировать знаки","Ignore road signs"))
       opts.forEachIndexed{i,s->Card(Modifier.fillMaxWidth().padding(vertical=4.dp).clickable{if(selected==null){selected=i;total++;if(i==0)correct++}},colors=CardDefaults.cardColors(containerColor=if(selected==i)Color(0xFFDCEFE8) else Color.White)){Text(listOf("A. ","B. ","C. ")[i]+s,Modifier.padding(15.dp))}}
       if(selected!=null){Text(if(selected==0)tr("Ճիշտ է։","Верно!","Correct!") else tr("Սխալ պատասխան։","Неверно.","Incorrect."),fontWeight=FontWeight.Bold,color=if(selected==0)Color(0xFF087A55) else Color.Red);Text(tr("Միշտ հետևիր նշաններին, գծանշումներին և մյուս մասնակիցներին։","Всегда учитывай знаки, разметку и других участников.","Always observe signs, markings and other road users."));Button(onClick={selected=null}){Text(tr("Հաջորդ հարցը","Следующий вопрос","Next question"))}}
       Text(tr("Սա ուսումնական օրինակ է, ոչ պաշտոնական քննական հարց։","Это учебный пример, не официальный экзаменационный вопрос.","This is a learning example, not an official exam question."),fontSize=11.sp,color=Color.Gray)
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
@Composable private fun Intersection(){
 Canvas(Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFE5F0E7),RoundedCornerShape(16.dp))){
  val road=Color(0xFF555B63)
  drawRect(road,Offset(size.width*.38f,0f),Size(size.width*.24f,size.height))
  drawRect(road,Offset(0f,size.height*.38f),Size(size.width,size.height*.24f))
  for(i in 0..5){val p=i*size.height/6f;drawLine(Color.White,Offset(size.width*.5f,p),Offset(size.width*.5f,p+14),4f);val x=i*size.width/6f;drawLine(Color.White,Offset(x,size.height*.5f),Offset(x+14,size.height*.5f),4f)}
  drawCircle(Color(0xFF1976D2),13f,Offset(size.width*.5f,size.height*.18f));drawCircle(Color(0xFFE53935),13f,Offset(size.width*.18f,size.height*.5f))
 }
}

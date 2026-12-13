package com.armdrive.ai

import android.content.Context
import android.provider.Settings
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val AUTH_PREFS = "arm_drive_auth_v1"

private fun deviceFingerprint(context: Context): String = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
private fun hashPassword(password: String, salt: ByteArray): String {
    val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
    val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    spec.clearPassword()
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}
private fun validLocalLicense(code: String): Boolean {
    val clean = code.uppercase().replace("-", "")
    if (!clean.matches(Regex("ARMDRIVE[A-Z0-9]{10}"))) return false
    val body = clean.drop(8).dropLast(2)
    val check = clean.takeLast(2)
    val sum = body.fold(0L) { a, c -> a + c.code } % 1296
    val expected = sum.toString(36).uppercase().padStart(2, '0')
    return check == expected
}

@Composable
fun LoginScreen(onAuthenticated: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE) }
    var register by remember { mutableStateOf(prefs.getBoolean("registered", false).not()) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var help by remember { mutableStateOf(false) }
    val boundDevice = prefs.getString("device", null)
    val currentDevice = remember { deviceFingerprint(context) }

    LaunchedEffect(Unit) {
        if (prefs.getBoolean("registered", false) && !prefs.getBoolean("loggedOut", false) && prefs.getString("device", null) == currentDevice) onAuthenticated()
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF102A43)), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ARM DRIVE AI", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = 2.sp)
                Text("Քո ճանապարհը դեպի վստահ վարում", fontSize = 13.sp, color = Color(0xFFBBD3E3))
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (register) "Ստեղծել հաշիվ" else "Բարի վերադարձ", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF102A43))
                Text(if (register) "Գրանցվիր և սկսիր ուսուցումը" else "Մուտք գործիր քո հաշիվ", fontSize = 13.sp, color = Color(0xFF668095))
                if (boundDevice != null && boundDevice != currentDevice) {
                    Text("Այս հաշիվը կապված է այլ սարքի հետ։ Սարքի փոփոխությունը և գաղտնաբառի վերականգնումը հասանելի են միայն ադմինիստրատորի հաստատմամբ։", color = Color(0xFFB3261E))
                }
                if (register) {
                    OutlinedTextField(name, { name = it }, label = { Text("Անուն, ազգանուն") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Էլ․ փոստ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(license, { license = it.uppercase() }, label = { Text("Ադմինի տրամադրած լիցենզային կոդ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                } else {
                    OutlinedTextField(email, { email = it }, label = { Text("Էլ․ փոստ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                OutlinedTextField(password, { password = it }, label = { Text("Գաղտնաբառ") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (error.isNotBlank()) Text(error, color = Color(0xFFB3261E), fontSize = 13.sp)
                Button(onClick = {
                    error = ""
                    if (register) {
                        if (name.isBlank() || !email.contains("@") || password.length < 8 || !validLocalLicense(license)) {
                            error = "Լրացրու բոլոր դաշտերը, ընտրիր առնվազն 8 նիշ գաղտնաբառ և մուտքագրիր վավեր ձևաչափով լիցենզային կոդ։"
                        } else if (prefs.getBoolean("registered", false)) {
                            error = "Այս սարքում արդեն կա գրանցված հաշիվ։"
                        } else {
                            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                            prefs.edit().putBoolean("registered", true).putString("name", name.trim()).putString("email", email.trim().lowercase())
                                .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP)).putString("password", hashPassword(password, salt))
                                .putString("device", currentDevice).putString("license", license.uppercase()).putBoolean("loggedOut", false).apply()
                            onAuthenticated()
                        }
                    } else {
                        val savedEmail = prefs.getString("email", null)
                        val saltString = prefs.getString("salt", null)
                        val salt = saltString?.let { Base64.decode(it, Base64.NO_WRAP) }
                        val stored = prefs.getString("password", null)
                        when {
                            boundDevice != null && boundDevice != currentDevice -> error = "Հաշիվը կապված է այլ սարքի հետ։ Դիմիր ադմինիստրատորին։"
                            savedEmail != email.trim().lowercase() || salt == null || stored != hashPassword(password, salt) -> error = "Սխալ էլ․ փոստ կամ գաղտնաբառ։"
                            else -> { prefs.edit().putBoolean("loggedOut", false).apply(); onAuthenticated() }
                        }
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = !(boundDevice != null && boundDevice != currentDevice)) {
                    Text(if (register) "ԳՐԱՆՑՎԵԼ" else "ՄՈՒՏՔ")
                }
                TextButton(onClick = { register = !register; error = "" }) { Text(if (register) "Արդեն ունե՞ս հաշիվ․ Մուտք" else "Նոր օգտատե՞ր ես․ Գրանցում") }
                TextButton(onClick = { help = !help }) { Text("Գաղտնաբառի / սարքի վերականգնում") }
                if (help) Text("Վերականգնումը կատարվում է միայն ARM DRIVE AI-ի ադմինիստրատորի միջոցով։ Այս տարբերակում սերվերային ադմին վահանակը դեռ միացված չէ։", fontSize = 12.sp, color = Color.Gray)
                Text("Մեկ հաշիվ՝ մեկ սարք։ Ավտոմատ ելք չի կատարվում․ դուրս գալը կլինի օգտատիրոջ «ԵԼՔ» կոճակով։", fontSize = 11.sp, color = Color.Gray)
                Text("Նշում․ լիցենզիայի և սարքի կապը ներկայումս տեղային MVP ստուգում է, ոչ սերվերային լիցենզավորում։", fontSize = 11.sp, color = Color(0xFF9A5B00))
            }
            }
        }
    }
}
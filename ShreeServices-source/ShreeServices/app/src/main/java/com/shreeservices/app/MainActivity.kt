package com.shreeservices.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@dagger.hilt.android.HiltAndroidApp class ShreeApp: android.app.Application()
@AndroidEntryPoint class MainActivity: ComponentActivity() {
    @Inject lateinit var dao: ShreeDao
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ShreeUi(dao) } }
}
private val tabs = listOf("Auto SMS", "WhatsApp", "SOS", "DND", "Profile")
private val icons = listOf(Icons.Default.Sms, Icons.Default.Chat, Icons.Default.Warning, Icons.Default.DoNotDisturb, Icons.Default.Person)
@Composable fun ShreeUi(dao: ShreeDao) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by ctx.store.data.collectAsState(initial = emptyPreferences())
    var tab by remember { mutableIntStateOf(0) }
    var disclosure by remember { mutableStateOf(false) }
    val accepted = prefs[Keys.accepted] ?: false
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme(primary=Color(0xFF80DEEA), secondary=Color(0xFFFFB74D)) else lightColorScheme(primary=Color(0xFF006E85), secondary=Color(0xFFE57C19))) {
        if (!accepted) {
            var checked by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement=Arrangement.Center) {
                Text("Welcome to Shree Services", style=MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                Text("Auto-replies and emergency alerts use your phone number, call metadata and SMS permission. Registration data is sent to the configured administrator only after you submit it. WhatsApp and accessibility features are optional and can be disabled in system settings.")
                Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(checked, {checked=it}); Text("I accept the Privacy Policy and Terms") }
                TextButton(onClick={ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/privacy")))}) { Text("Privacy Policy (replace URL before release)") }
                Button(enabled=checked, onClick={scope.launch { ctx.store.edit { it[Keys.accepted]=true } }}) { Text("Continue") }
            }
        } else {
            Scaffold(bottomBar={ NavigationBar { tabs.forEachIndexed { index, title -> NavigationBarItem(selected=tab==index, onClick={tab=index}, icon={ Icon(icons[index], contentDescription=title) }, label={Text(title)}) } } }) { pad ->
                Column(Modifier.fillMaxSize().padding(pad)) {
                    Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF007C91), Color(0xFF5A42B8)))).padding(22.dp)) {
                        Column { Text("Shree Services", color=Color.White, style=MaterialTheme.typography.headlineMedium); Text("Automatically reply when you are busy", color=Color.White) }
                    }
                    AnimatedContent(tab, label="tabs") { current ->
                        LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
                            when(current) {
                                0 -> item { ChannelScreen("sms", prefs, dao) }
                                1 -> item { ChannelScreen("wa", prefs, dao) }
                                2 -> item { SosScreen(dao, prefs) }
                                3 -> item { DndScreen(dao, prefs) }
                                else -> item { ProfileScreen(prefs) }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun Panel(content: @Composable ColumnScope.()->Unit) { ElevatedCard(shape=RoundedCornerShape(22.dp), modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(10.dp), content=content) } }
@Composable private fun SettingSwitch(label:String, key: Preferences.Key<Boolean>, prefs:Preferences) {
    val ctx=LocalContext.current; val scope= rememberCoroutineScope()
    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
        Text(label, modifier=Modifier.weight(1f)); Switch(prefs[key] ?: false, onCheckedChange={ v -> scope.launch { ctx.store.edit { it[key]=v } } })
    }
}
@Composable private fun Editor(label:String, key:Preferences.Key<String>, prefs:Preferences) {
    val ctx=LocalContext.current; val scope= rememberCoroutineScope()
    var text by remember(prefs[key]) { mutableStateOf(prefs[key] ?: "") }
    Text(label, style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(value=text, onValueChange={text=it}, modifier=Modifier.fillMaxWidth(), minLines=3, label={Text("Message")})
    Button(onClick={scope.launch { ctx.store.edit { it[key]=text } }}) { Icon(Icons.Default.Save,null); Spacer(Modifier.width(8.dp)); Text("Save") }
}
@Composable private fun ChannelScreen(channel:String, prefs:Preferences, dao:ShreeDao) {
    val ctx=LocalContext.current; val scope=rememberCoroutineScope()
    val sms=channel=="sms"
    val on=if(sms) Keys.smsOn else Keys.waOn
    val freq=if(sms) Keys.smsFrequency else Keys.waFrequency
    var showFreq by remember { mutableStateOf(false) }
    Panel {
        Text(if(sms) "Automatic SMS" else "WhatsApp Replies", style=MaterialTheme.typography.titleLarge)
        SettingSwitch("Enable ${if(sms) "Auto SMS" else "WhatsApp"}", on, prefs)
        if (!sms) SettingSwitch("Use WhatsApp Business", Keys.waBusiness, prefs)
        Text("Call triggers")
        listOf(Triple("Incoming", if(sms) Keys.smsIncoming else Keys.waIncoming, "incoming"),Triple("Outgoing",if(sms) Keys.smsOutgoing else Keys.waOutgoing,"outgoing"),Triple("Missed",if(sms) Keys.smsMissed else Keys.waMissed,"missed")).forEach { (label,key,_) -> SettingSwitch(label,key,prefs) }
        OutlinedButton(onClick={showFreq=true}) { Text("Frequency: ${prefs[freq] ?: "Once Daily"}") }
    }
    Panel { Editor("Reply message", if(sms) Keys.smsText else Keys.waText, prefs) }
    Panel {
        SettingSwitch("Unknown numbers only (requires contact matching)", if(sms) Keys.smsUnknown else Keys.waUnknown, prefs)
        SettingSwitch("Ask before sending", if(sms) Keys.smsAsk else Keys.waAsk, prefs)
        Text("Free demo: maximum 5 attempted replies per channel per day")
        LinearProgressIndicator(progress={0f}, modifier=Modifier.fillMaxWidth())
        Text("Actual usage is enforced by the local reply engine")
    }
    Panel { NumberManager("${channel}_blocked", dao, "Excluded numbers") }
    if (!sms) Panel {
        Text("WhatsApp requires user interaction. Automatic background UI clicking and WhatsApp Web bot sending are not included.")
        OutlinedButton(onClick={ctx.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))}) { Text("Accessibility settings") }
        Text("Accessibility access is optional and currently does not automate sending.")
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { /* Persist URIs only when implementing attachment delivery. */ }
        OutlinedButton(onClick={picker.launch(arrayOf("image/*","application/pdf","application/*"))}) { Text("Select attachments (preview only)") }
    }
    if(showFreq) AlertDialog(onDismissRequest={showFreq=false}, title={Text("Reply frequency")}, text={Column { listOf("Every Call","Once Daily","Twice Daily","Once Weekly","Once Monthly","Only Once Ever").forEach { option -> TextButton(onClick={scope.launch { ctx.store.edit { it[freq]=option }; showFreq=false }}) { Text(option) } } }}, confirmButton={})
}
@Composable private fun NumberManager(kind:String, dao:ShreeDao, title:String) {
    val scope=rememberCoroutineScope()
    val numbers by dao.numbers(kind).collectAsState(initial=emptyList())
    var number by remember { mutableStateOf("") }
    Text(title, style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(number, {number=it}, label={Text("Phone number")}, keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone), modifier=Modifier.fillMaxWidth())
    Button(enabled=number.matches(Regex("\\+?[0-9]{8,15}")), onClick={scope.launch { dao.add(NumberRecord(kind,number)); number="" }}) { Text("Add number") }
    numbers.forEach { item -> Row(verticalAlignment=Alignment.CenterVertically) { Text(item.number, Modifier.weight(1f)); IconButton(onClick={scope.launch { dao.remove(kind,item.number) }}) { Icon(Icons.Default.Delete,"Remove") } } }
}
@Composable private fun SosScreen(dao:ShreeDao, prefs:Preferences) {
    val ctx=LocalContext.current
    Panel { Text("Emergency SOS", style=MaterialTheme.typography.titleLarge); Text("SOS dispatch is disabled until a verified, location-aware send flow with a 3-second hold is implemented. No message will be sent from this screen."); Editor("Emergency template",Keys.sosText,prefs) }
    Panel { NumberManager("sos",dao,"Emergency contacts") }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { /* Resolve selected phone URI in a future verified flow. */ }
    OutlinedButton(onClick={picker.launch(null)}) { Text("Pick a contact") }
    Button(onClick={}, enabled=false, modifier=Modifier.fillMaxWidth().height(72.dp)) { Text("SOS — NOT YET AVAILABLE") }
}
@Composable private fun DndScreen(dao:ShreeDao, prefs:Preferences) {
    Panel { Text("Do Not Disturb", style=MaterialTheme.typography.titleLarge); SettingSwitch("DND preference", Keys.dndOn,prefs); Text("Blocking requires the Android call-screening/default SMS role. This version does not block calls or SMS.") }
    Panel { NumberManager("dnd",dao,"Blocklist") }
}
@Composable private fun ProfileScreen(prefs:Preferences) {
    val ctx=LocalContext.current; val scope=rememberCoroutineScope()
    val fields=listOf("Full Name" to Keys.name,"Mobile" to Keys.mobile,"City" to Keys.city,"State" to Keys.state,"DOB (YYYY-MM-DD)" to Keys.dob)
    val values=remember(prefs) { fields.map { prefs[it.second] ?: "" }.toMutableStateList() }
    Panel {
        Text("Registration", style=MaterialTheme.typography.titleLarge)
        fields.forEachIndexed { index, field -> OutlinedTextField(values[index],{values[index]=it},label={Text(field.first)},modifier=Modifier.fillMaxWidth()) }
        Button(onClick={scope.launch { ctx.store.edit { p -> fields.forEachIndexed { i, pair -> p[pair.second]=values[i] } } }}) { Text("Save profile locally") }
        Text("Admin sync and Google Sign-In are not enabled in this starter build.")
    }
    Panel {
        Text("Device code",style=MaterialTheme.typography.titleMedium)
        Text(DeviceCode.get(ctx))
        Text("Premium activation must be verified by a secure server. Client-side embedded HMAC secrets are not secure.")
        val share="Hello Shree Services, I request premium. Name: ${prefs[Keys.name] ?: ""}, Mobile: ${prefs[Keys.mobile] ?: ""}, Device: ${DeviceCode.get(ctx)}"
        OutlinedButton(onClick={ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://api.whatsapp.com/send?phone=919011996681&text=${Uri.encode(share)}")))}) { Text("Request premium on WhatsApp") }
    }
}

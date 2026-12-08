package com.assistant.local

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import java.net.HttpURLConnection

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val prefs = getSharedPreferences("assistant", MODE_PRIVATE)
  setContent {
   MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
    var input by remember { mutableStateOf("") }
    var key by remember { mutableStateOf(prefs.getString("key", "") ?: "") }
    var settings by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<Pair<String,String>>() }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize()) {
     Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(12.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
       TextButton(onClick = { settings = true }) { Text("Settings") }
       Text("Assistant", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
       TextButton(enabled = !busy, onClick = { messages.clear() }) { Text("New chat") }
      }
      if (messages.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("How can I help you?", style = MaterialTheme.typography.headlineSmall) }
      else LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
       items(messages) { (role, content) ->
        if (role == "user") Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) { Text(content, Modifier.padding(12.dp)) } }
        else Text(content, Modifier.padding(8.dp))
       }
      }
      if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
      Row(verticalAlignment = Alignment.CenterVertically) {
       OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Message Assistant") }, maxLines = 5)
       TextButton(enabled = input.isNotBlank() && !busy, onClick = {
        val text = input.trim(); input = ""; messages.add("user" to text); busy = true
        val snapshot = messages.toList()
        scope.launch {
         val answer = try { withContext(Dispatchers.IO) { ask(snapshot, key) } } catch (e: Exception) { "Local server unavailable: " + (e.message ?: "Unknown error") }
         messages.add("assistant" to answer); busy = false
        }
       }) { Text("Send") }
      }
      Text("Local Termux server • prototype", style = MaterialTheme.typography.labelSmall)
     }
    }
    if (settings) AlertDialog(onDismissRequest = { settings = false }, title = { Text("Settings") }, text = {
     Column { Text("Connect to the local llama-server on port 8080."); OutlinedTextField(key, { key = it }, label = { Text("API key") }, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) }
    }, confirmButton = { TextButton(onClick = { prefs.edit().putString("key", key).apply(); settings = false }) { Text("Save") } })
   }
  }
 }
 private fun ask(messages: List<Pair<String,String>>, key: String): String {
  val conn = URL("http://127.0.0.1:8080/v1/chat/completions").openConnection() as HttpURLConnection
  try {
   conn.requestMethod = "POST"; conn.connectTimeout = 10000; conn.readTimeout = 180000; conn.doOutput = true
   conn.setRequestProperty("Content-Type", "application/json")
   conn.setRequestProperty("Authorization", "Bearer " + key)
   val arr = JSONArray().put(JSONObject().put("role","system").put("content","You are Assistant. Reply in natural Roman Hinglish. Never claim unperformed actions."))
   messages.takeLast(6).forEach { (role, content) -> arr.put(JSONObject().put("role",role).put("content",content)) }
   val body = JSONObject().put("messages",arr).put("max_tokens",256).put("stream",false)
   conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
   if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
   return JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
  } finally { conn.disconnect() }
 }
}

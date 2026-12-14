package com.rakshak.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rakshak.RakshakApplication
import com.rakshak.data.EmergencyContact
import com.rakshak.monitoring.RakshakLog
import com.rakshak.ui.theme.AlertRed
import com.rakshak.ui.theme.IceCyan
import com.rakshak.ui.theme.CardLight
import com.rakshak.ui.theme.Ultraviolet
import com.rakshak.ui.theme.MidnightPlum
import com.rakshak.ui.theme.HotMagenta
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@Composable
fun ContactsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as RakshakApplication
    val contacts by app.database.dao().contacts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EmergencyContact?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var pickedName by remember { mutableStateOf("") }
    var pickedNumber by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data
        if (uri == null) {
            notice = "The selected contact could not be read. Type the number to add it."
            return@rememberLauncherForActivityResult
        }
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) throw IllegalStateException("Phone contact result returned no row")
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                pickedName = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                pickedNumber = if (numberIndex >= 0) normalizePickedNumber(cursor.getString(numberIndex).orEmpty()) else ""
                editing = null
                showEditor = true
            } ?: throw IllegalStateException("Phone contact result URI could not be queried")
        }.onFailure { error ->
            RakshakLog.error("Rakshak/Contacts", "Phone contact picker result query failed", error)
            notice = "The selected contact could not be read. Type the number to add it."
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Ultraviolet)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column {
                Text(
                    "Emergency contacts",
                    style = MaterialTheme.typography.headlineMedium.copy(color = CardLight),
                )
                Text(
                    "Choose up to five people, in priority order.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = CardLight),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                        picker.launch(intent)
                    },
                    enabled = contacts.size < 5,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = HotMagenta,
                        contentColor = MidnightPlum,
                    ),
                ) { Text("Pick from contacts") }
            }
            item {
                OutlinedButton(
                    onClick = { pickedName = ""; pickedNumber = "+91"; editing = null; showEditor = true },
                    enabled = contacts.size < 5,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                ) { Text("Type a number") }
            }
            item {
                notice?.let {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(AlertRed, RoundedCornerShape(12.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(it, color = CardLight, modifier = Modifier.weight(1f))
                        IconButton(onClick = { notice = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = CardLight)
                        }
                    }
                }
            }

            items(5) { slot ->
                val contact = contacts.getOrNull(slot)
                if (contact == null) {
                    OutlinedButton(
                        onClick = {
                            pickedName = ""
                            pickedNumber = "+91"
                            editing = null
                            showEditor = true
                        },
                        enabled = contacts.size < 5,
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Ultraviolet.copy(alpha = 0.55f)),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            containerColor = IceCyan.copy(alpha = 0.16f),
                            contentColor = Ultraviolet,
                        ),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Add person ${slot + 1}")
                    }
                } else {
                    val index = slot
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(contacts) {
                                var delta = 0f
                                detectDragGestures(
                                    onDragEnd = {
                                        if (delta > 32f && index < contacts.lastIndex) moveContact(index, index + 1, contacts, scope, app)
                                        else if (delta < -32f && index > 0) moveContact(index, index - 1, contacts, scope, app)
                                        delta = 0f
                                    },
                                ) { change, drag ->
                                    delta += drag.y
                                    change.consume()
                                }
                            },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .background(IceCyan, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        contact.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge.copy(color = MidnightPlum),
                                    )
                                }
                                Spacer(Modifier.size(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.titleMedium.copy(color = MidnightPlum))
                                    Text(contact.number, style = MaterialTheme.typography.bodyMedium.copy(color = MidnightPlum))
                                }
                                Box(
                                    Modifier
                                        .background(Ultraviolet, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) { Text("${slot + 1}", style = MaterialTheme.typography.labelLarge.copy(color = CardLight)) }
                                Icon(
                                    Icons.Default.DragIndicator,
                                    contentDescription = "Drag to reorder",
                                    tint = Ultraviolet,
                                )
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (index > 0) moveContact(index, index - 1, contacts, scope, app) },
                                    enabled = index > 0,
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move up") }
                                IconButton(
                                    onClick = { if (index < contacts.lastIndex) moveContact(index, index + 1, contacts, scope, app) },
                                    enabled = index < contacts.lastIndex,
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move down") }
                                TextButton(onClick = { scope.launch { notice = trySendTest(context, contact) } }) {
                                    Text("Send test message")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { editing = contact; pickedName = contact.name; pickedNumber = contact.number; showEditor = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit contact")
                                }
                                IconButton(onClick = { scope.launch { app.database.dao().deleteContact(contact) } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete contact", tint = AlertRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showEditor) ContactEditor(
        initialName = pickedName,
        initialNumber = pickedNumber,
        onDismiss = { showEditor = false },
        onSave = { name, number ->
            scope.launch {
                val existing = editing
                val normalized = normalizePickedNumber(number)
                val duplicate = contacts.any { contact ->
                    contact.id != (existing?.id ?: -1L) &&
                        normalizePickedNumber(contact.number) == normalized
                }
                if (duplicate) {
                    notice = "This contact is already added."
                } else if (existing == null && contacts.size >= 5) {
                    notice = "Choose up to five emergency contacts."
                } else {
                    if (existing == null) app.database.dao().addContact(EmergencyContact(name = name, number = normalized, priority = contacts.size + 1))
                    else app.database.dao().updateContact(existing.copy(name = name, number = normalized))
                    notice = null
                    showEditor = false
                }
            }
        },
        enabled = contacts.size < 5 || editing != null,
    )
}

private fun moveContact(from: Int, to: Int, list: List<EmergencyContact>, scope: kotlinx.coroutines.CoroutineScope, app: RakshakApplication) {
    val reordered = list.toMutableList().apply { add(to, removeAt(from)) }
    scope.launch { reordered.forEachIndexed { index, c -> app.database.dao().updateContact(c.copy(priority = index + 1)) } }
}

private fun normalizePickedNumber(raw: String): String {
    val trimmed = raw.trim()
    val digits = trimmed.filter(Char::isDigit)
    if (digits.isEmpty()) return ""
    return if (trimmed.startsWith("+")) {
        "+$digits"
    } else if (digits.length == 10) {
        "+91$digits"
    } else {
        "+$digits"
    }
}

private suspend fun trySendTest(context: android.content.Context, contact: EmergencyContact): String {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return "Allow SMS permission in Settings to send a test message."
    return runCatching {
        val settings = (context.applicationContext as RakshakApplication).preferences.settings.first()
        com.rakshak.alerts.SimResolver.smsManager(context, settings.simSubscriptionId)
            .sendTextMessage(contact.number, null, "Rakshak test message. No emergency was detected.", null, null)
        "Test message sent to ${contact.name}."
    }.getOrElse { "Test alert could not start. Open Rakshak and try again." }
}

@Composable
private fun ContactEditor(initialName: String, initialNumber: String, enabled: Boolean, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var number by remember { mutableStateOf(initialNumber.ifBlank { "+91" }) }
    val valid = Regex("^\\+[1-9]\\d{7,14}$").matches(number)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add contact") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
            OutlinedTextField(number, { number = it }, label = { Text("Phone number") }, supportingText = { Text("Use international format, for example +91 9876543210.") }, singleLine = true, isError = number.isNotBlank() && !valid)
            if (number.isNotBlank() && !valid) Text("Enter a valid international number.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { if (name.isNotBlank() && valid && enabled) onSave(name.trim(), number.filter { it == '+' || it.isDigit() }) }, enabled = name.isNotBlank() && valid && enabled) { Text("Add contact") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

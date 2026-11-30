package com.example.ui.apps

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ContactItem
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

// --- CONTACTS APP ---
@Composable
fun ContactsApp(viewModel: ProEduViewModel) {
    val contactsUi by viewModel.contactsState.collectAsStateWithLifecycle()
    val contacts = (contactsUi as? UiState.Success)?.data
        ?.sortedWith(compareByDescending<ContactItem> { it.favorite }.thenBy { it.name.lowercase() })
        .orEmpty()

    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<ContactItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var detailContact by remember { mutableStateOf<ContactItem?>(null) }

    val filtered = remember(contacts, search, favoritesOnly) {
        contacts.filter { c ->
            (!favoritesOnly || c.favorite) &&
                (search.isBlank() || c.name.contains(search, true) || c.phone.contains(search, true) || c.email.contains(search, true))
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("contacts_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Contact")
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Contacts (${contacts.size})", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search name, phone, or email...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("contacts_search_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !favoritesOnly, onClick = { favoritesOnly = false }, label = { Text("All") })
                FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = true }, label = { Text("Favorites") })
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No contacts yet. Tap + to add a contact.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { detailContact = contact }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = contact.name.firstOrNull()?.uppercase() ?: "?",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                        Text(contact.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { viewModel.toggleContactFavorite(contact.id, !contact.favorite) }) {
                                        Icon(
                                            imageVector = if (contact.favorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Favorite",
                                            tint = if (contact.favorite) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { editingContact = contact }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingContact != null) {
        ContactEditorDialog(
            initial = editingContact,
            onSave = { name, phone, email, company, fav, notes ->
                viewModel.saveContact(editingContact?.id, name, phone, email, company, fav, notes)
                showCreateDialog = false
                editingContact = null
            },
            onDismiss = {
                showCreateDialog = false
                editingContact = null
            }
        )
    }

    detailContact?.let { c ->
        AlertDialog(
            onDismissRequest = { detailContact = null },
            title = { Text(c.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Phone: ${c.phone}")
                    if (c.email.isNotBlank()) Text("Email: ${c.email}")
                    if (c.company.isNotBlank()) Text("Company: ${c.company}")
                    if (c.notes.isNotBlank()) Text("Notes: ${c.notes}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.logCall(c.name, c.phone)
                    viewModel.showFeedback("Logged call to ${c.name}")
                    detailContact = null
                }) { Text("Log Dial") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.deleteContact(c.id)
                    detailContact = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

@Composable
private fun ContactEditorDialog(
    initial: ContactItem?,
    onSave: (String, String, String, String, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var company by remember { mutableStateOf(initial?.company.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Contact" else "Edit Contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, maxLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onSave(name, phone, email, company, initial?.favorite ?: false, notes)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// --- PHONE APP ---
@Composable
fun PhoneApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    val contactsUi by viewModel.contactsState.collectAsStateWithLifecycle()
    val callLogsUi by viewModel.callLogsState.collectAsStateWithLifecycle()
    val contacts = (contactsUi as? UiState.Success)?.data.orEmpty()
    val callLogs = (callLogsUi as? UiState.Success)?.data
        ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
        .orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var dialInput by remember { mutableStateOf("") }

    fun placeDial(number: String, name: String = number) {
        if (number.isBlank()) return
        viewModel.logCall(name, number)
        viewModel.showFeedback("Logged call to $name • Opening Android dialer if available")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Keypad") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Recents") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Contacts") })
        }

        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.phone_limitation_notice),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dialInput.ifEmpty { "Enter number" },
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                            color = if (dialInput.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).testTag("phone_dial_display")
                        )
                        if (dialInput.isNotEmpty()) {
                            IconButton(onClick = { dialInput = dialInput.dropLast(1) }) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                            }
                        }
                    }

                    val padRows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("*", "0", "#")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        padRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { digit ->
                                    Surface(
                                        onClick = { dialInput += digit },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(68.dp).testTag("dial_key_$digit")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(digit, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { placeDial(dialInput) },
                        enabled = dialInput.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp).testTag("phone_call_button")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Dial Number")
                    }
                }
            }
            1 -> {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (callLogs.isEmpty()) {
                        item { Text("No call history logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(callLogs, key = { it.id }) { log ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().clickable { placeDial(log.phoneNumber, log.contactName) }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(log.contactName, style = MaterialTheme.typography.titleMedium)
                                        Text("${log.direction} • ${log.phoneNumber}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(Icons.Default.Call, contentDescription = "Redial", tint = EmeraldSignal)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(contacts, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { placeDial(c.phone, c.name) }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                                    Text(c.phone, style = MaterialTheme.typography.bodyMedium)
                                }
                                Icon(Icons.Default.Call, contentDescription = "Call ${c.name}", tint = EmeraldSignal)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- MESSAGES APP ---
@Composable
fun MessagesApp(viewModel: ProEduViewModel) {
    val messagesUi by viewModel.messagesState.collectAsStateWithLifecycle()
    val smsMessages = (messagesUi as? UiState.Success)?.data
        ?.filter { it.channel == "SMS_SIM" }
        ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
        .orEmpty()

    var recipient by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Messages", style = MaterialTheme.typography.headlineMedium)

        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.sms_limitation_notice),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(10.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (smsMessages.isEmpty()) {
                item { Text("No conversations yet. Compose a message below.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(smsMessages, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("To: ${msg.recipientName}", style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(msg.body, style = MaterialTheme.typography.bodyLarge)
                            }
                            IconButton(onClick = { viewModel.deleteMessage(msg.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete message")
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = recipient,
            onValueChange = { recipient = it },
            label = { Text("Recipient Name or Number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("messages_recipient_input")
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                placeholder = { Text("Type message...") },
                modifier = Modifier.weight(1f).testTag("messages_body_input")
            )
            Button(
                onClick = {
                    if (recipient.isNotBlank() && body.isNotBlank()) {
                        viewModel.sendMessage(recipient, recipient, body, channel = "SMS_SIM")
                        body = ""
                    }
                },
                modifier = Modifier.height(52.dp).testTag("messages_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

package com.hisabkhata.app.ui.screens

import com.hisabkhata.app.BuildConfig

import android.Manifest
import androidx.compose.foundation.clickable
import android.net.Uri
import android.content.Intent
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hisabkhata.app.data.Category
import com.hisabkhata.app.data.Reminder
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.formatBanglaDate
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.Screen
import com.hisabkhata.app.ui.components.AppCard
import com.hisabkhata.app.ui.components.BanglaTextField
import com.hisabkhata.app.ui.components.ConfirmDialog
import com.hisabkhata.app.ui.components.DateField
import com.hisabkhata.app.ui.components.EmptyState
import com.hisabkhata.app.ui.components.SectionTitle
import com.hisabkhata.app.ui.components.SelectorField
import com.hisabkhata.app.ui.components.TopBar
import com.hisabkhata.app.ui.theme.ExpenseColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MoreScreen(vm: AppViewModel, state: AppState, navigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val csv = vm.buildCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("ফাইল খোলা যায়নি")
                }
                vm.showMessage("CSV ফাইল সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                vm.showMessage("CSV রপ্তানি ব্যর্থ: ${e.message}")
            }
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = vm.buildJsonBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("ফাইল খোলা যায়নি")
                }
                vm.showMessage("ব্যাকআপ সংরক্ষিত হয়েছে। ফাইলটি নিরাপদ জায়গায় রাখুন।")
            } catch (e: Exception) {
                vm.showMessage("ব্যাকআপ ব্যর্থ: ${e.message}")
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val bytes = withContext(Dispatchers.Default) { vm.buildPdf() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: throw IllegalStateException("ফাইল খোলা যায়নি")
                }
                vm.showMessage("PDF প্রতিবেদন সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                vm.showMessage("PDF তৈরি ব্যর্থ: ${e.message}")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: throw IllegalStateException("ফাইল খোলা যায়নি")
                }
                val result = vm.importJson(text)
                vm.showMessage(result)
            } catch (e: Exception) {
                vm.showMessage("ব্যাকআপ ফিরিয়ে আনা যায়নি: ${e.message}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Text(
                "আরও", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
        }
        item {
            AppCard {
                Column {
                    MenuRow(Icons.Filled.Notifications, "মনে করিয়ে দেওয়া",
                        "পরিশোধ ও পাওনা আদায়ের তারিখ মনে রাখুন") {
                        navigate(Screen.Reminders)
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.Category, "আয়-খরচের ধরন",
                        "নিজের মতো ধরন যোগ বা বদল করুন") {
                        navigate(Screen.Categories)
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.Settings, "সেটিংস",
                        "নাম, সংখ্যা, সপ্তাহের শুরু, পিন লক") {
                        navigate(Screen.Settings)
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.Info, "অ্যাপ সম্পর্কে",
                        "সংস্করণ, গোপনীয়তা ও লাইসেন্স") {
                        navigate(Screen.About)
                    }
                }
            }
        }
        item { SectionTitle("রপ্তানি ও ব্যাকআপ") }
        item {
            AppCard {
                Column {
                    MenuRow(Icons.Filled.TableChart, "CSV রপ্তানি",
                        "সব লেনদেন স্প্রেডশিট ফাইলে") {
                        csvLauncher.launch("hisabkhata-lenden.csv")
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.PictureAsPdf, "PDF প্রতিবেদন",
                        "বাংলা ফন্টসহ হিসাবের প্রতিবেদন") {
                        pdfLauncher.launch("hisabkhata-protibedon.pdf")
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.Backup, "ব্যাকআপ নিন (JSON)",
                        "সব হিসাব একটি ফাইলে সংরক্ষণ করুন") {
                        jsonLauncher.launch("hisabkhata-backup.json")
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                    MenuRow(Icons.Filled.Restore, "ব্যাকআপ ফিরিয়ে আনুন",
                        "আগের JSON ব্যাকআপ থেকে হিসাব ফেরত আনুন") {
                        importLauncher.launch(
                            arrayOf("application/json", "text/plain", "*/*")
                        )
                    }
                }
            }
        }
        item {
            Text(
                "আপনার সব হিসাব এই ফোনেই থাকে। কোনো অ্যাকাউন্ট লাগে না, " +
                    "ইন্টারনেট ছাড়াই অ্যাপ চলে, আর কোনো তথ্য বাইরে পাঠানো হয় না। " +
                    "ব্যাকআপ ফাইলটি নিজের দায়িত্বে নিরাপদ জায়গায় রাখুন — " +
                    "যার কাছে ফাইলটি থাকবে, সে আপনার হিসাব দেখতে পারবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        item { Spacer(Modifier.height(96.dp)) }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------- Settings ----------------

@Composable
fun SettingsScreen(vm: AppViewModel, state: AppState, onBack: () -> Unit, onAbout: () -> Unit = {}) {
    val settings = state.settings
    var name by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showClearPin by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar("সেটিংস", onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BanglaTextField(name, { name = it }, label = "আপনার নাম (মূলপাতায় দেখাবে)")
            Button(
                onClick = { vm.setUserName(name) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("নাম সংরক্ষণ করুন") }

            SectionTitle("থিম")
            Text(
                "হিসাবখাতা এখন সবসময় হালকা থিমে চলবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("বাংলা সংখ্যা", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "চালু থাকলে ৳১,৭০০, বন্ধ থাকলে ৳1,700 দেখাবে",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.banglaDigits,
                    onCheckedChange = { vm.setBanglaDigits(it) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("সপ্তাহ শনিবার থেকে শুরু", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "বন্ধ থাকলে সপ্তাহ সোমবার থেকে ধরা হবে",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.weekStartSaturday,
                    onCheckedChange = { vm.setWeekStartSaturday(it) }
                )
            }

            SectionTitle("পিন লক")
            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Lock, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (settings.pinEnabled) "পিন লক চালু আছে"
                                else "পিন লক বন্ধ আছে",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "অ্যাপ খুললে পিন চাইবে। এটি শুধু স্থানীয় সুবিধার লক — " +
                                    "ডেটাবেস এনক্রিপ্ট করা হয় না, তাই ফোনের নিজের লকও ব্যবহার করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPinDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (settings.pinEnabled) "পিন বদলান" else "পিন সেট করুন")
                        }
                        if (settings.pinEnabled) {
                            OutlinedButton(
                                onClick = { showClearPin = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("পিন বন্ধ করুন") }
                        }
                    }
                }
            }
            SectionTitle("অ্যাপ সম্পর্কে")
            MenuRow(Icons.Filled.Info, "অ্যাপ সম্পর্কে",
                "সংস্করণ, ডেভেলপার ও লাইসেন্স") { onAbout() }
            Spacer(Modifier.height(48.dp))
        }
    }

    if (showPinDialog) {
        PinSetDialog(
            onDismiss = { showPinDialog = false },
            onSet = { pin ->
                vm.setPin(pin)
                showPinDialog = false
            }
        )
    }
    if (showClearPin) {
        ConfirmDialog(
            title = "পিন বন্ধ করবেন?",
            message = "এরপর অ্যাপ খুলতে আর পিন লাগবে না।",
            confirmLabel = "হ্যাঁ, বন্ধ করুন",
            onConfirm = {
                vm.clearPin()
                showClearPin = false
            },
            onDismiss = { showClearPin = false }
        )
    }
}

@Composable
private fun PinSetDialog(onDismiss: () -> Unit, onSet: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পিন সেট করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8); error = null },
                    label = { Text("নতুন পিন (৪–৮ সংখ্যা)") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    visualTransformation = if (showPin) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) androidx.compose.material.icons.Icons.Filled.VisibilityOff
                                else androidx.compose.material.icons.Icons.Filled.Visibility,
                                contentDescription = if (showPin) "পিন লুকান" else "পিন দেখান"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it.filter { c -> c.isDigit() }.take(8); error = null },
                    label = { Text("আবার পিন লিখুন") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    visualTransformation = if (showPin) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = ExpenseColor,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    error = when {
                        pin.length < 4 -> "পিন অন্তত ৪ সংখ্যার হতে হবে"
                        pin != confirm -> "দুটি পিন মিলছে না"
                        else -> null
                    }
                    if (error == null) onSet(pin)
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("সেট করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

// ---------------- Categories ----------------

@Composable
fun CategoriesScreen(vm: AppViewModel, state: AppState, onBack: () -> Unit) {
    var kind by remember { mutableStateOf("EXPENSE") }
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    val categories = state.categories.filter { it.kind == kind }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        TopBar("আয়-খরচের ধরন", onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = kind == "EXPENSE", onClick = { kind = "EXPENSE" },
                label = { Text("খরচের ধরন") }
            )
            FilterChip(
                selected = kind == "INCOME", onClick = { kind = "INCOME" },
                label = { Text("আয়ের ধরন") }
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(categories, key = { it.id }) { category ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(
                            horizontal = 16.dp, vertical = 8.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            category.name,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { editing = category }) {
                            Icon(Icons.Filled.Edit, contentDescription = "সম্পাদনা")
                        }
                        IconButton(onClick = { deleting = category }) {
                            Icon(
                                Icons.Filled.Delete, contentDescription = "মুছে ফেলুন",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
        Button(
            onClick = { showAdd = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(52.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("নতুন ধরন যোগ করুন")
        }
    }

    if (showAdd) {
        QuickCreateDialog(
            title = if (kind == "INCOME") "নতুন আয়ের ধরন" else "নতুন খরচের ধরন",
            label = "ধরনের নাম",
            onDismiss = { showAdd = false },
            onCreate = { name ->
                vm.addCategory(name, kind)
                showAdd = false
            }
        )
    }
    editing?.let { category ->
        var name by remember(category.id) { mutableStateOf(category.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("ধরন সম্পাদনা") },
            text = {
                BanglaTextField(name, { name = it }, label = "ধরনের নাম")
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            vm.updateCategory(category.copy(name = name.trim()))
                            editing = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("সংরক্ষণ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("বাতিল") }
            }
        )
    }
    deleting?.let { category ->
        ConfirmDialog(
            title = "ধরন মুছে ফেলবেন?",
            message = "\"${category.name}\" মুছলে আগের লেনদেন থাকবে, " +
                "শুধু ধরনের নামটি আর দেখা যাবে না।",
            onConfirm = {
                vm.deleteCategory(category)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

// ---------------- Reminders ----------------

@Composable
fun RemindersScreen(
    vm: AppViewModel,
    state: AppState,
    navigate: (Screen) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.of("Asia/Dhaka")
    var deleting by remember { mutableStateOf<Reminder?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            vm.showMessage(
                "নোটিফিকেশনের অনুমতি না দিলে মনে করিয়ে দেওয়া দেখানো যাবে না। " +
                    "ফোনের সেটিংস থেকে অনুমতি দিতে পারেন।"
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        TopBar("মনে করিয়ে দেওয়া", onBack)
        Text(
            "পরিশোধের তারিখের আগে অ্যাপ আপনাকে মনে করিয়ে দেবে। " +
                "অ্যান্ড্রয়েডের ব্যাটারি সাশ্রয়ের কারণে নোটিফিকেশন কিছুটা দেরিতে আসতে পারে — " +
                "ঠিক ঘড়ি ধরে আসার নিশ্চয়তা দেওয়া যায় না।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        if (state.reminders.isEmpty()) {
            EmptyState(
                "এখনো কোনো মনে করিয়ে দেওয়া নেই।",
                "ধার ফেরত, বাকি পরিশোধ বা বিলের তারিখ মনে রাখতে যোগ করুন।",
                actionLabel = "যোগ করুন",
                onAction = { navigate(Screen.ReminderForm) }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(state.reminders, key = { it.id }) { reminder ->
                    val whenText = java.time.Instant
                        .ofEpochMilli(reminder.triggerAtMillis).atZone(zone)
                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"))
                    val overdue = !reminder.isDone &&
                        reminder.triggerAtMillis < System.currentTimeMillis()
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (overdue) ExpenseColor
                                else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    reminder.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val who = state.personName(reminder.personId)
                                    ?: state.shopName(reminder.shopId)
                                Text(
                                    listOfNotNull(
                                        whenText,
                                        who,
                                        if (reminder.advanceDays > 0)
                                            "${reminder.advanceDays} দিন আগে জানাবে"
                                        else null,
                                        if (reminder.isDone) "সম্পন্ন" else null,
                                        if (overdue) "সময় পেরিয়ে গেছে" else null,
                                        reminder.note.ifBlank { null }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overdue) ExpenseColor
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    vm.updateReminder(
                                        reminder.copy(isDone = !reminder.isDone)
                                    )
                                }
                            ) {
                                Text(if (reminder.isDone) "আবার চালু" else "সম্পন্ন")
                            }
                            IconButton(onClick = { deleting = reminder }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "মুছে ফেলুন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                navigate(Screen.ReminderForm)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(52.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("নতুন মনে করিয়ে দেওয়া")
        }
    }

    deleting?.let { reminder ->
        ConfirmDialog(
            title = "মুছে ফেলবেন?",
            message = "\"${reminder.title}\" আর মনে করিয়ে দেওয়া হবে না।",
            onConfirm = {
                vm.deleteReminder(reminder)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
fun ReminderFormScreen(
    vm: AppViewModel,
    state: AppState,
    onBack: () -> Unit
) {
    val bangla = state.settings.banglaDigits
    val zone = ZoneId.of("Asia/Dhaka")
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now(zone).plusDays(1)) }
    var timeText by remember { mutableStateOf("10:00") }
    var advanceDays by remember { mutableStateOf(1) }
    var personId by remember { mutableStateOf<Long?>(null) }
    var shopId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar("নতুন মনে করিয়ে দেওয়া", onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BanglaTextField(
                title, { title = it; error = null },
                label = "কী মনে করিয়ে দিতে হবে? (যেমন: রহিম ভাইকে ৳২,০০০ ফেরত)"
            )
            DateField("তারিখ", date, bangla, { if (it != null) date = it })
            BanglaTextField(
                timeText, { timeText = it },
                label = "সময় (২৪ ঘণ্টা, যেমন 10:00 বা 18:30)",
                keyboardType = KeyboardType.Number
            )
            Text("কত দিন আগে জানাবে?", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "সেদিনই", 1 to "১ দিন আগে", 3 to "৩ দিন আগে", 7 to "৭ দিন আগে")
                    .forEach { (days, label) ->
                        FilterChip(
                            selected = advanceDays == days,
                            onClick = { advanceDays = days },
                            label = { Text(label) }
                        )
                    }
            }
            if (state.persons.isNotEmpty()) {
                SelectorField(
                    label = "ব্যক্তি (ঐচ্ছিক)",
                    options = state.persons,
                    selected = state.persons.firstOrNull { it.id == personId },
                    optionLabel = { it.name },
                    onSelect = { personId = it.id; shopId = null }
                )
            }
            if (state.shops.isNotEmpty()) {
                SelectorField(
                    label = "দোকান (ঐচ্ছিক)",
                    options = state.shops,
                    selected = state.shops.firstOrNull { it.id == shopId },
                    optionLabel = { it.name },
                    onSelect = { shopId = it.id; personId = null }
                )
            }
            BanglaTextField(note, { note = it }, label = "নোট (ঐচ্ছিক)", singleLine = false)
            if (error != null) {
                Text(error!!, color = ExpenseColor, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    val time = runCatching {
                        val parts = Money.toEnglishDigits(timeText).split(":")
                        LocalTime.of(parts[0].trim().toInt(), parts[1].trim().toInt())
                    }.getOrNull()
                    error = when {
                        title.isBlank() -> "কী মনে করিয়ে দিতে হবে, তা লিখুন"
                        time == null -> "সময় ঠিকমতো লিখুন (যেমন 10:00)"
                        else -> null
                    }
                    if (error == null && time != null) {
                        val trigger = date.atTime(time).atZone(zone)
                            .toInstant().toEpochMilli()
                        vm.addReminder(
                            Reminder(
                                title = title.trim(),
                                note = note.trim(),
                                triggerAtMillis = trigger,
                                advanceDays = advanceDays,
                                personId = personId,
                                shopId = shopId
                            )
                        ) { onBack() }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("সংরক্ষণ করুন") }
            Text(
                "তারিখ: ${formatBanglaDate(date, bangla)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(48.dp))
        }
    }
}

// ---------------- About ----------------

@Composable
fun AboutScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val developerName = "Shohan Khan"
    val developerEmail = "helloiamshohan@gmail.com"

    fun openEmail() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$developerEmail")
            putExtra(Intent.EXTRA_SUBJECT, "হিসাবখাতা অ্যাপ সম্পর্কে")
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            vm.showMessage(
                "ইমেইল অ্যাপ পাওয়া যায়নি। অনুগ্রহ করে $developerEmail ঠিকানায় ইমেইল করুন।"
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar("অ্যাপ সম্পর্কে", onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Description, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                "হিসাবখাতা (HisabKhata)",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "সংস্করণ ${BuildConfig.VERSION_NAME} • ওপেন সোর্স (MIT লাইসেন্স)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "দোকানের বাকি, ব্যক্তিগত ধার-পাওনা, প্রতিদিনের আয়-খরচ, " +
                    "মনে করিয়ে দেওয়া আর হিসাবের প্রতিবেদন — সব এক জায়গায়, পুরোপুরি বাংলায়।",
                style = MaterialTheme.typography.bodyLarge
            )

            SectionTitle("ডেভেলপার")
            AppCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Developed by $developerName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Developed with care by $developerName.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "ডেভেলপার: $developerName",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        developerEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { openEmail() }
                            .padding(vertical = 8.dp)
                    )
                    Button(
                        onClick = { openEmail() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("ডেভেলপারের সঙ্গে যোগাযোগ") }
                }
            }

            SectionTitle("গোপনীয়তা")
            Text(
                "• কোনো অ্যাকাউন্ট বা নিবন্ধন লাগে না।\n" +
                    "• অ্যাপের ইন্টারনেট অনুমতিই নেই — সব হিসাব এই ফোনেই থাকে।\n" +
                    "• বিজ্ঞাপন বা তথ্য সংগ্রহের কোনো ব্যবস্থা নেই।\n" +
                    "• বিকাশ/নগদ/রকেট/ব্যাংক শুধু হিসাবের লেবেল; " +
                    "কোনো পেমেন্ট সেবার সঙ্গে সংযোগ নেই।\n" +
                    "• ব্যাকআপ ফাইল আপনি নিজে তৈরি ও সংরক্ষণ করেন।",
                style = MaterialTheme.typography.bodyMedium
            )
            SectionTitle("হিসাবের নিয়ম")
            Text(
                "• টাকার হিসাব পয়সায় (পূর্ণসংখ্যায়) রাখা হয়, তাই ভগ্নাংশের ভুল হয় না।\n" +
                    "• বাকি, পাওনা ও দেনা প্রতিটি লেনদেন থেকে গণনা করা হয় — " +
                    "আগের ইতিহাস মুছে ফেলা হয় না।\n" +
                    "• বাকি পরিশোধ আবার খরচে ধরা হয় না; ধার ফেরত পাওয়া আয় নয়।\n" +
                    "• বাকির চেয়ে বেশি দিলে অতিরিক্ত টাকা জমা হিসেবে দেখা যায়।",
                style = MaterialTheme.typography.bodyMedium
            )
            SectionTitle("লাইসেন্স")
            Text(
                "এই অ্যাপ MIT লাইসেন্সে প্রকাশিত ওপেন সোর্স সফটওয়্যার। " +
                    "আপনি শর্ত মেনে এটি ব্যবহার, অনুলিপি, পরিবর্তন ও বিতরণ করতে পারবেন। " +
                    "Hind Siliguri ফন্ট SIL Open Font License 1.1-এর অধীনে ব্যবহৃত। " +
                    "AndroidX, Jetpack Compose ও Room লাইব্রেরি Apache License 2.0-এর অধীনে।",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(48.dp))
        }
    }
}

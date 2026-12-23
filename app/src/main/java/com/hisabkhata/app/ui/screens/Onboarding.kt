package com.hisabkhata.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.ui.components.BanglaTextField
import com.hisabkhata.app.ui.theme.ExpenseColor

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private val PAGES = listOf(
    OnboardingPage(
        Icons.AutoMirrored.Filled.MenuBook,
        "আপনার সব হিসাব এক জায়গায়",
        "খাতা-কলমের হিসাব এখন ফোনেই। দোকানের বাকি, ধার-পাওনা আর " +
            "প্রতিদিনের আয়-খরচ — সব এক অ্যাপে, পুরোপুরি বাংলায়।"
    ),
    OnboardingPage(
        Icons.Filled.Storefront,
        "বাকি-পাওনার হিসাব রাখুন সহজে",
        "কোন দোকানে কত বাকি, কাকে কত ধার দিলেন, কার কাছে কত পাওনা — " +
            "আংশিক পরিশোধসহ সব হিসাব নিজে নিজেই মিলে যাবে।"
    ),
    OnboardingPage(
        Icons.AutoMirrored.Filled.TrendingUp,
        "আয়-ব্যয় দেখুন প্রতিদিন",
        "মাসে কোথায় কত খরচ হলো, আগের মাসের তুলনায় বাড়ল না কমল — " +
            "প্রতিবেদনে পরিষ্কার দেখতে পাবেন।"
    ),
    OnboardingPage(
        Icons.Filled.Notifications,
        "সময়মতো পরিশোধের কথা মনে রাখুন",
        "ধার ফেরত বা বাকি পরিশোধের তারিখের আগে অ্যাপ মনে করিয়ে দেবে। " +
            "সব তথ্য আপনার ফোনেই থাকে, ইন্টারনেট লাগে না।"
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val current = PAGES[page]
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onFinish) { Text("বাদ দিন") }
        }
        Spacer(Modifier.weight(1f))
        Icon(
            current.icon, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(88.dp)
        )
        Spacer(Modifier.height(28.dp))
        Text(
            current.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            current.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PAGES.indices.forEach { index ->
                Text(
                    if (index == page) "●" else "○",
                    color = if (index == page) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = {
                if (page < PAGES.lastIndex) page++ else onFinish()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (page < PAGES.lastIndex) "পরের" else "শুরু করুন")
        }
        if (page > 0) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { page-- },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("পেছনে") }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun LockScreen(onUnlock: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showPin by remember { mutableStateOf(true) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.Lock, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            "হিসাবখাতা",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "আপনার পিন দিন",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        androidx.compose.material3.OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8); error = null },
            label = { androidx.compose.material3.Text("পিন") },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            visualTransformation = if (showPin) VisualTransformation.None
                else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPin = !showPin }) {
                    Icon(
                        if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (showPin) "পিন লুকান" else "পিন দেখান"
                    )
                }
            },
            isError = error != null,
            supportingText = { if (error != null) androidx.compose.material3.Text(error!!) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (onUnlock(pin)) {
                    pin = ""
                } else {
                    error = "পিন মিলছে না, আবার চেষ্টা করুন"
                    pin = ""
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("খুলুন") }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, color = ExpenseColor, style = MaterialTheme.typography.bodySmall)
        }
    }
}

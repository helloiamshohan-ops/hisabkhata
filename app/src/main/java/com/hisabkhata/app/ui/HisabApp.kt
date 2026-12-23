package com.hisabkhata.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.ui.screens.AboutScreen
import com.hisabkhata.app.ui.screens.CategoriesScreen
import com.hisabkhata.app.ui.screens.DashboardScreen
import com.hisabkhata.app.ui.screens.KhataScreen
import com.hisabkhata.app.ui.screens.LockScreen
import com.hisabkhata.app.ui.screens.MoreScreen
import com.hisabkhata.app.ui.screens.OnboardingScreen
import com.hisabkhata.app.ui.screens.PersonDetailScreen
import com.hisabkhata.app.ui.screens.PersonFormScreen
import com.hisabkhata.app.ui.screens.PurchaseFormScreen
import com.hisabkhata.app.ui.screens.ReminderFormScreen
import com.hisabkhata.app.ui.screens.RemindersScreen
import com.hisabkhata.app.ui.screens.ReportsScreen
import com.hisabkhata.app.ui.screens.SettingsScreen
import com.hisabkhata.app.ui.screens.ShopDetailScreen
import com.hisabkhata.app.ui.screens.ShopFormScreen
import com.hisabkhata.app.ui.screens.TransactionsScreen
import com.hisabkhata.app.ui.screens.TxFormScreen
import com.hisabkhata.app.ui.theme.GradientLight
import com.hisabkhata.app.ui.theme.HisabKhataTheme

private fun tabIcon(tab: Tab): ImageVector = when (tab) {
    Tab.HOME -> Icons.Filled.Home
    Tab.KHATA -> Icons.AutoMirrored.Filled.MenuBook
    Tab.TRANSACTIONS -> Icons.AutoMirrored.Filled.List
    Tab.REPORTS -> Icons.Filled.Assessment
    Tab.MORE -> Icons.Filled.Menu
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisabApp(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    val message by vm.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    HisabKhataTheme(themeMode = state.settings.themeMode) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        GradientLight
                    )
                ),
            color = Color.Transparent
        ) {
            if (!state.loaded) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text(
                            "হিসাবখাতা খুলছে…",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
                return@Surface
            }

            var unlocked by remember { mutableStateOf(false) }
            if (state.settings.pinEnabled && !unlocked) {
                LockScreen { pin ->
                    val ok = vm.verifyPin(pin)
                    if (ok) unlocked = true
                    ok
                }
                return@Surface
            }

            val backStack = remember {
                mutableStateListOf<Screen>(
                    if (state.settings.onboardingDone) Screen.Main(Tab.HOME)
                    else Screen.Onboarding
                )
            }
            // If onboarding was already finished in a previous session, skip it.
            LaunchedEffect(state.settings.onboardingDone) {
                if (state.settings.onboardingDone &&
                    backStack.firstOrNull() is Screen.Onboarding &&
                    backStack.size == 1
                ) {
                    backStack[0] = Screen.Main(Tab.HOME)
                }
            }
            val current = backStack.last()
            fun navigate(screen: Screen) {
                if (screen is Screen.Main) {
                    backStack.clear()
                    backStack.add(screen)
                } else {
                    backStack.add(screen)
                }
            }
            fun back() {
                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
            }
            BackHandler(enabled = backStack.size > 1) { back() }

            var showQuickActions by remember { mutableStateOf(false) }
            val currentTab = (current as? Screen.Main)?.tab

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (current is Screen.Main) {
                        // Floating pill navigation: all 5 tabs stay reachable,
                        // with a raised circular + button overlapping the
                        // top-center of the pill (both remain tappable).
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Surface(
                                shape = RoundedCornerShape(32.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 20.dp)
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp
                                ) {
                                    Tab.values().forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentTab == tab,
                                            onClick = { navigate(Screen.Main(tab)) },
                                            icon = {
                                                Icon(
                                                    tabIcon(tab),
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                                indicatorColor = Color.Transparent
                                            )
                                        )
                                    }
                                }
                            }
                            FloatingActionButton(
                                onClick = { showQuickActions = true },
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.align(Alignment.TopCenter)
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "নতুন লেনদেন যোগ করুন"
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    // Cap content width on tablets / large screens.
                    val contentModifier = if (maxWidth > 720.dp) {
                        Modifier.widthIn(max = 720.dp).fillMaxSize()
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Box(modifier = contentModifier) {
                        when (val screen = current) {
                            is Screen.Onboarding -> OnboardingScreen {
                                vm.completeOnboarding()
                                navigate(Screen.Main(Tab.HOME))
                            }
                            is Screen.Main -> when (screen.tab) {
                                Tab.HOME -> DashboardScreen(vm, state, ::navigate)
                                Tab.KHATA -> KhataScreen(state, ::navigate)
                                Tab.TRANSACTIONS ->
                                    TransactionsScreen(vm, state, ::navigate)
                                Tab.REPORTS -> ReportsScreen(state)
                                Tab.MORE -> MoreScreen(vm, state, ::navigate)
                            }
                            is Screen.ShopDetail -> ShopDetailScreen(
                                vm, state, screen.shopId, ::navigate, ::back
                            )
                            is Screen.PersonDetail -> PersonDetailScreen(
                                vm, state, screen.personId, ::navigate, ::back
                            )
                            is Screen.ShopForm ->
                                ShopFormScreen(vm, state, screen, ::back)
                            is Screen.PersonForm ->
                                PersonFormScreen(vm, state, screen, ::back)
                            is Screen.TxForm ->
                                TxFormScreen(vm, state, screen, ::back)
                            is Screen.PurchaseForm ->
                                PurchaseFormScreen(vm, state, screen, ::back)
                            is Screen.Categories ->
                                CategoriesScreen(vm, state, ::back)
                            is Screen.Reminders ->
                                RemindersScreen(vm, state, ::navigate, ::back)
                            is Screen.ReminderForm ->
                                ReminderFormScreen(vm, state, ::back)
                            is Screen.Settings ->
                                SettingsScreen(vm, state, ::back) { navigate(Screen.About) }
                            is Screen.About -> AboutScreen(vm, ::back)
                        }
                    }
                }
            }

            if (showQuickActions) {
                val actions: List<Pair<String, Screen>> = listOf(
                    "নতুন খরচ" to Screen.TxForm(TxType.EXPENSE),
                    "নতুন আয়" to Screen.TxForm(TxType.INCOME),
                    "দোকানে বাকি (কেনাকাটা)" to Screen.PurchaseForm(),
                    "বাকি পরিশোধ" to Screen.TxForm(TxType.SHOP_PAYMENT),
                    "টাকা ধার দিলাম" to Screen.TxForm(TxType.LENT),
                    "টাকা ধার নিলাম" to Screen.TxForm(TxType.BORROWED),
                    "টাকা ফেরত পেলাম" to Screen.TxForm(TxType.LENT_RECOVERY),
                    "টাকা ফেরত দিলাম" to Screen.TxForm(TxType.BORROWED_REPAYMENT)
                )
                AlertDialog(
                    onDismissRequest = { showQuickActions = false },
                    title = { Text("নতুন লেনদেন") },
                    text = {
                        Column(
                            modifier = Modifier.heightIn(max = 440.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                        ) {
                            actions.forEach { (label, target) ->
                                androidx.compose.material3.OutlinedButton(
                                    onClick = {
                                        showQuickActions = false
                                        navigate(target)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showQuickActions = false }) {
                            Text("বাতিল")
                        }
                    }
                )
            }
        }
    }
}

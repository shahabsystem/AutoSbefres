package ir.hamed.autosferes

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF101116)
private val Panel = Color(0xFF1B1D26)
private val Panel2 = Color(0xFF242735)
private val Accent = Color(0xFFB49AFF)
private val Muted = Color(0xFF9A9DAB)
private val Good = Color(0xFF65D6A4)
private val Warn = Color(0xFFFFC46B)
private const val BANNER_URL = "https://raw.githubusercontent.com/shahabsystem/Timegoo/main/banner.html"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MsgBridgeApp() }
    }
}

private enum class Page { HOME, RULES, HISTORY, SCHEDULE, SETTINGS }

@Composable
private fun MsgBridgeApp() {
    var isEnglish by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(Page.HOME) }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("autosferes_settings", android.content.Context.MODE_PRIVATE) }
    var serviceEnabled by remember { mutableStateOf(preferences.getBoolean("sms_monitor_enabled", false)) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val smsGranted = grants[Manifest.permission.RECEIVE_SMS] == true || ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val notificationsGranted = Build.VERSION.SDK_INT < 33 || grants[Manifest.permission.POST_NOTIFICATIONS] == true || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (smsGranted) {
            preferences.edit().putBoolean("sms_monitor_enabled", true).apply()
            serviceEnabled = true
            runCatching { MonitorService.start(context) }.onFailure { permissionMessage = "راه‌اندازی سرویس ناموفق بود: ${it.message}" }
            if (!notificationsGranted) permissionMessage = "مجوز اعلان داده نشد؛ پایش پیامک فعال است اما اعلان‌ها ممکن است نمایش داده نشوند."
        } else {
            serviceEnabled = false
            preferences.edit().putBoolean("sms_monitor_enabled", false).apply()
            permissionMessage = "برای دریافت پیامک در پس‌زمینه، مجوز پیامک لازم است."
        }
    }
    var bannerEnabled by remember { mutableStateOf(preferences.getBoolean("banner_enabled", true)) }
    val database = remember { AutoSferesDatabase.get(context) }
    val history by database.activityLogDao().observeAll().collectAsState(initial = emptyList())
    val rules by database.forwardRuleDao().observeAll().collectAsState(initial = emptyList())
    val destinations by database.approvedDestinationDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg, surface = Panel, primary = Accent,
            onBackground = Color(0xFFF4F2FA), onSurface = Color(0xFFF4F2FA),
            secondary = Muted
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                Column {
                    if (bannerEnabled) AdPlaceholder(isEnglish)
                    NavigationBar(containerColor = Panel, contentColor = Accent) {
                        NavItem(Page.HOME, Icons.Default.Home, if (isEnglish) "Home" else "خانه", page) { page = it }
                        NavItem(Page.RULES, Icons.Default.FilterAlt, if (isEnglish) "Rules" else "قوانین", page) { page = it }
                        NavItem(Page.HISTORY, Icons.Default.History, if (isEnglish) "History" else "تاریخچه", page) { page = it }
                        NavItem(Page.SCHEDULE, Icons.Default.CalendarMonth, if (isEnglish) "Schedule" else "زمان‌بندی", page) { page = it }
                        NavItem(Page.SETTINGS, Icons.Default.Settings, if (isEnglish) "Settings" else "تنظیمات", page) { page = it }
                    }
                }
            }
        ) { padding ->
            when (page) {
                Page.HOME -> HomeScreen(isEnglish, serviceEnabled, permissionMessage, { newValue ->
                    if (newValue) {
                        val required = mutableListOf(Manifest.permission.RECEIVE_SMS)
                        if (Build.VERSION.SDK_INT >= 33) required.add(Manifest.permission.POST_NOTIFICATIONS)
                        val missing = required.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
                        if (missing.isEmpty()) {
                            preferences.edit().putBoolean("sms_monitor_enabled", true).apply()
                            serviceEnabled = true
                            runCatching { MonitorService.start(context) }.onFailure { permissionMessage = it.message }
                        } else permissionLauncher.launch(missing.toTypedArray())
                    } else {
                        preferences.edit().putBoolean("sms_monitor_enabled", false).apply()
                        serviceEnabled = false
                        MonitorService.stop(context)
                    }
                    scope.launch { database.activityLogDao().insert(ActivityLogEntity(
                        eventType = "SERVICE_STATE", title = if (newValue) "سرویس فعال شد" else "سرویس متوقف شد",
                        details = if (newValue) "فعال‌سازی توسط کاربر؛ دریافت پیامک با مجوز سیستم" else "توقف توسط کاربر", status = "INFO")) }
                }, padding)
                Page.RULES -> RulesScreen(
                    en = isEnglish,
                    rules = rules,
                    destinations = destinations,
                    onSaveRule = { rule ->
                        scope.launch {
                            database.forwardRuleDao().upsert(rule)
                            database.activityLogDao().insert(
                                ActivityLogEntity(
                                    eventType = "RULE_CHANGED",
                                    title = if (isEnglish) "Rule saved" else "قانون ذخیره شد",
                                    details = rule.name + " · " + rule.keyword,
                                    ruleName = rule.name,
                                    status = "INFO"
                                )
                            )
                        }
                    },
                    onDeleteRule = { rule ->
                        scope.launch {
                            database.forwardRuleDao().delete(rule.id)
                            database.activityLogDao().insert(
                                ActivityLogEntity(
                                    eventType = "RULE_DELETED",
                                    title = if (isEnglish) "Rule deleted" else "قانون حذف شد",
                                    details = rule.name,
                                    ruleName = rule.name,
                                    status = "INFO"
                                )
                            )
                        }
                    },
                    onSaveDestination = { destination ->
                        scope.launch {
                            database.approvedDestinationDao().upsert(destination)
                            database.activityLogDao().insert(
                                ActivityLogEntity(
                                    eventType = "DESTINATION_CHANGED",
                                    title = if (isEnglish) "Destination saved" else "مقصد ذخیره شد",
                                    details = destination.label + " · " + destination.phoneNumber,
                                    destinationLabels = destination.label,
                                    status = "INFO"
                                )
                            )
                        }
                    },
                    onDeleteDestination = { destination ->
                        scope.launch {
                            database.approvedDestinationDao().delete(destination.id)
                            database.activityLogDao().insert(
                                ActivityLogEntity(
                                    eventType = "DESTINATION_DELETED",
                                    title = if (isEnglish) "Destination deleted" else "مقصد حذف شد",
                                    details = destination.label + " · " + destination.phoneNumber,
                                    destinationLabels = destination.label,
                                    status = "INFO"
                                )
                            )
                        }
                    },
                    padding = padding
                )
                Page.HISTORY -> HistoryScreen(isEnglish, history, { scope.launch { database.activityLogDao().clearAll() } }, padding)
                Page.SCHEDULE -> ScheduleScreen(isEnglish, padding)
                Page.SETTINGS -> SettingsScreen(
                    en = isEnglish,
                    onLanguage = { isEnglish = it },
                    bannerEnabled = bannerEnabled,
                    onBannerEnabled = { enabled ->
                        bannerEnabled = enabled
                        preferences.edit().putBoolean("banner_enabled", enabled).apply()
                    },
                    padding = padding
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    target: Page,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    current: Page,
    onClick: (Page) -> Unit
) {
    val selected = current == target
    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable { onClick(target) }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Accent else Muted
        )
        Text(
            text = label,
            color = if (selected) Accent else Muted,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ScreenColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun HomeScreen(en: Boolean, enabled: Boolean, permissionMessage: String?, onToggle: (Boolean) -> Unit, padding: PaddingValues) {
    ScreenColumn(padding) {
        Header(if (en) "autoSferes" else "اتواس فرس",
            if (en) "Transparent message management" else "مدیریت شفاف و کنترل‌شده پیام‌ها")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(64.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Forum, null, tint = Accent, modifier = Modifier.size(34.dp))
                }
                Text(if (en) if (enabled) "Service enabled" else "Service disabled"
                     else if (enabled) "سرویس فعال است" else "سرویس غیرفعال است",
                    fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(if (en) "Message actions require clear user confirmation."
                     else "عملیات انتقال پیام با اطلاع و تأیید کاربر انجام می‌شود.",
                    color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
                Switch(checked = enabled, onCheckedChange = onToggle)
                Text(if (en) "Main service switch" else "کلید اصلی برنامه", color = Muted, fontSize = 12.sp)
                if (permissionMessage != null) Text(permissionMessage!!, color = Warn, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
        Text(if (en) "Overview" else "نمای کلی", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(if (en) "Rules" else "قوانین", "۰۳", Icons.Default.FilterAlt, Modifier.weight(1f))
            StatCard(if (en) "Destinations" else "مقصدها", "۰۴", Icons.Default.CallMade, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(if (en) "Activity events" else "رویدادها", "۱۲", Icons.Default.History, Modifier.weight(1f))
            StatCard(if (en) "Pending review" else "در انتظار بررسی", "۰۱", Icons.Default.PendingActions, Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel2)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, tint = Good, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(if (en) "Privacy-first: no hidden forwarding." else "حریم خصوصی: بدون انتقال مخفیانه پیام‌ها.",
                    fontSize = 12.sp, color = Color(0xFFE5E1EF))
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = Accent)
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RulesScreen(
    en: Boolean,
    rules: List<ForwardRuleEntity>,
    destinations: List<ApprovedDestinationEntity>,
    onSaveRule: (ForwardRuleEntity) -> Unit,
    onDeleteRule: (ForwardRuleEntity) -> Unit,
    onSaveDestination: (ApprovedDestinationEntity) -> Unit,
    onDeleteDestination: (ApprovedDestinationEntity) -> Unit,
    padding: PaddingValues
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showRuleDialog by remember { mutableStateOf(false) }
    var showDestinationDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<ForwardRuleEntity?>(null) }
    var editingDestination by remember { mutableStateOf<ApprovedDestinationEntity?>(null) }

    ScreenColumn(padding) {
        Header(
            if (en) "Rules & destinations" else "مدیریت قوانین و مقصدها",
            if (en) "Create, edit, enable and remove saved entries." else "قوانین و شماره‌های مقصد را ایجاد، ویرایش و مدیریت کنید."
        )
        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(4.dp)) {
            listOf(if (en) "Rules" else "قوانین", if (en) "Destinations" else "مقصدها").forEachIndexed { index, label ->
                Surface(
                    modifier = Modifier.weight(1f).clickable { selectedTab = index },
                    color = if (selectedTab == index) Panel2 else Color.Transparent,
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Text(label, modifier = Modifier.padding(vertical = 11.dp), textAlign = TextAlign.Center,
                        color = if (selectedTab == index) Accent else Muted, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (selectedTab == 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (en) "Keyword rules" else "قوانین کلمات کلیدی", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Button(onClick = { editingRule = null; showRuleDialog = true }) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp))
                    Text(if (en) "Add rule" else "قانون جدید")
                }
            }
            if (rules.isEmpty()) {
                EmptyState(
                    if (en) "No rules created" else "هنوز قانونی ثبت نشده",
                    if (en) "Add a rule to organize message review." else "برای دسته‌بندی و بررسی پیام‌ها، اولین قانون را بسازید."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rules, key = { it.id }) { rule ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(rule.name, fontWeight = FontWeight.SemiBold)
                                        Text((if (en) "Contains: " else "شامل عبارت: ") + rule.keyword,
                                            color = Muted, fontSize = 12.sp)
                                    }
                                    Switch(checked = rule.enabled, onCheckedChange = {
                                        onSaveRule(rule.copy(enabled = it))
                                    })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VerifiedUser, tint = Good, modifier = Modifier.size(16.dp), contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (en) "Requires owner review before sharing" else "نیازمند بررسی و تأیید صاحب گوشی",
                                        color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { editingRule = rule; showRuleDialog = true }) {
                                        Icon(Icons.Default.Edit, null); Spacer(Modifier.width(4.dp))
                                        Text(if (en) "Edit" else "ویرایش")
                                    }
                                    TextButton(onClick = { onDeleteRule(rule) }) {
                                        Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFF8B8B))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (en) "Delete" else "حذف", color = Color(0xFFFF8B8B))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(if (en) "Incoming SMS are checked locally against enabled rules. Matches are saved for manual review; nothing is forwarded automatically."
                else "پیامک‌های دریافتی در گوشی با قوانین فعال تطبیق داده می‌شوند. موارد منطبق برای بررسی دستی ذخیره می‌شوند و هیچ پیامی خودکار ارسال نمی‌شود.",
                color = Warn, fontSize = 11.sp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (en) "Saved destinations" else "شماره‌های مقصد", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Button(onClick = { editingDestination = null; showDestinationDialog = true }) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp))
                    Text(if (en) "Add number" else "افزودن شماره")
                }
            }
            if (destinations.isEmpty()) {
                EmptyState(
                    if (en) "No destinations saved" else "هنوز مقصدی ثبت نشده",
                    if (en) "Add a destination and confirm that it belongs to an intended recipient." else "شماره مقصد را ثبت کنید و مالکیت/درستی آن را بررسی کنید."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(destinations, key = { it.id }) { destination ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ContactPhone, contentDescription = null, tint = Accent)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(destination.label, fontWeight = FontWeight.SemiBold)
                                        Text(destination.phoneNumber, color = Muted, fontSize = 12.sp)
                                    }
                                    if (destination.confirmedByOwner) {
                                        Icon(Icons.Default.Verified, tint = Good, contentDescription = if (en) "Confirmed" else "تأیید شده")
                                    } else {
                                        Icon(Icons.Default.ErrorOutline, tint = Warn, contentDescription = if (en) "Not confirmed" else "تأیید نشده")
                                    }
                                }
                                Text(if (destination.confirmedByOwner) {
                                    if (en) "Recipient confirmed by device owner" else "گیرنده توسط صاحب گوشی تأیید شده"
                                } else {
                                    if (en) "Not confirmed yet — do not use for sharing" else "هنوز تأیید نشده؛ برای اشتراک‌گذاری استفاده نشود"
                                }, color = if (destination.confirmedByOwner) Good else Warn, fontSize = 11.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingDestination = destination; showDestinationDialog = true }) {
                                        Icon(Icons.Default.Edit, null); Spacer(Modifier.width(4.dp))
                                        Text(if (en) "Edit" else "ویرایش")
                                    }
                                    TextButton(onClick = { onDeleteDestination(destination) }) {
                                        Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFF8B8B))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (en) "Delete" else "حذف", color = Color(0xFFFF8B8B))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(if (en) "Destination numbers are stored locally and are never contacted by this screen."
                else "شماره‌ها فقط روی گوشی ذخیره می‌شوند و این صفحه هیچ پیامی به آن‌ها ارسال نمی‌کند.",
                color = Muted, fontSize = 11.sp)
        }
    }

    if (showRuleDialog) {
        RuleEditorDialog(
            en = en,
            initial = editingRule,
            onDismiss = { showRuleDialog = false },
            onSave = { onSaveRule(it); showRuleDialog = false }
        )
    }
    if (showDestinationDialog) {
        DestinationEditorDialog(
            en = en,
            initial = editingDestination,
            onDismiss = { showDestinationDialog = false },
            onSave = { onSaveDestination(it); showDestinationDialog = false }
        )
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Default.Inbox, null, tint = Accent, modifier = Modifier.size(30.dp))
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RuleEditorDialog(
    en: Boolean,
    initial: ForwardRuleEntity?,
    onDismiss: () -> Unit,
    onSave: (ForwardRuleEntity) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var keyword by remember(initial?.id) { mutableStateOf(initial?.keyword.orEmpty()) }
    var enabled by remember(initial?.id) { mutableStateOf(initial?.enabled ?: true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) { if (en) "New rule" else "قانون جدید" } else { if (en) "Edit rule" else "ویرایش قانون" }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true,
                    label = { Text(if (en) "Rule name" else "نام قانون") })
                OutlinedTextField(value = keyword, onValueChange = { keyword = it }, singleLine = true,
                    label = { Text(if (en) "Keyword or phrase" else "کلمه یا عبارت") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (en) "Rule enabled" else "فعال بودن قانون", modifier = Modifier.weight(1f))
                    Switch(enabled, { enabled = it })
                }
                Text(if (en) "Incoming messages are checked in the background when SMS permission and the main service are enabled. Matches wait for your review."
                    else "با فعال‌بودن سرویس و مجوز پیامک، پیام‌های ورودی در پس‌زمینه بررسی می‌شوند و موارد منطبق برای تأیید شما می‌مانند.",
                    color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && keyword.isNotBlank(),
                onClick = {
                    onSave(ForwardRuleEntity(
                        id = initial?.id ?: 0,
                        name = name.trim(),
                        keyword = keyword.trim(),
                        enabled = enabled,
                        requiresReview = true
                    ))
                }
            ) { Text(if (en) "Save" else "ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (en) "Cancel" else "انصراف") } },
        containerColor = Panel
    )
}

@Composable
private fun DestinationEditorDialog(
    en: Boolean,
    initial: ApprovedDestinationEntity?,
    onDismiss: () -> Unit,
    onSave: (ApprovedDestinationEntity) -> Unit
) {
    var label by remember(initial?.id) { mutableStateOf(initial?.label.orEmpty()) }
    var phone by remember(initial?.id) { mutableStateOf(initial?.phoneNumber.orEmpty()) }
    var confirmed by remember(initial?.id) { mutableStateOf(initial?.confirmedByOwner ?: false) }
    val validPhone = phone.count { it.isDigit() } >= 7
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) { if (en) "New destination" else "مقصد جدید" } else { if (en) "Edit destination" else "ویرایش مقصد" }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true,
                    label = { Text(if (en) "Recipient label" else "نام گیرنده") })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, singleLine = true,
                    label = { Text(if (en) "Phone number" else "شماره تلفن") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (en) "I verified this recipient" else "این گیرنده را بررسی و تأیید کرده‌ام")
                        Text(if (en) "Only mark confirmed after checking the number." else "فقط پس از بررسی شماره، این گزینه را فعال کنید.",
                            color = Muted, fontSize = 10.sp)
                    }
                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = label.isNotBlank() && validPhone,
                onClick = {
                    onSave(ApprovedDestinationEntity(
                        id = initial?.id ?: 0,
                        label = label.trim(),
                        phoneNumber = phone.trim(),
                        confirmedByOwner = confirmed
                    ))
                }
            ) { Text(if (en) "Save" else "ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (en) "Cancel" else "انصراف") } },
        containerColor = Panel
    )
}

@Composable
private fun HistoryScreen(
    en: Boolean,
    records: List<ActivityLogEntity>,
    onClear: () -> Unit,
    padding: PaddingValues
) {
    ScreenColumn(padding) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Header(if (en) "Activity history" else "تاریخچه فعالیت‌ها",
                    if (en) "Locally stored audit events." else "رویدادهای ثبت‌شده به‌صورت محلی روی گوشی.")
            }
            TextButton(onClick = onClear, enabled = records.isNotEmpty()) {
                Text(if (en) "Clear" else "پاک‌سازی", color = Color(0xFFFF8B8B))
            }
        }
        if (records.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, null, tint = Accent, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(if (en) "No activity recorded yet" else "هنوز فعالیتی ثبت نشده است")
                    Text(if (en) "Service state changes will appear here." else "تغییر وضعیت سرویس در این قسمت ثبت می‌شود.",
                        color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(records, key = { it.id }) { record ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(record.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                StatusPill(record.status, en)
                            }
                            Text(record.details, color = Muted, fontSize = 12.sp)
                            Text(
                                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(record.createdAt)),
                                color = Accent, fontSize = 11.sp
                            )
                            if (!record.destinationLabels.isNullOrBlank()) {
                                Text((if (en) "Destinations: " else "مقصدها: ") + record.destinationLabels,
                                    color = Muted, fontSize = 11.sp)
                            }
                            if (!record.errorMessage.isNullOrBlank()) {
                                Text(record.errorMessage, color = Color(0xFFFF8B8B), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        Text(if (en) "History is stored in the app's local Room database." else "تاریخچه در پایگاه داده محلی برنامه ذخیره می‌شود.",
            color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun StatusPill(status: String, en: Boolean) {
    val color = if (status == "FAILED") Color(0xFFFF8B8B) else if (status == "PENDING") Warn else Good
    Surface(color = color.copy(alpha = .14f), shape = RoundedCornerShape(30.dp)) {
        Text(
            when (status) {
                "FAILED" -> if (en) "FAILED" else "ناموفق"
                "PENDING" -> if (en) "REVIEW" else "بررسی"
                else -> if (en) "LOGGED" else "ثبت‌شده"
            },
            color = color, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 9.sp
        )
    }
}

@Composable
private fun ScheduleScreen(en: Boolean, padding: PaddingValues) {
    ScreenColumn(padding) {
        Header(if (en) "Weekly schedule" else "زمان‌بندی هفتگی",
            if (en) "Separate availability for each day." else "تنظیم جداگانه فعالیت برای هر روز هفته.")
        val days = if (en) listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
                   else listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
        days.forEachIndexed { index, day ->
            var checked by remember { mutableStateOf(index < 5) }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(day, modifier = Modifier.weight(1f))
                    Text(if (en) "09:00–18:00" else "۰۹:۰۰ تا ۱۸:۰۰", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked, { checked = it })
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    en: Boolean,
    onLanguage: (Boolean) -> Unit,
    bannerEnabled: Boolean,
    onBannerEnabled: (Boolean) -> Unit,
    padding: PaddingValues
) {
    val context = LocalContext.current
    ScreenColumn(padding) {
        Header(if (en) "Settings" else "تنظیمات",
            if (en) "App preferences, privacy and support." else "تنظیمات برنامه، حریم خصوصی و پشتیبانی.")
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (en) "Language" else "زبان برنامه", fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("فارسی", modifier = Modifier.weight(1f))
                    Switch(checked = en, onCheckedChange = onLanguage)
                    Text("English")
                }
            }
        }
        InfoCard(Icons.Default.BatterySaver, if (en) "Background & battery" else "پس‌زمینه و باتری",
            if (en) "Guidance for Android battery settings will be provided. Android may still stop background work." else "راهنمای تنظیمات باتری اندروید ارائه می‌شود؛ با این حال اندروید ممکن است اجرای پس‌زمینه را متوقف کند.")
        InfoCard(Icons.Default.Security, if (en) "Privacy" else "حریم خصوصی",
            if (en) "No hidden collection or forwarding. History controls and retention settings will be provided." else "بدون جمع‌آوری یا انتقال مخفیانه؛ کنترل تاریخچه و مدت نگهداری اطلاعات ارائه خواهد شد.")
        Text(if (en) "Advertising settings" else "تنظیمات بنر تبلیغاتی", fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = Accent)
                    Spacer(Modifier.width(8.dp))
                    Text(if (en) "Remote HTML banner" else "بنر HTML از راه دور", fontWeight = FontWeight.SemiBold)
                }
                Text(if (en) "The banner is loaded from the exact same raw GitHub file used by Timegoo. Updating banner.html in that repository changes the banner without rebuilding this app." else "بنر مستقیماً از همان فایل خام گیت‌هاب که در تایمگو استفاده شده بارگذاری می‌شود. با ویرایش banner.html در مخزن Timegoo، محتوای بنر بدون ساخت دوباره APK تغییر می‌کند.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (en) "Show advertising banner" else "نمایش بنر تبلیغاتی", fontWeight = FontWeight.Medium)
                        Text(if (en) "You can hide the banner at any time." else "هر زمان بخواهی می‌توانی بنر را مخفی کنی.", color = Muted, fontSize = 11.sp)
                    }
                    Switch(checked = bannerEnabled, onCheckedChange = onBannerEnabled)
                }
                Text(BANNER_URL, color = Accent, fontSize = 11.sp)
                OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BANNER_URL))) }) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (en) "Open banner source" else "مشاهده فایل بنر")
                }
                Text(if (en) "Note: the current banner.html contains an empty ad container and commented examples. An actual ad appears only after the provider's HTML/JavaScript code is added to that file." else "توجه: فایل فعلی banner.html فقط محل خالی و نمونه‌کدهای توضیحیِ غیرفعال دارد. تا وقتی کد واقعی شرکت تبلیغاتی داخل آن قرار نگیرد، بنر تبلیغاتی واقعی نمایش داده نمی‌شود.", color = Warn, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        Text(if (en) "About & support" else "درباره برنامه و حمایت مالی", fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("autoSferes · 1.2.1", fontWeight = FontWeight.Bold)
                Text(if (en) "Developer: Hamed Mohammadi" else "توسعه‌دهنده: حامد محمدی", color = Muted, fontSize = 13.sp)
                Text(if (en) "Contact email" else "ایمیل ارتباطی", color = Muted, fontSize = 11.sp)
                Text("hamedmohammadinikche@gmail.com", color = Accent, fontSize = 12.sp,
                    modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:hamedmohammadinikche@gmail.com"))) })
                Text(if (en) "Support the developer" else "حمایت از سازنده", color = Muted, fontSize = 11.sp)
                OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://coffeebede.com/shahabsystem"))) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (en) "Support via Coffeebede" else "حمایت مالی از طریق کافی‌بده")
                }
                OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://reymit.ir/shahabsystem"))) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (en) "Support via Reymit" else "حمایت مالی از طریق ریمیت")
                }
            }
        }
    }
}

@Composable
private fun InfoCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, null, tint = Accent, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(body, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun AdPlaceholder(en: Boolean) {
    Surface(color = Color(0xFF20222B), modifier = Modifier.fillMaxWidth().height(60.dp)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val target = request.url
                            if (target.scheme == "https") {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target)) }
                            }
                            return true
                        }
                    }
                    loadUrl(BANNER_URL)
                }
            },
            update = { }
        )
    }
}

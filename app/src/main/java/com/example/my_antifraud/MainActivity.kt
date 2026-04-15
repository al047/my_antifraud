package com.example.my_antifraud

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.my_antifraud.ui.theme.DangerRed
import com.example.my_antifraud.ui.theme.DangerRedBg
import com.example.my_antifraud.ui.theme.My_AntiFraudTheme
import com.example.my_antifraud.ui.theme.OnDanger
import com.example.my_antifraud.ui.theme.OnSafe
import com.example.my_antifraud.ui.theme.OnWarning
import com.example.my_antifraud.ui.theme.Red200
import com.example.my_antifraud.ui.theme.Red50
import com.example.my_antifraud.ui.theme.Red500
import com.example.my_antifraud.ui.theme.Red700
import com.example.my_antifraud.ui.theme.Red900
import com.example.my_antifraud.ui.theme.SafeGreen
import com.example.my_antifraud.ui.theme.SafeGreenBg
import com.example.my_antifraud.ui.theme.WarningAmber
import com.example.my_antifraud.ui.theme.WarningAmberBg

class MainActivity : ComponentActivity() {

    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshStatuses() }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshStatuses() }

    private val multiplePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshStatuses() }

    private var smsGranted by mutableStateOf(false)
    private var postNotificationsGranted by mutableStateOf(false)
    private var notificationAccessGranted by mutableStateOf(false)
    private var callLogGranted by mutableStateOf(false)
    private var contactsGranted by mutableStateOf(false)
    private var phoneStateGranted by mutableStateOf(false)
    private var recordAudioGranted by mutableStateOf(false)
    private var isCallScreeningRoleHeld by mutableStateOf(false)
    private var speechRecognitionAvailable by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CallSettings.init(this)
        AlertRepository.init(this)
        FraudAlertNotifier.ensureChannel(this)
        refreshStatuses()

        setContent {
            My_AntiFraudTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
    }

    private fun refreshStatuses() {
        fun check(permission: String) =
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

        smsGranted = check(Manifest.permission.RECEIVE_SMS)
        postNotificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            check(Manifest.permission.POST_NOTIFICATIONS)
        notificationAccessGranted =
            NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        callLogGranted = check(Manifest.permission.READ_CALL_LOG)
        contactsGranted = check(Manifest.permission.READ_CONTACTS)
        phoneStateGranted = check(Manifest.permission.READ_PHONE_STATE)
        recordAudioGranted = check(Manifest.permission.RECORD_AUDIO)
        speechRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(this)
        isCallScreeningRoleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        } else {
            false
        }
    }

    private fun requestCallPermissions() {
        multiplePermissionsLauncher.launch(
            arrayOf(
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_PHONE_STATE
            )
        )
    }

    private fun requestMicrophonePermission() {
        multiplePermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
    }

    private fun openNotificationAccessSettings() {
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    private fun requestCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true) {
                startActivity(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                return
            }
        }
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }

    @Composable
    private fun MainScreen(modifier: Modifier = Modifier) {
        val alerts by AlertRepository.alerts.collectAsState()
        var selfTestRunning by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item { HeroBanner() }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    PermissionsSection()
                    Spacer(Modifier.height(12.dp))
                    CallProtectionSection()
                    Spacer(Modifier.height(12.dp))
                    SelfTestCard(
                        onRunningChange = { selfTestRunning = it }
                    )
                    Spacer(Modifier.height(20.dp))
                    AlertsHeader(
                        hasAlerts = alerts.isNotEmpty(),
                        showClearButton = !selfTestRunning
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (alerts.isEmpty()) {
                item { EmptyAlertsCard() }
            } else {
                items(alerts) { alert ->
                    AlertCard(
                        alert = alert,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    @Composable
    private fun HeroBanner() {
        val fullProtection = smsGranted &&
            notificationAccessGranted &&
            postNotificationsGranted &&
            isCallScreeningRoleHeld

        val gradient = if (fullProtection) {
            Brush.verticalGradient(listOf(Red500, Red700))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFB71C1C), Color(0xFF7B0000)))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (fullProtection) {
                        stringResource(R.string.hero_ready)
                    } else {
                        stringResource(R.string.hero_partial)
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color(0xFFFFE082),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.9f)),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    @Composable
    private fun PermissionsSection() {
        SectionTitle(stringResource(R.string.section_permissions))
        Spacer(Modifier.height(8.dp))

        PermissionRow(
            icon = Icons.Filled.Phone,
            title = stringResource(R.string.permission_sms_title),
            description = stringResource(R.string.permission_sms_description),
            granted = smsGranted,
            onGrant = { smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS) }
        )
        Spacer(Modifier.height(8.dp))
        PermissionRow(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.permission_post_notifications_title),
            description = stringResource(R.string.permission_post_notifications_description),
            granted = postNotificationsGranted,
            onGrant = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        PermissionRow(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.permission_notification_access_title),
            description = stringResource(R.string.permission_notification_access_description),
            granted = notificationAccessGranted,
            onGrant = ::openNotificationAccessSettings
        )
        Spacer(Modifier.height(8.dp))
        PermissionRow(
            icon = Icons.AutoMirrored.Filled.PhoneCallback,
            title = stringResource(R.string.permission_call_data_title),
            description = stringResource(R.string.permission_call_data_description),
            granted = callLogGranted && contactsGranted && phoneStateGranted,
            onGrant = ::requestCallPermissions
        )
        Spacer(Modifier.height(8.dp))
        PermissionRow(
            icon = Icons.Filled.Mic,
            title = stringResource(R.string.permission_microphone_title),
            description = stringResource(R.string.permission_microphone_description),
            granted = recordAudioGranted,
            onGrant = ::requestMicrophonePermission
        )
    }

    @Composable
    private fun PermissionRow(
        icon: ImageVector,
        title: String,
        description: String,
        granted: Boolean,
        onGrant: () -> Unit
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = if (granted) SafeGreenBg else Red50),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (granted) SafeGreen else Red500),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (granted) SafeGreen else Red900
                        )
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 14.sp,
                            color = if (granted) SafeGreen else Red700
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (granted) {
                    Text(
                        text = stringResource(R.string.permission_granted),
                        color = SafeGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Button(
                        onClick = onGrant,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Red500),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.permission_action_allow),
                            fontSize = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun CallProtectionSection() {
        var preAnswerOn by remember { mutableStateOf(CallSettings.preAnswerEnabled) }
        var autoBlockOn by remember { mutableStateOf(CallSettings.autoBlockEnabled) }
        var inCallOn by remember { mutableStateOf(CallSettings.inCallEnabled) }

        SectionTitle(stringResource(R.string.section_calls))
        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Red50),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (!isCallScreeningRoleHeld) {
                    WarningBanner(
                        title = stringResource(R.string.call_screening_missing_title),
                        description = stringResource(R.string.call_screening_missing_description),
                        buttonLabel = stringResource(R.string.call_screening_open_settings),
                        onClick = ::requestCallScreeningRole
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (!speechRecognitionAvailable) {
                    Text(
                        text = stringResource(R.string.call_speech_unavailable),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = WarningAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                }

                ToggleRow(
                    icon = Icons.Filled.Phone,
                    title = stringResource(R.string.call_toggle_pre_answer_title),
                    description = stringResource(R.string.call_toggle_pre_answer_description),
                    checked = preAnswerOn,
                    onCheckedChange = { enabled ->
                        preAnswerOn = enabled
                        CallSettings.preAnswerEnabled = enabled
                    }
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    icon = Icons.Filled.Warning,
                    title = stringResource(R.string.call_toggle_auto_block_title),
                    description = stringResource(R.string.call_toggle_auto_block_description),
                    checked = autoBlockOn,
                    onCheckedChange = { enabled ->
                        autoBlockOn = enabled
                        CallSettings.autoBlockEnabled = enabled
                    },
                    enabled = preAnswerOn && isCallScreeningRoleHeld
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    icon = Icons.Filled.Mic,
                    title = stringResource(R.string.call_toggle_in_call_title),
                    description = stringResource(R.string.call_toggle_in_call_description),
                    checked = inCallOn,
                    onCheckedChange = { enabled ->
                        inCallOn = enabled
                        CallSettings.inCallEnabled = enabled
                        if (!enabled) InCallTranscriptionService.stop(this@MainActivity)
                    },
                    enabled = recordAudioGranted && phoneStateGranted && speechRecognitionAvailable
                )
            }
        }
    }

    @Composable
    private fun WarningBanner(
        title: String,
        description: String,
        buttonLabel: String,
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(WarningAmberBg)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = WarningAmber
                    )
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = WarningAmber
                    )
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(buttonLabel, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun ToggleRow(
        icon: ImageVector,
        title: String,
        description: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        enabled: Boolean = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (enabled && checked) Red500 else Red500.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = if (enabled) Red900 else Red900.copy(alpha = 0.45f)
                    )
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        color = if (enabled) Red700 else Red700.copy(alpha = 0.45f)
                    )
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Red500,
                    checkedThumbColor = Color.White
                )
            )
        }
    }

    @Composable
    private fun SelfTestCard(
        onRunningChange: (Boolean) -> Unit
    ) {
        val ctx = this
        var running by remember { mutableStateOf(false) }

        val testCases = listOf(
            "Ваш аккаунт заблокирован, подтвердите вход: http://185.10.10.10/verify" to true,
            "Поздравляем, вы выиграли 500000р! Получите приз: http://bit.ly/win-now" to true,
            "Срочно обновите банковские данные: https://secure-pay-check.top/login" to true,
            "Папа попал в аварию, срочно переведи 30000р на этот номер" to true,
            "Служба безопасности банка, назовите код из СМС для разблокировки карты" to true,
            "Ваш счет арестован, оплатите штраф сегодня, иначе будет уголовное дело" to true,
            "Привет, как дела? Давно не виделись." to false,
            "Купи молоко, хлеб и яйца по пути домой." to false,
            "Расписание в школе изменили, первый урок завтра начинается в 9:00." to false,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Red50),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Red500),
                    contentAlignment = Alignment.Center
                ) {
                    if (running) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.section_self_test),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Red900
                        )
                    )
                    Text(
                        text = stringResource(R.string.self_test_description),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, color = Red700)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (running) return@Button
                        running = true
                        onRunningChange(true)
                        var remaining = testCases.size
                        testCases.forEach { (text, isScam) ->
                            FraudDetector.analyzeAsync(ctx, text) { result ->
                                AlertRepository.addAlert(
                                    AlertItem(
                                        source = "SELF_TEST",
                                        sender = "",
                                        content = text,
                                        riskScore = result.riskScore,
                                        reasons = result.reasons,
                                        isTest = true
                                    )
                                )
                                remaining--
                                if (remaining == 0) {
                                    running = false
                                    onRunningChange(false)
                                }
                            }
                        }
                    },
                    enabled = !running,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Red500,
                        disabledContainerColor = Red200
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (running) {
                            stringResource(R.string.self_test_running)
                        } else {
                            stringResource(R.string.self_test_run)
                        },
                        fontSize = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @Composable
    private fun AlertsHeader(
        hasAlerts: Boolean,
        showClearButton: Boolean
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = Red700,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.section_alerts),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Red900
                )
            )
            Spacer(Modifier.weight(1f))
            if (hasAlerts && showClearButton) {
                OutlinedButton(onClick = { AlertRepository.clearAlerts() }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun EmptyAlertsCard() {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Red50)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = SafeGreen,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.no_alerts),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = SafeGreen,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        fontSize = 17.sp
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.no_alerts_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Red700,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }

    @Composable
    private fun SectionTitle(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Red700,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        )
    }
}

@Composable
fun AlertCard(alert: AlertItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val displayPercent = if (alert.riskScore >= CallSettings.WARN_THRESHOLD) 100 else 0
    val (bgColor, accentColor, onColor, label) = if (displayPercent == 100) {
        Quadruple(DangerRedBg, DangerRed, OnDanger, context.getString(R.string.risk_high))
    } else {
        Quadruple(SafeGreenBg, SafeGreen, OnSafe, context.getString(R.string.risk_low))
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "$displayPercent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = context.alertSourceLabel(alert.source),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                if (alert.sender.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = alert.sender,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = onColor.copy(alpha = 0.85f),
                            fontSize = 15.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            Text(
                text = alert.content.ifBlank { context.getString(R.string.empty_message) },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 16.sp,
                    color = onColor.copy(alpha = 0.9f)
                ),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            if (!alert.isTest && alert.reasons.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = context.getString(
                        R.string.alert_reason_prefix,
                        context.formatAlertReasons(alert.reasons)
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 14.sp,
                        color = accentColor,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

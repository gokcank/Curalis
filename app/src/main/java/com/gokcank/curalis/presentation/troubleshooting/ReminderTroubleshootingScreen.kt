package com.gokcank.curalis.presentation.troubleshooting

import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gokcank.curalis.R
import com.gokcank.curalis.core.notification.ManufacturerAutostartHelper
import com.gokcank.curalis.core.notification.ReminderPermissions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTroubleshootingScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReminderTroubleshootingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Bu izinler yalnızca dış Ayarlar ekranlarından değiştirilebiliyor; kullanıcı
    // oradan geri döndüğünde durumu yeniden okumamız gerekiyor.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.troubleshooting_title), color = MaterialTheme.colorScheme.primary) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.troubleshooting_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TroubleshootingItem(
                title = stringResource(R.string.notification_permission_title),
                description = stringResource(R.string.notification_permission_desc),
                isOk = uiState.notificationsEnabled,
                actionLabel = stringResource(R.string.open_settings_button),
                onAction = { ReminderPermissions.openNotificationSettings(context) }
            )

            TroubleshootingItem(
                title = stringResource(R.string.exact_alarm_permission_title),
                description = stringResource(R.string.exact_alarm_permission_desc),
                isOk = uiState.exactAlarmGranted,
                actionLabel = stringResource(R.string.open_settings_button),
                onAction = { ReminderPermissions.openExactAlarmSettings(context) }
            )

            TroubleshootingItem(
                title = stringResource(R.string.full_screen_permission_title),
                description = stringResource(R.string.full_screen_permission_desc),
                isOk = uiState.fullScreenIntentGranted,
                actionLabel = stringResource(R.string.open_settings_button),
                onAction = { ReminderPermissions.openFullScreenIntentSettings(context) }
            )

            TroubleshootingItem(
                title = stringResource(R.string.battery_optimization_title),
                description = stringResource(R.string.battery_optimization_desc),
                isOk = uiState.batteryOptimizationIgnored,
                actionLabel = stringResource(R.string.exempt_button),
                onAction = { ReminderPermissions.requestIgnoreBatteryOptimizations(context) }
            )

            val (title, body) = manufacturerInstructions(uiState.manufacturer)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = contentCardColors(), border = contentCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(body, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            val opened = ManufacturerAutostartHelper.tryOpenAutostartSettings(context)
                            if (!opened) {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            }
                        }
                    ) {
                        Text(stringResource(R.string.try_open_autostart_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun TroubleshootingItem(
    title: String,
    description: String,
    isOk: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = contentCardColors(), border = contentCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = stringResource(if (isOk) R.string.status_ok_desc else R.string.status_problem_desc),
                    tint = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.padding(start = 8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.padding(top = 4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isOk) {
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun manufacturerInstructions(manufacturer: ManufacturerAutostartHelper.KnownManufacturer): Pair<String, String> =
    when (manufacturer) {
        ManufacturerAutostartHelper.KnownManufacturer.XIAOMI ->
            stringResource(R.string.manufacturer_xiaomi_title) to stringResource(R.string.manufacturer_xiaomi_body)
        ManufacturerAutostartHelper.KnownManufacturer.HUAWEI ->
            stringResource(R.string.manufacturer_huawei_title) to stringResource(R.string.manufacturer_huawei_body)
        ManufacturerAutostartHelper.KnownManufacturer.SAMSUNG ->
            stringResource(R.string.manufacturer_samsung_title) to stringResource(R.string.manufacturer_samsung_body)
        ManufacturerAutostartHelper.KnownManufacturer.OPPO ->
            stringResource(R.string.manufacturer_oppo_title) to stringResource(R.string.manufacturer_oppo_body)
        ManufacturerAutostartHelper.KnownManufacturer.VIVO ->
            stringResource(R.string.manufacturer_vivo_title) to stringResource(R.string.manufacturer_vivo_body)
        ManufacturerAutostartHelper.KnownManufacturer.ONEPLUS ->
            stringResource(R.string.manufacturer_oneplus_title) to stringResource(R.string.manufacturer_oneplus_body)
        ManufacturerAutostartHelper.KnownManufacturer.OTHER ->
            stringResource(R.string.manufacturer_other_title) to stringResource(R.string.manufacturer_other_body)
    }

package com.screenbridge.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.DiscoveryState
import com.screenbridge.shared.models.ReceiverDevice
import com.screenbridge.shared.ui.components.ScreenBridgeLogo
import com.screenbridge.shared.ui.theme.ScreenBridgeColors

@Composable
fun MobileHomeScreen(
    viewModel: MobileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = ScreenBridgeColors.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ScreenBridgeLogo(size = 52.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ScreenBridgeConstants.APP_NAME,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScreenBridgeColors.TextPrimary
                    )
                    Text(
                        text = "Phone to Google TV Mirroring",
                        style = MaterialTheme.typography.bodySmall,
                        color = ScreenBridgeColors.TextSecondary
                    )
                }
            }

            // Connection Status Card
            val stateColor = when (uiState.discoveryState) {
                DiscoveryState.Searching -> ScreenBridgeColors.Primary
                is DiscoveryState.DevicesFound -> ScreenBridgeColors.Secondary
                DiscoveryState.NoDevicesFound -> ScreenBridgeColors.Warning
                is DiscoveryState.Error -> ScreenBridgeColors.Error
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ScreenBridgeColors.Surface),
                border = BorderStroke(1.dp, ScreenBridgeColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Discovery Status",
                            style = MaterialTheme.typography.titleSmall,
                            color = ScreenBridgeColors.TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(stateColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(stateColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.discoveryState.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = stateColor
                            )
                        }
                    }

                    Text(
                        text = uiState.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ScreenBridgeColors.TextPrimary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = ScreenBridgeColors.Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Phone IP: ${uiState.localIpAddress ?: "Not connected to Wi-Fi"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ScreenBridgeColors.TextSecondary
                        )
                    }
                }
            }

            // Discovered TV Devices Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ScreenBridgeColors.Surface),
                border = BorderStroke(1.dp, ScreenBridgeColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Available Google TV Devices",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        OutlinedButton(
                            onClick = { viewModel.refreshDiscovery() },
                            border = BorderStroke(1.dp, ScreenBridgeColors.Border)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Refresh")
                        }
                    }

                    when (val state = uiState.discoveryState) {
                        DiscoveryState.Searching -> {
                            if (uiState.discoveredDevices.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ScreenBridgeColors.SurfaceVariant.copy(alpha = 0.6f))
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = ScreenBridgeColors.Primary
                                    )
                                    Column {
                                        Text(
                                            text = "Searching for ScreenBridge TV...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = ScreenBridgeColors.TextPrimary
                                        )
                                        Text(
                                            text = "Scanning ${ScreenBridgeConstants.NSD_SERVICE_TYPE}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ScreenBridgeColors.TextSecondary
                                        )
                                    }
                                }
                            } else {
                                DeviceList(
                                    devices = uiState.discoveredDevices,
                                    selectedId = uiState.selectedDevice?.id,
                                    onSelect = viewModel::selectDevice
                                )
                            }
                        }

                        is DiscoveryState.DevicesFound -> {
                            DeviceList(
                                devices = uiState.discoveredDevices,
                                selectedId = uiState.selectedDevice?.id,
                                onSelect = viewModel::selectDevice
                            )
                        }

                        DiscoveryState.NoDevicesFound -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ScreenBridgeColors.SurfaceVariant.copy(alpha = 0.6f))
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = null,
                                    tint = ScreenBridgeColors.TextSecondary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No Devices Found",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = ScreenBridgeColors.TextPrimary
                                )
                                Text(
                                    text = "Open ScreenBridge TV on the same Wi-Fi network, tap Refresh, or enter the TV IP below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ScreenBridgeColors.TextSecondary
                                )
                            }
                        }

                        is DiscoveryState.Error -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ScreenBridgeColors.Error.copy(alpha = 0.14f))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ScreenBridgeColors.Error
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ScreenBridgeColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Manual IP Fallback Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ScreenBridgeColors.Surface),
                border = BorderStroke(1.dp, ScreenBridgeColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Manual IP Connection (Fallback)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ScreenBridgeColors.TextPrimary
                    )
                    Text(
                        text = "If mDNS discovery is blocked on your Wi-Fi router, enter the IP address shown on your TV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ScreenBridgeColors.TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.manualIpInput,
                            onValueChange = viewModel::updateManualIp,
                            label = { Text("TV IP Address") },
                            placeholder = { Text("192.168.1.42") },
                            singleLine = true,
                            isError = uiState.manualInputError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = uiState.manualPortInput,
                            onValueChange = viewModel::updateManualPort,
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (uiState.manualInputError != null) {
                        Text(
                            text = uiState.manualInputError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ScreenBridgeColors.Error
                        )
                    }

                    Button(
                        onClick = viewModel::submitManualEndpoint,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScreenBridgeColors.SurfaceVariant,
                            contentColor = ScreenBridgeColors.Primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Use Manual TV Address",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    uiState.selectedDevice?.takeIf { it.isManualEntry }?.let { manual ->
                        Text(
                            text = "Selected manual target: ${manual.hostAddress}:${manual.port}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScreenBridgeColors.Secondary
                        )
                    }
                }
            }

            // Streaming Controls (enabled in Phase 3–5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScreenBridgeColors.Primary,
                        contentColor = ScreenBridgeColors.OnPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Mirroring",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ScreenBridgeColors.Border)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Stop Mirroring",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Environment Footer
            Text(
                text = "Streaming status: Idle (video only) • ${uiState.androidVersionLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = ScreenBridgeColors.TextSecondary
            )
        }
    }
}

@Composable
private fun DeviceList(
    devices: List<ReceiverDevice>,
    selectedId: String?,
    onSelect: (ReceiverDevice) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        devices.forEach { device ->
            val isSelected = device.id == selectedId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) {
                            ScreenBridgeColors.Primary.copy(alpha = 0.14f)
                        } else {
                            ScreenBridgeColors.SurfaceVariant.copy(alpha = 0.7f)
                        }
                    )
                    .clickable { onSelect(device) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = if (isSelected) ScreenBridgeColors.Primary else ScreenBridgeColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        Text(
                            text = "${device.hostAddress}:${device.port}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ScreenBridgeColors.TextSecondary
                        )
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = ScreenBridgeColors.Secondary
                    )
                } else {
                    Text(
                        text = "Select",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ScreenBridgeColors.Primary
                    )
                }
            }
        }
    }
}

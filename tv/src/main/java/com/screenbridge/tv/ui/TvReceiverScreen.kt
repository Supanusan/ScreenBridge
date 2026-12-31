package com.screenbridge.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.AdvertisingState
import com.screenbridge.shared.ui.components.ScreenBridgeLogo
import com.screenbridge.shared.ui.theme.ScreenBridgeColors

@Composable
fun TvReceiverScreen(
    viewModel: TvViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isRefreshFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ScreenBridgeColors.Background
    ) {
        // Overscan-safe margins for TV displays
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Logo + App Name + Receiver status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScreenBridgeLogo(size = 68.dp)
                    Spacer(modifier = Modifier.width(20.dp))
                    Column {
                        Text(
                            text = "${ScreenBridgeConstants.APP_NAME} TV",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        Text(
                            text = "Local Wi-Fi Screen Receiver",
                            fontSize = 16.sp,
                            color = ScreenBridgeColors.TextSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ScreenBridgeColors.Warning.copy(alpha = 0.16f))
                        .border(1.dp, ScreenBridgeColors.Warning.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(ScreenBridgeColors.Warning)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = uiState.receiverState.label,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ScreenBridgeColors.Warning
                    )
                }
            }

            // Center cards: Receiver info + Instructions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ScreenBridgeColors.Surface),
                    border = BorderStroke(1.dp, ScreenBridgeColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Receiver Details",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ScreenBridgeColors.Primary
                        )
                        TvInfoRow(label = "Device Name", value = uiState.deviceName)
                        TvInfoRow(
                            label = "Local IP Address",
                            value = uiState.localIpAddress?.let { "$it:${uiState.port}" }
                                ?: "Not connected to Wi-Fi"
                        )
                        TvInfoRow(
                            label = "Discovery Status",
                            value = when (val adv = uiState.advertisingState) {
                                is AdvertisingState.Active -> "Visible as ${adv.serviceName}"
                                is AdvertisingState.Starting -> "Registering on local Wi-Fi..."
                                is AdvertisingState.Error -> "Error: ${adv.message}"
                                AdvertisingState.Idle -> "Stopped"
                            }
                        )
                        TvInfoRow(
                            label = "Connected Phone",
                            value = uiState.connectedPhoneName ?: "None"
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ScreenBridgeColors.Surface),
                    border = BorderStroke(1.dp, ScreenBridgeColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "How to Connect",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ScreenBridgeColors.Primary
                        )
                        Text(
                            text = "1. Connect your Android phone and Google TV to the same Wi-Fi network.",
                            fontSize = 16.sp,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        Text(
                            text = "2. Open ScreenBridge Mobile on your phone and select this TV.",
                            fontSize = 16.sp,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        Text(
                            text = "3. Confirm pairing and start screen mirroring.",
                            fontSize = 16.sp,
                            color = ScreenBridgeColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = ScreenBridgeColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Advertising ${ScreenBridgeConstants.NSD_SERVICE_TYPE} • Signaling starts in Phase 3.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ScreenBridgeColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Bottom bar: TV-remote friendly controls + platform info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = { viewModel.refreshNetworkInfo() },
                        modifier = Modifier
                            .onFocusChanged { isRefreshFocused = it.isFocused }
                            .focusable()
                            .then(
                                if (isRefreshFocused) {
                                    Modifier.border(
                                        width = 3.dp,
                                        color = ScreenBridgeColors.TextPrimary,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScreenBridgeColors.Primary,
                            contentColor = ScreenBridgeColors.OnPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh IP"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Refresh Network",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ScreenBridgeColors.Border)
                    ) {
                        Text(
                            text = "Disconnect",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = uiState.androidVersionLabel,
                    fontSize = 14.sp,
                    color = ScreenBridgeColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun TvInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = ScreenBridgeColors.TextSecondary
        )
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = ScreenBridgeColors.TextPrimary
        )
    }
}

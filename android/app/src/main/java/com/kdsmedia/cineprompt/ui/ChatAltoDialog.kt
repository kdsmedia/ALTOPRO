package com.kdsmedia.cineprompt.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kdsmedia.cineprompt.ui.components.ApiKeyPurchaseSection
import com.kdsmedia.cineprompt.ui.theme.Amber400
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Emerald400
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc500
import com.kdsmedia.cineprompt.ui.theme.Zinc800
import com.kdsmedia.cineprompt.ui.theme.Zinc900
import com.kdsmedia.cineprompt.ui.theme.Zinc950

@Composable
fun ChatAltoDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(24.dp),
            color = Zinc900,
            border = BorderStroke(1.dp, Zinc800)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Amber500, Amber400))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = null,
                            tint = Zinc950,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat ALTO",
                            style = MaterialTheme.typography.titleLarge,
                            color = Zinc100
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Emerald400)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Online • order via WhatsApp",
                                style = MaterialTheme.typography.labelSmall,
                                color = Zinc400
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup chat",
                            tint = Zinc400
                        )
                    }
                }

                Surface(
                    color = Zinc800,
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 18.dp,
                        bottomEnd = 18.dp,
                        bottomStart = 18.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ALTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber400
                        )
                        Text(
                            text = "Halo! Saya ALTO. Butuh API Key Grok? Pilih paket di bawah, " +
                                "lalu kirim detail order ke WhatsApp. Saya bantu proses pembayaran " +
                                "dan pengiriman key.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Zinc100
                        )
                    }
                }

                ApiKeyPurchaseSection()

                Text(
                    text = "Pembayaran dan pengiriman API key dilakukan melalui WhatsApp. " +
                        "Pastikan nomor WhatsApp Anda aktif.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc500
                )
            }
        }
    }
}

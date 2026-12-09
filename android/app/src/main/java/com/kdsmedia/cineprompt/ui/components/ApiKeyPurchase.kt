package com.kdsmedia.cineprompt.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kdsmedia.cineprompt.domain.ApiKeyPackage
import com.kdsmedia.cineprompt.domain.ApiKeyPackages
import com.kdsmedia.cineprompt.ui.theme.Amber400
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc500
import com.kdsmedia.cineprompt.ui.theme.Zinc950

@Composable
fun ApiKeyPurchaseSection(
    showTitle: Boolean = true,
    modifier: Modifier = Modifier
) {
    var selected by remember { mutableStateOf(ApiKeyPackages.options.first()) }
    val context = LocalContext.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showTitle) {
            Text(
                text = "Daftar Harga Paket API Key Grok",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Text(
                text = "Pilih durasi untuk melihat harga. Transaksi dilakukan di luar aplikasi melalui WhatsApp ALTO.",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc400
            )
        }

        DropdownField(
            label = "Pilih paket",
            selected = selected,
            options = ApiKeyPackages.options,
            optionLabel = { "${it.days} Hari — ${it.priceRupiah}" },
            onSelect = { selected = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChipLabel("${selected.days} HARI")
            Spacer(Modifier.size(6.dp))
            ChipLabel("GROK PREMIUM", color = Amber400)
            Spacer(Modifier.weight(1f))
            Text(
                text = selected.priceRupiah,
                style = MaterialTheme.typography.titleLarge,
                color = Amber400
            )
        }

        Text(
            text = selected.description,
            style = MaterialTheme.typography.bodyMedium,
            color = Zinc400
        )

        Button(
            onClick = { sendWhatsAppOrder(context, selected) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Amber500,
                contentColor = Zinc950
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.size(8.dp))
            Text("Pesan via WhatsApp")
        }

        Text(
            text = "Pesan otomatis berisi paket, harga, layanan, dan ID order. " +
                "Aplikasi tidak memproses pembayaran; transaksi di luar aplikasi. " +
                "Tujuan WhatsApp: 6285810107464.",
            style = MaterialTheme.typography.labelSmall,
            color = Zinc400
        )
        Text(
            text = "Harga ${selected.priceRupiah} = US$30 × ${selected.days}/30 × Rp18.000. " +
                "Mengikuti langganan Grok Premium (The X Subscription).",
            style = MaterialTheme.typography.labelSmall,
            color = Zinc500
        )
    }
}

private fun sendWhatsAppOrder(context: Context, pkg: ApiKeyPackage) {
    val message = ApiKeyPackages.orderMessage(pkg)
    val url = "https://wa.me/${ApiKeyPackages.WHATSAPP_NUMBER}?text=${Uri.encode(message)}"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Order API Key ALTO", message))
        Toast.makeText(
            context,
            "WhatsApp tidak tersedia. Detail order sudah disalin ke clipboard.",
            Toast.LENGTH_LONG
        ).show()
    }
}

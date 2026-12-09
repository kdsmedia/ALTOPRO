package com.kdsmedia.cineprompt.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ApiKeyPackage(
    val days: Int,
    val price: Int,
    val description: String
) {
    val priceRupiah: String
        get() = "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(price)
}

/**
 * Harga mengikuti langganan Grok Premium (The X Subscription) US$30/bulan
 * dengan kurs Rp18.000/US$. Durasi dihitung proporsional:
 * 7 hari = 7/30 × US$30, 15 hari = 15/30 × US$30, 30 hari = US$30.
 */
object ApiKeyPackages {

    const val WHATSAPP_NUMBER = "6285810107464"

    val options = listOf(
        ApiKeyPackage(
            days = 7,
            price = 126_000,
            description = "Akses penuh Grok Premium selama 7 hari."
        ),
        ApiKeyPackage(
            days = 15,
            price = 270_000,
            description = "Akses penuh Grok Premium selama 15 hari."
        ),
        ApiKeyPackage(
            days = 30,
            price = 540_000,
            description = "Akses penuh Grok Premium selama 30 hari."
        )
    )

    fun orderMessage(pkg: ApiKeyPackage, now: Long = System.currentTimeMillis()): String {
        val date = Date(now)
        val orderId = "CP-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(date)
        val time = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(date)
        return buildString {
            appendLine("Halo ALTO, saya ingin membeli API Key Grok.")
            appendLine()
            appendLine("Detail Order:")
            appendLine("• Paket: ${pkg.days} Hari")
            appendLine("• Layanan: Grok Premium (The X Subscription)")
            appendLine("• Harga: ${pkg.priceRupiah}")
            appendLine("• ID Order: $orderId")
            appendLine("• Aplikasi: CinePrompt AI")
            appendLine("• Waktu: $time")
            appendLine()
            append("Mohon info pembayaran dan pengiriman API key. Terima kasih.")
        }
    }
}

package com.kdsmedia.cineprompt.domain

object Catalogs {
    val countries = listOf(
        "Indonesia",
        "Jepang",
        "Korea Selatan",
        "Amerika Serikat",
        "Inggris",
        "China",
        "Prancis",
        "Italia",
        "Timur Tengah",
        "Fantasi / Dunia Fiksi"
    )

    val dialogueLanguages = listOf(
        "Bahasa Indonesia",
        "Bahasa Jawa",
        "Bahasa Inggris (English)",
        "Bahasa China (Mandarin)",
        "Bahasa Jepang (Japanese)",
        "Bahasa Korea (Korean)",
        "Bahasa Sunda",
        "Bahasa Arab",
        "Bahasa Prancis",
        "Bahasa Spanyol"
    )

    val genres = listOf(
        "Drama Keluarga & Emosional",
        "Petualangan & Misteri",
        "Romantis & Kehidupan",
        "Komedi Hangat",
        "Sejarah & Budaya",
        "Sci-Fi & Fantasi",
        "Dokumenter & Biografi"
    )

    val aspectRatios = listOf("16:9", "9:16")

    data class DurationOption(val minutes: Int, val label: String)

    val durations = listOf(
        DurationOption(1, "1 Menit — 1 Episode (6 Scene)"),
        DurationOption(2, "2 Menit — 2 Episode (12 Scene)"),
        DurationOption(3, "3 Menit — 3 Episode (18 Scene)"),
        DurationOption(5, "5 Menit — 5 Episode (30 Scene)"),
        DurationOption(10, "10 Menit — 10 Episode (60 Scene)"),
        DurationOption(15, "15 Menit — 5 Episode (90 Scene)"),
        DurationOption(30, "30 Menit — 6 Episode (180 Scene)"),
        DurationOption(60, "60 Menit — 6 Episode (360 Scene)"),
        DurationOption(120, "120 Menit — 8 Episode (720 Scene)")
    )
}

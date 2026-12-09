package com.kdsmedia.cineprompt.domain

import com.kdsmedia.cineprompt.data.model.Bible
import com.kdsmedia.cineprompt.data.model.StudioForm

object Prompts {

    fun bible(
        form: StudioForm,
        blueprint: Blueprint,
        style: VisualStyle,
        castNames: List<String>
    ): String {
        val castHint = if (castNames.isNotEmpty()) {
            "Pemeran yang diunggah fotonya oleh pengguna (gunakan nama-nama ini sebagai pemeran utama): ${castNames.joinToString(", ")}."
        } else {
            "Buat 2–4 pemeran utama yang spesifik dengan nama lokal sesuai negara latar."
        }

        return """
            Anda adalah Sutradara Film & Showrunner profesional. Buat Master Production Bible untuk film berikut.
            ATURAN MUTLAK KEAMANAN AI: Seluruh cerita, karakter, dan latar wajib 100% aman (General Audience / PG), bebas kekerasan, bebas senjata/benda tajam, bebas darah/luka, bebas kata kasar, dan ramah semua filter generator video/gambar AI.

            Ide Cerita: ${form.story}
            Negara & Budaya Latar: ${form.country}
            Bahasa Dialog Wajib: ${form.effectiveLanguage}
            Genre: ${form.genre}
            Style Visual: ${form.characterStyle} (${style.description})
            Sinematografi: ${form.visualStyle}
            Total Durasi: ${blueprint.totalMinutes} Menit (${blueprint.episodesCount} Episode, total ${blueprint.totalScenes} Scene @ 10 detik).
            $castHint

            TUGAS KONSISTENSI KETAT:
            1. Untuk setiap karakter, tetapkan wajah, usia, gaya rambut, dan SATU SET PAKAIAN UTAMA YANG SPESIFIK (jenis baju/atasan, warna pasti, bawahan, alas kaki, aksesori) yang TIDAK BOLEH BERUBAH antar adegan kecuali diceritakan berganti pakaian secara eksplisit.
            2. Untuk setiap lokasi utama (misal: Halaman Depan Rumah, Ruang Tamu, Jalan Desa), tetapkan ARSITEKTUR & PROPERTI TETAP (bentuk rumah/bangunan, warna dinding & atap, posisi pintu & jendela, warna jalan/lantai, serta properti permanen di ruangan tersebut) agar tidak pernah berubah bentuk atau warna di adegan-adegan berikutnya.
        """.trimIndent()
    }

    fun batch(
        form: StudioForm,
        blueprint: Blueprint,
        bible: Bible,
        startScene: Int,
        endScene: Int
    ): String {
        val castSummary = bible.characters.joinToString("\n") {
            "- ${it.name}: ${it.appearance} | KOSTUM TERKUNCI: ${it.outfitLock}"
        }
        val locationSummary = bible.locations.joinToString("\n") {
            "- ${it.locationName}: ARSITEKTUR & PROPERTI TERKUNCI: ${it.architectureAndPropsLock}"
        }
        val episodeGuide = bible.episodeOutlines.joinToString("\n") {
            "Episode ${it.episodeNumber} (${it.episodeTitle}): ${it.summary}"
        }

        return """
            Lanjutkan penulisan skenario film "${bible.title}" untuk Scene $startScene sampai Scene $endScene (masing-masing berdurasi tepat 10 detik).
            ATURAN KEAMANAN AI: 100% aman PG/General Audience, tanpa kekerasan, tanpa senjata, tanpa luka/darah, tanpa kata kasar.

            KONSISTENSI KARAKTER & KOSTUM (WAJIB SAMA DI SETIAP SCENE):
            $castSummary

            KONSISTENSI LOKASI, BENTUK RUMAH & PROPERTI (WAJIB IDENTIK DI LOKASI YANG SAMA):
            $locationSummary

            PANDUAN EPISODE:
            $episodeGuide

            INSTRUKSI TIAP SCENE:
            - Nomor scene berurutan dari $startScene sampai $endScene.
            - Gunakan nama lokasi dari daftar lokasi terkunci di atas agar konsisten.
            - Sebutkan nama-nama karakter yang hadir di adegan tersebut pada "charactersPresent".
            - Tuliskan "outfitState" yang menegaskan warna & tipe pakaian yang sedang dikenakan karakter di scene ini (harus konsisten dengan KOSTUM TERKUNCI).
            - Tuliskan "locationPropsState" yang menegaskan bentuk bangunan/rumah, warna dinding, posisi pintu/jendela, dan properti yang terlihat tetap sama.
            - Tuliskan "hook", "transition", "extras", "shotCategory", dan "continuityNote".
            - Tuliskan "dialog" dalam ${form.effectiveLanguage} yang alami dan sesuai durasi 10 detik (atau "[Tanpa dialog, fokus ekspresi & suasana]" jika adegan hening).
            - Tuliskan "videoPrompt" (dalam Bahasa Inggris sinematik yang 100% aman filter AI) yang menggabungkan gaya "${form.characterStyle}", pencahayaan "${form.visualStyle}", komposisi kamera, kostum terkunci, arsitektur lokasi terkunci, dan aksi 10 detik.
        """.trimIndent()
    }

    val BIBLE_SCHEMA: String = """
        {
          "type": "OBJECT",
          "properties": {
            "title": { "type": "STRING" },
            "synopsis": { "type": "STRING" },
            "characters": {
              "type": "ARRAY",
              "items": {
                "type": "OBJECT",
                "properties": {
                  "name": { "type": "STRING" },
                  "appearance": { "type": "STRING" },
                  "outfitLock": { "type": "STRING" }
                },
                "required": ["name", "appearance", "outfitLock"]
              }
            },
            "locations": {
              "type": "ARRAY",
              "items": {
                "type": "OBJECT",
                "properties": {
                  "locationName": { "type": "STRING" },
                  "architectureAndPropsLock": { "type": "STRING" }
                },
                "required": ["locationName", "architectureAndPropsLock"]
              }
            },
            "episodeOutlines": {
              "type": "ARRAY",
              "items": {
                "type": "OBJECT",
                "properties": {
                  "episodeNumber": { "type": "INTEGER" },
                  "episodeTitle": { "type": "STRING" },
                  "summary": { "type": "STRING" }
                },
                "required": ["episodeNumber", "episodeTitle", "summary"]
              }
            }
          },
          "required": ["title", "synopsis", "characters", "locations", "episodeOutlines"]
        }
    """.trimIndent()

    val BATCH_SCHEMA: String = """
        {
          "type": "OBJECT",
          "properties": {
            "scenes": {
              "type": "ARRAY",
              "items": {
                "type": "OBJECT",
                "properties": {
                  "sceneNumber": { "type": "INTEGER" },
                  "locationName": { "type": "STRING" },
                  "timeOfDay": { "type": "STRING" },
                  "cameraShot": { "type": "STRING" },
                  "shotCategory": { "type": "STRING" },
                  "charactersPresent": { "type": "ARRAY", "items": { "type": "STRING" } },
                  "outfitState": { "type": "STRING" },
                  "locationPropsState": { "type": "STRING" },
                  "actionDescription": { "type": "STRING" },
                  "hook": { "type": "STRING" },
                  "transition": { "type": "STRING" },
                  "extras": { "type": "STRING" },
                  "continuityNote": { "type": "STRING" },
                  "dialog": { "type": "STRING" },
                  "videoPrompt": { "type": "STRING" }
                },
                "required": [
                  "sceneNumber", "locationName", "timeOfDay", "cameraShot",
                  "charactersPresent", "outfitState", "locationPropsState",
                  "actionDescription", "dialog", "videoPrompt"
                ]
              }
            }
          },
          "required": ["scenes"]
        }
    """.trimIndent()
}

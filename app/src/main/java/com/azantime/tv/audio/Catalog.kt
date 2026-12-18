package com.azantime.tv.audio

/** An azan or dua that can be fetched. The checksum pins it to the file that was checked. */
data class Recording(val id: String, val name: String, val bytes: Int, val url: String, val sha256: String)

/** A complete recitation of Surah Al-Kahf, always streamed. */
data class Reciter(val id: String, val name: String, val minutes: Int, val url: String)

/**
 * Everything the app can play, apart from radio. Sources and what is known of their rights are in design.md, decision 9.
 * An address that stops working only needs changing here.
 */
object Catalog {
    val AZANS = listOf(
        Recording(
            "makkah", "الحرم المكي", 2275831,
            "https://raw.githubusercontent.com/yassindaboussi/Salaty/b130f200b4e65398d2510c77fd4bc4ccf7643bf6/src/assets/adhan/makkah.mp3",
            "78640e1b911da35ab66b06c3af76f0a7c79e19bb47690654d1c8273e83a6e1f1",
        ),
        Recording(
            "madinah", "الحرم النبوي", 2239469,
            "https://raw.githubusercontent.com/yassindaboussi/Salaty/b130f200b4e65398d2510c77fd4bc4ccf7643bf6/src/assets/adhan/madinah.mp3",
            "650c6857e6fefee7e8334ca97f589b2d84ad2342f910242e44a87d4ec1de4ad7",
        ),
        Recording(
            "qatami", "ناصر القطامي", 1158044,
            "https://archive.org/download/adhan.notifications/Nasser_al_Qatami_Adhan.mp3",
            "7b315dc7ff14127608a4794e2d099055509788d4491f8c1488aa1624d2681a80",
        ),
        Recording(
            "hamathani", "ماجد الهمذاني", 1851436,
            "https://archive.org/download/adhan.notifications/Majed_al_Hamathani_Adhan.mp3",
            "98ae1c2b5d37b8ce3acf3226d8bf0f00b0d6805438ce7e719085e85e88d99edf",
        ),
        Recording(
            "imadi", "أحمد العمادي", 2969750,
            "https://archive.org/download/adhan.notifications/Ahmed_al_Imadi_Adhan.mp3",
            "6010261b711a2e4ef2c2f504cf5f7af8880b5b8d0b69439b6919d50b6954e0e7",
        ),
        Recording(
            "slimane", "مختار حاج سليمان", 3218790,
            "https://archive.org/download/adhan.notifications/Mokhtar_Hadj_Slimane_Adhan.mp3",
            "e64bcfce919242c13e8794977a37e28e6fe48a469fba2b9341aff948a22455e4",
        ),
        Recording(
            "rifat", "محمد رفعت", 411318,
            "https://raw.githubusercontent.com/AbdelrahmanBayoumi/Azkar-App/042d0b1780d95121cc3fa669d00361da290e3410/Azkar/jarFiles/audio/adhan/adhan-muhammad-refaat.mp3",
            "087aa2b27f1ddf13d699076bb463b8fad5a550996d7fe4132828be4b166de3e3",
        ),
        Recording(
            "abdulbasit", "عبد الباسط عبد الصمد", 405582,
            "https://raw.githubusercontent.com/AbdelrahmanBayoumi/Azkar-App/042d0b1780d95121cc3fa669d00361da290e3410/Azkar/jarFiles/audio/adhan/adhan-abdulbasit-abdusamad.mp3",
            "747c781cc82b83e02561f6dc70873ec86586a01148edd36e9d9c25cec61952f1",
        ),
    )

    /** Separate, because the Fajr azan has an extra phrase. */
    val FAJR_AZANS = listOf(
        Recording(
            "fajr_afasy", "مشاري العفاسي", 3106934,
            "https://archive.org/download/adhan.notifications/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3",
            "c6b3ace1a604c94ca6873a7e4f881fdbc67a304c3dc873d2d1ff4b67b9de6192",
        ),
        Recording(
            "fajr_makkah", "الحرم المكي", 909184,
            "https://raw.githubusercontent.com/mohsalvi/adhan-audio/c6685adddd50b9dbf996566fe2926c37b863a57b/fajr/makkah-fajr-01.mp3",
            "77936bd3f91102735a8716bbac6eff62240d2b013d2af3d7aff9b2087b66f0c5",
        ),
        Recording(
            "fajr_zahrani", "منصور الزهراني", 1017025,
            "https://raw.githubusercontent.com/mohsalvi/adhan-audio/c6685adddd50b9dbf996566fe2926c37b863a57b/fajr/mansour-al-zahrani-fajr-01.mp3",
            "86231b49099e328b5609885967c5ba293b89099ad5951c8ec6dfebe0a5b7c520",
        ),
    )

    /** Its words match the text on the dua screen exactly. */
    val DUAS = listOf(
        Recording(
            "dua_1", "الدعاء بعد الأذان", 487846,
            "https://archive.org/download/adhan.notifications/Dua_after_Adhan.mp3",
            "0984ed3c2f572d978e5d688a3fdf2337b2bf8ad6d4b57f09f2f662a3c376a4b0",
        ),
    )

    private const val MP3_QURAN = "https://cdn.mp3quran.net/audio"

    val RECITERS = listOf(
        Reciter("afasy", "مشاري العفاسي", 33, "$MP3_QURAN/mishary-alafasy/r1/018.mp3"),
        Reciter("minshawi", "محمد صديق المنشاوي", 35, "$MP3_QURAN/muhammad-minshawi/r1/018.mp3"),
        Reciter("husary", "محمود خليل الحصري", 48, "$MP3_QURAN/mahmoud-husary/r1/018.mp3"),
    )

    fun reciter(id: String): Reciter = RECITERS.firstOrNull { it.id == id } ?: RECITERS.first()
}

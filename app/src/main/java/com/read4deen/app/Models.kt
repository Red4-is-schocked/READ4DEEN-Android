package com.read4deen.app

data class Surah(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String,
)

data class AyahRow(val number: Int, val arabic: String)

data class Bookmark(
    val surah: Int,
    val ayah: Int,
    val englishName: String,
    val arabicName: String,
) {
    val id: String get() = "$surah:$ayah"
}

data class Quote(
    val surah: Int,
    val ayah: Int,
    val arabic: String,
    val surahArabic: String,
    val surahEnglish: String,
) {
    val id: String get() = "$surah:$ayah"
}

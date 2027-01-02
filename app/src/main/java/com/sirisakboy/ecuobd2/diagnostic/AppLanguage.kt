package com.sirisakboy.ecuobd2.diagnostic

enum class AppLanguage(val code: String, val shortLabel: String) {
    TH("th", "ไทย"),
    EN("en", "EN");

    val isThai: Boolean get() = this == TH

    fun toggle(): AppLanguage = if (this == TH) EN else TH

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == EN.code) EN else TH
    }
}

fun tr(lang: AppLanguage, th: String, en: String): String =
    if (lang == AppLanguage.TH) th else en

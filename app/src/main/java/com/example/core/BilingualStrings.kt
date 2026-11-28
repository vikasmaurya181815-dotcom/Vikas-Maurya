package com.example.core

import androidx.compose.runtime.compositionLocalOf

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

/**
 * Bilingual English + Hindi (Devanagari) helper across the School Management Portal.
 */
fun tr(lang: AppLanguage, en: String, hi: String): String =
    if (lang == AppLanguage.HI) hi else en

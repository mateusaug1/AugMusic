package com.augustos.augmusic

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Locale

/**
 * Idioma do app (V140): English, Español, Português (Brasil) ou Sistema.
 * A preferência é salva e a troca vale na hora, sem reiniciar: [current] é um estado do Compose lido por [tr],
 * então todo texto da tela é recomposto quando o idioma muda.
 * O texto-fonte do app é em português; en/es vêm de [Translations].
 */
internal object AppLang {
    private const val PREFS = "wmusic_lang"
    private const val KEY = "pref"

    /** "system", "en", "es" ou "pt" (o que o usuário escolheu). */
    var pref by mutableStateOf("system")
        private set

    /** Idioma efetivo: "en", "es" ou "pt". */
    var current by mutableStateOf("pt")
        private set

    fun init(context: Context) {
        val saved = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "system") ?: "system"
        pref = if (saved in listOf("system", "en", "es", "pt")) saved else "system"
        current = resolve(pref)
    }

    fun set(context: Context, value: String) {
        val v = if (value in listOf("system", "en", "es", "pt")) value else "system"
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, v).apply()
        pref = v
        current = resolve(v)
    }

    /** Detecta o idioma do sistema; o que não for pt/es/en vira inglês. */
    fun systemLanguage(): String = when (Locale.getDefault().language) {
        "pt" -> "pt"
        "es" -> "es"
        else -> "en"
    }

    private fun resolve(p: String): String = if (p == "system") systemLanguage() else p

    fun locale(): Locale = when (current) {
        "pt" -> Locale.forLanguageTag("pt-BR")
        "es" -> Locale.forLanguageTag("es")
        else -> Locale.ENGLISH
    }

    fun label(p: String): String = when (p) {
        "en" -> "English"
        "es" -> "Español"
        "pt" -> "Português (Brasil)"
        else -> "Sistema"
    }
}

/** Traduz um texto da interface (fonte em português) para o idioma atual. Sem tradução, devolve o original. */
internal fun tr(text: String): String {
    val lang = AppLang.current
    if (lang == "pt" || text.isEmpty()) return text
    val idx = if (lang == "es") 1 else 0
    Translations.table[text]?.let { return it[idx] }
    for (p in Translations.patterns) {
        val m = p.regex.matchEntire(text) ?: continue
        var out = if (lang == "es") p.es else p.en
        for (i in 1 until m.groupValues.size) out = out.replace("{$i}", tr(m.groupValues[i]))
        return out
    }
    return text
}

// ------------------------------------------------------------------ cache

private fun dirSize(f: File): Long = if (f.isFile) f.length() else (f.listFiles()?.sumOf { dirSize(it) } ?: 0L)

internal fun cacheSizeBytes(context: Context): Long {
    var total = dirSize(context.cacheDir)
    context.externalCacheDir?.let { total += dirSize(it) }
    return total
}

/** Apaga os arquivos temporários do app (capas em cache, downloads parciais). Devolve os bytes liberados. */
internal fun clearAppCache(context: Context): Long {
    val before = cacheSizeBytes(context)
    runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
    runCatching { context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() } }
    return (before - cacheSizeBytes(context)).coerceAtLeast(0L)
}

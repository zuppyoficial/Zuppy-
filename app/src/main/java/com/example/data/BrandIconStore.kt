package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local preference store for the icon displayed next to the "Zuppy" wordmark.
 * Supports built-in Zuppy artwork keys or a user-selected photo copied into app-private storage.
 */
object BrandIconStore {
    private const val PREFS_NAME = "zuppy_brand_prefs"
    private const val KEY_MODE = "brand_icon_mode"
    private const val KEY_CUSTOM_VERSION = "brand_icon_version"
    private const val CUSTOM_FILE_NAME = "zuppy_brand_icon.jpg"

    const val DEFAULT_KEY = "icon"
    private const val CUSTOM_PREFIX = "custom:"
    private const val KEY_DARK_THEME = "dark_theme_enabled"

    private val _selection = MutableStateFlow(DEFAULT_KEY)
    val selection: StateFlow<String> = _selection.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_MODE, DEFAULT_KEY) ?: DEFAULT_KEY
            val file = customFile(context)
            _selection.value = if (saved.startsWith(CUSTOM_PREFIX) && file.exists()) saved else {
                if (saved.startsWith(CUSTOM_PREFIX)) DEFAULT_KEY else saved
            }
            _isDarkTheme.value = prefs.getBoolean(KEY_DARK_THEME, true)
            initialized = true
        }
    }

    fun setDarkTheme(context: Context, isDark: Boolean) {
        if (_isDarkTheme.value == isDark && initialized) return
        _isDarkTheme.value = isDark
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .apply()
    }

    fun selectPreset(context: Context, key: String) {
        val validKey = if (ZuppyMediaCatalog.drawableForKey(key) != null) key else DEFAULT_KEY
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, validKey)
            .apply()
        _selection.value = validKey
    }

    suspend fun saveCustomPhoto(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val dest = customFile(appCtx)
            val temp = File(appCtx.filesDir, "$CUSTOM_FILE_NAME.tmp")
            val input = appCtx.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Não foi possível abrir a imagem selecionada.")
            input.use { src ->
                temp.outputStream().use { out ->
                    src.copyTo(out)
                }
            }
            if (temp.length() == 0L) {
                temp.delete()
                throw IllegalStateException("Arquivo de imagem vazio.")
            }
            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val nextVersion = prefs.getLong(KEY_CUSTOM_VERSION, 0L) + 1L
            val token = "$CUSTOM_PREFIX$nextVersion"
            prefs.edit()
                .putLong(KEY_CUSTOM_VERSION, nextVersion)
                .putString(KEY_MODE, token)
                .apply()
            _selection.value = token
            token
        }
    }

    fun resolveModel(context: Context, selectionKey: String): Any {
        if (selectionKey.startsWith(CUSTOM_PREFIX)) {
            val file = customFile(context)
            if (file.exists()) {
                return "${file.toURI()}?v=${selectionKey.removePrefix(CUSTOM_PREFIX)}"
            }
        }
        return ZuppyMediaCatalog.drawableForKey(selectionKey) ?: ZuppyMediaCatalog.drawableForKey(DEFAULT_KEY)!!
    }

    private fun customFile(context: Context): File =
        File(context.applicationContext.filesDir, CUSTOM_FILE_NAME)
}

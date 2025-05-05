package com.jmiranda.td_app.presentation.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.jmiranda.td_app.R
import java.util.*


@Composable
fun LanguageSelector(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentLocale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    val currentLanguageAbbr = when (currentLocale.language) {
        "es" -> stringResource(R.string.language_spanish_abbr)
        else -> stringResource(R.string.language_english_abbr)
    }
    val currentLanguageFull = when (currentLocale.language) {
        "es" -> stringResource(R.string.language_spanish)
        else -> stringResource(R.string.language_english)
    }
    var expanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val buttonWidth = 48.dp // Ancho fijo para el botón

    Box(
        modifier = modifier.width(buttonWidth),
        contentAlignment = Alignment.Center
    ) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.width(buttonWidth),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = currentLanguageAbbr,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(
                x = with(density) { buttonWidth - 120.dp }, // Alinear a la derecha del botón
                y = 0.dp
            )
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language_english)) },
                onClick = {
                    changeLanguage(context, "en")
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language_spanish)) },
                onClick = {
                    changeLanguage(context, "es")
                    expanded = false
                }
            )
        }
    }
}

private fun changeLanguage(context: Context, languageCode: String) {
    // Crear un Locale usando Locale.Builder
    val locale = Locale.Builder().setLanguage(languageCode).build()

    // Guardar el idioma en SharedPreferences
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("language", languageCode).apply()

    // Establecer el idioma de la aplicación usando AppCompatDelegate
    val localeList = LocaleListCompat.create(locale)
    AppCompatDelegate.setApplicationLocales(localeList)

    // Forzar la recreación de la actividad para reflejar el cambio de idioma
    val activity = context.findActivity()
    activity?.recreate()
}

// Utilidad para encontrar la actividad desde el contexto
private fun Context.findActivity(): Activity? {
    var currentContext = this
    while (currentContext is ContextWrapper) {
        if (currentContext is Activity) {
            return currentContext
        }
        currentContext = currentContext.baseContext
    }
    return null
}
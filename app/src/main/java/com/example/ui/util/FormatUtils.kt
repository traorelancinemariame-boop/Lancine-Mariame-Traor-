package com.example.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.R
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val frenchLocale = Locale.forLanguageTag("fr-FR")

fun formatRentEur(amount: Int): String {
    val formatter = NumberFormat.getIntegerInstance(frenchLocale)
    return "${formatter.format(amount)} €"
}

fun formatTimeShort(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm", frenchLocale)
    return sdf.format(Date(timestamp))
}

fun formatDateFrench(timestamp: Long): String {
    val sdf = SimpleDateFormat("EEE d MMM", frenchLocale)
    return sdf.format(Date(timestamp)).replaceFirstChar { it.uppercaseChar() }
}

fun formatDateLongFrench(timestamp: Long): String {
    val sdf = SimpleDateFormat("d MMMM yyyy", frenchLocale)
    return sdf.format(Date(timestamp))
}

fun formatRelativeTimestamp(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val min = 60_000L
    val hour = 3_600_000L
    val day = 86_400_000L
    return when {
        diff < min -> "À l’instant"
        diff < hour -> "Il y a ${diff / min} min"
        diff < day -> formatTimeShort(timestamp)
        diff < 2 * day -> "Hier"
        else -> SimpleDateFormat("d MMM", frenchLocale).format(Date(timestamp))
    }
}

fun resolvePropertyImageModel(imageRef: String): Any {
    return when (imageRef) {
        "img_apt_paris" -> R.drawable.img_apt_paris
        "img_villa_lyon" -> R.drawable.img_villa_lyon
        "img_studio_bordeaux" -> R.drawable.img_studio_bordeaux
        "img_duplex_nice" -> R.drawable.img_duplex_nice
        else -> {
            val file = File(imageRef)
            if (file.exists()) file else R.drawable.img_apt_paris
        }
    }
}

@Composable
fun previewPlaceholderFor(model: Any) = if (LocalInspectionMode.current && model is Int) {
    painterResource(model)
} else {
    null
}

package com.personal.blocker

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Colours and fonts from the dark mockup. */
object C {
    val ink = Color(0xFF111312)
    val bg = Color(0xFF121413)
    val surf = Color(0xFF191B1A)
    val card = Color(0xFF202322)
    val tile = Color(0xFF2D302E)
    val well = Color(0xFF0D0E0D)
    val line = Color(0xFF2B2E2C)
    val line2 = Color(0xFF3A3D3B)
    val edge = Color(0xFF7F837D)
    val tx = Color(0xFFF3F1EB)
    val tx2 = Color(0xFFD2CFC7)
    val mut = Color(0xFFA6A9A2)
    val v = Color(0xFFFF5A32)
    val vSoft = Color(0xFFFF9C80)
    val vTint = Color(0xFF2B1711)
    val okBg = Color(0xFF13261A)
    val okLine = Color(0xFF3F9160)
    val okInk = Color(0xFFA2E4B6)
}

object F {
    val sans = FontFamily(
        Font(R.font.archivo_regular, FontWeight.Normal),
        Font(R.font.archivo_semibold, FontWeight.SemiBold),
        Font(R.font.archivo_semibold, FontWeight.Bold),
    )
    val wide = FontFamily(Font(R.font.archivo_wide_heavy, FontWeight.ExtraBold))
    val mono = FontFamily(Font(R.font.jetbrains_mono_medium, FontWeight.Medium))
}

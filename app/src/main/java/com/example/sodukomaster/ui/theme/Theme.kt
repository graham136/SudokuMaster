package com.example.sodukomaster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

/** Board colours that Material's colour scheme has no role for. */
class BoardColors(
    val thickLine: Color,
    val thinLine: Color,
    val cageLine: Color,
    val related: Color,
    val sameNumber: Color,
    val selected: Color,
    val diagonal: Color,
    val error: Color,
    val onError: Color,
    val hint: Color,
    val onHint: Color,
    val hintPattern: Color
)

private val LightBoardColors = BoardColors(
    thickLine = Color.Black,
    thinLine = Color(0xFFBDBDBD),
    cageLine = Color(0xFF616161),
    related = Color(0xFFECE6F0),
    sameNumber = Color(0xFFC9B8F0),
    selected = Color(0xFFB39DDB),
    diagonal = Color(0xFFE3F2FD),
    error = Color(0xFFFFCDD2),
    onError = Color(0xFFC62828),
    hint = Color(0xFFA5D6A7),
    onHint = Color(0xFF1B5E20),
    hintPattern = Color(0xFFE0F2D9)
)

private val DarkBoardColors = BoardColors(
    thickLine = Color(0xFFCAC4D0),
    thinLine = Color(0xFF4A4650),
    cageLine = Color(0xFFAAA4B0),
    related = Color(0xFF2A2731),
    sameNumber = Color(0xFF4F3F7D),
    selected = Color(0xFF6650A4),
    diagonal = Color(0xFF1B2B3A),
    error = Color(0xFF6B1F24),
    onError = Color(0xFFFFB4AB),
    hint = Color(0xFF2E6B33),
    onHint = Color(0xFFC8F5CA),
    hintPattern = Color(0xFF223B25)
)

val LocalBoardColors = staticCompositionLocalOf { LightBoardColors }

@Composable
fun SodukoMasterTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBoardColors provides if (darkTheme) DarkBoardColors else LightBoardColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}

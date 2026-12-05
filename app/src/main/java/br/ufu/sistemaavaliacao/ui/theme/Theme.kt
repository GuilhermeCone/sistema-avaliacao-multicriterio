package br.ufu.sistemaavaliacao.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Somente tema claro e sem dynamic color: a identidade visual é fixa (protótipo Figma).
private val EsquemaClaro = lightColorScheme(
    primary = RoxoEscuro,
    onPrimary = Branco,
    secondary = RoxoAcinzentado,
    onSecondary = Branco,
    secondaryContainer = LilasClaro,
    onSecondaryContainer = RoxoEscuro,
    background = Branco,
    onBackground = RoxoEscuro,
    surface = Branco,
    onSurface = RoxoEscuro,
    surfaceVariant = LilasClaro,
    onSurfaceVariant = RoxoEscuro,
    outline = RoxoAcinzentado
)

@Composable
fun SistemaAvaliacaoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaClaro,
        typography = Typography,
        content = content
    )
}

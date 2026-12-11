package com.leadsimoveis.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Cores {
    val Azul = Color(0xFF1D4ED8)
    val AzulClaro = Color(0xFFE8EEFF)
    val AzulEscuro = Color(0xFF0F1E4A)
    val Barra = Color(0xFF14161C)
    val Fundo = Color(0xFFF3F5FA)
    val Cartao = Color.White
    val Texto = Color(0xFF0F172A)
    val Suave = Color(0xFF64748B)
    val Linha = Color(0xFFE5E9F2)
    val Verde = Color(0xFF16A34A)
    val VerdeClaro = Color(0xFFDCFCE7)
    val WhatsApp = Color(0xFF25D366)
    val Vermelho = Color(0xFFE11D48)
    val VermelhoClaro = Color(0xFFFFE4E6)
    val Ambar = Color(0xFFD97706)
    val AmbarClaro = Color(0xFFFEF3C7)
    val Violeta = Color(0xFF7C3AED)
    val VioletaClaro = Color(0xFFEDE9FE)
}

data class Fase(val id: String, val nome: String, val descricao: String, val cor: Color, val fundo: Color)

val FASES = listOf(
    Fase("pendente", "Pendente", "Ainda não chamei", Color(0xFF64748B), Color(0xFFEEF2F6)),
    Fase("em_conversa", "Em conversa", "Conversa andando", Color(0xFF0284C7), Color(0xFFE0F2FE)),
    Fase("cutucar", "Cutucar", "Não respondeu", Color(0xFFD97706), Color(0xFFFEF3C7)),
    Fase("oportunidade", "Oportunidade", "Cutucado e não agendou", Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    Fase("agendado", "Agendado", "Visita marcada", Color(0xFF059669), Color(0xFFD1FAE5)),
    Fase("nao_compareceu", "Não compareceu", "Faltou à visita", Color(0xFFE11D48), Color(0xFFFFE4E6)),
    Fase("compareceu", "Compareceu", "Finalizado", Color(0xFF0D9488), Color(0xFFCCFBF1)),
)

fun fase(id: String?): Fase = FASES.firstOrNull { it.id == id } ?: FASES[0]

private val tipografia = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Cores.Texto),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, color = Cores.Texto),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Cores.Texto),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Cores.Texto),
    bodyLarge = TextStyle(fontSize = 16.sp, color = Cores.Texto),
    bodyMedium = TextStyle(fontSize = 14.sp, color = Cores.Texto),
    bodySmall = TextStyle(fontSize = 12.sp, color = Cores.Suave),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun TemaLeads(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cores.Azul,
            onPrimary = Color.White,
            primaryContainer = Cores.AzulClaro,
            onPrimaryContainer = Cores.AzulEscuro,
            secondary = Cores.AzulEscuro,
            background = Cores.Fundo,
            surface = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color.White,
            onSurface = Cores.Texto,
            onSurfaceVariant = Cores.Suave,
            outline = Cores.Linha,
            outlineVariant = Cores.Linha,
            error = Cores.Vermelho,
        ),
        typography = tipografia,
        content = conteudo,
    )
}

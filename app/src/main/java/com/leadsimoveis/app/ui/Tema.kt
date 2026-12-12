package com.leadsimoveis.app.ui

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Tema escolhido (escuro ou claro). Fica salvo no celular e na conta (o site usa o mesmo). */
object TemaApp {
    var escuro by mutableStateOf(true)
        private set

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    fun carregar(ctx: Context) {
        escuro = prefs(ctx).getString("tema", "escuro") != "claro"
    }

    fun aplicar(ctx: Context, novo: Boolean) {
        escuro = novo
        prefs(ctx).edit().putString("tema", if (novo) "escuro" else "claro").apply()
    }
}

private fun c(claro: Long, escuro: Long) = if (TemaApp.escuro) Color(escuro) else Color(claro)

/** Cores do app: cada uma tem a versão clara e a escura (iguais às do site). */
object Cores {
    val Azul get() = c(0xFF1D4ED8, 0xFF3B82F6)
    val AzulClaro get() = c(0xFFE8EEFF, 0x2E3B82F6)
    val AzulEscuro get() = c(0xFF0F1E4A, 0xFFBFDBFE)
    val Barra get() = c(0xFF14161C, 0xFF262A35)
    val Fundo get() = c(0xFFF3F5FA, 0xFF0F1116)
    val Cartao get() = c(0xFFFFFFFF, 0xFF1B1E26)
    val Texto get() = c(0xFF0F172A, 0xFFEDEFF4)
    val Suave get() = c(0xFF64748B, 0xFF9AA0AC)
    val Linha get() = c(0xFFE5E9F2, 0xFF2A2E38)
    val Verde get() = c(0xFF16A34A, 0xFF16A34A)
    val VerdeClaro get() = c(0xFFDCFCE7, 0x2E22C55E)
    val VerdeTexto get() = c(0xFF065F46, 0xFF6EE7B7)
    val WhatsApp = Color(0xFF25D366)
    val Vermelho get() = c(0xFFE11D48, 0xFFF43F5E)
    val VermelhoClaro get() = c(0xFFFFE4E6, 0x2EF43F5E)
    val Ambar get() = c(0xFFD97706, 0xFFF59E0B)
    val AmbarClaro get() = c(0xFFFEF3C7, 0x2EF59E0B)
    val AmbarTexto get() = c(0xFF78350F, 0xFFFCD34D)
    val Violeta get() = c(0xFF7C3AED, 0xFF8B5CF6)
    val VioletaClaro get() = c(0xFFEDE9FE, 0x2E8B5CF6)
    val Cinza get() = c(0xFFEEF2F6, 0x2E94A3B8)
    val BalaoMeu get() = c(0xFFD9FDD3, 0xFF134D37)
    /** Texto em cima de um fundo colorido forte (chip de fase selecionado). */
    val SobreCor get() = c(0xFFFFFFFF, 0xFF0F1116)
}

class Fase(
    val id: String,
    val nome: String,
    val descricao: String,
    private val corClara: Long,
    private val fundoClaro: Long,
    private val corEscura: Long,
    private val fundoEscuro: Long,
) {
    val cor get() = c(corClara, corEscura)
    val fundo get() = c(fundoClaro, fundoEscuro)
}

val FASES = listOf(
    Fase("pendente", "Pendente", "Ainda não chamei", 0xFF64748B, 0xFFEEF2F6, 0xFFCBD5E1, 0x2E94A3B8),
    Fase("em_conversa", "Em conversa", "Conversa andando", 0xFF0284C7, 0xFFE0F2FE, 0xFF7DD3FC, 0x2E0EA5E9),
    Fase("cutucar", "Cutucar", "Não respondeu", 0xFFD97706, 0xFFFEF3C7, 0xFFFCD34D, 0x2EF59E0B),
    Fase("oportunidade", "Oportunidade", "Cutucado e não agendou", 0xFF7C3AED, 0xFFEDE9FE, 0xFFC4B5FD, 0x2E8B5CF6),
    Fase("agendado", "Agendado", "Visita marcada", 0xFF059669, 0xFFD1FAE5, 0xFF6EE7B7, 0x2E10B981),
    Fase("nao_compareceu", "Não compareceu", "Faltou à visita", 0xFFE11D48, 0xFFFFE4E6, 0xFFFDA4AF, 0x2EF43F5E),
    Fase("compareceu", "Compareceu", "Finalizado", 0xFF0D9488, 0xFFCCFBF1, 0xFF5EEAD4, 0x2E14B8A6),
)

fun fase(id: String?): Fase = FASES.firstOrNull { it.id == id } ?: FASES[0]

private fun tipografia() = Typography(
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
    val escuro = TemaApp.escuro
    val cores = if (escuro) {
        darkColorScheme(
            primary = Cores.Azul, onPrimary = Color.White, primaryContainer = Cores.AzulClaro, onPrimaryContainer = Cores.AzulEscuro,
            secondary = Cores.AzulEscuro, background = Cores.Fundo, onBackground = Cores.Texto,
            surface = Cores.Cartao, surfaceContainerLowest = Cores.Cartao, surfaceContainerLow = Cores.Cartao, surfaceContainer = Cores.Cartao,
            surfaceContainerHigh = Cores.Cartao, surfaceContainerHighest = Color(0xFF262A35), surfaceVariant = Color(0xFF262A35),
            onSurface = Cores.Texto, onSurfaceVariant = Cores.Suave, outline = Cores.Linha, outlineVariant = Cores.Linha, error = Cores.Vermelho,
        )
    } else {
        lightColorScheme(
            primary = Cores.Azul, onPrimary = Color.White, primaryContainer = Cores.AzulClaro, onPrimaryContainer = Cores.AzulEscuro,
            secondary = Cores.AzulEscuro, background = Cores.Fundo, onBackground = Cores.Texto,
            surface = Cores.Cartao, surfaceContainerLow = Cores.Cartao, surfaceContainer = Cores.Cartao, surfaceContainerHigh = Cores.Cartao,
            onSurface = Cores.Texto, onSurfaceVariant = Cores.Suave, outline = Cores.Linha, outlineVariant = Cores.Linha, error = Cores.Vermelho,
        )
    }
    MaterialTheme(colorScheme = cores, typography = tipografia(), content = conteudo)
}

package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.iniciais

/** Ações globais do app (mensagens rápidas, navegação, erros de login). */
interface AcoesApp {
    fun mostrar(texto: String)
    fun ir(tela: Tela)
    fun voltar()
    fun tratarErro(e: Throwable)
}

val LocalApp = compositionLocalOf<AcoesApp> { error("AcoesApp não definido") }

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    aoClicar: (() -> Unit)? = null,
    espaco: Dp = 16.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier
        .fillMaxWidth()
        .shadow(1.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
        .clip(RoundedCornerShape(22.dp))
        .background(Cores.Cartao)
    Column(
        modifier = (if (aoClicar != null) base.clickable { aoClicar() } else base).padding(espaco),
        content = conteudo,
    )
}

@Composable
fun Etiqueta(texto: String, cor: Color, fundo: Color, modifier: Modifier = Modifier, ponto: Boolean = true) {
    Row(
        modifier = modifier.clip(CircleShape).background(fundo).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ponto) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(cor))
            Spacer(Modifier.width(6.dp))
        }
        Text(texto, color = cor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun EtiquetaFase(id: String?, modifier: Modifier = Modifier) {
    val f = fase(id)
    Etiqueta(f.nome, f.cor, f.fundo, modifier)
}

@Composable
fun Avatar(nome: String, cor: Color, fundo: Color, tamanho: Dp = 46.dp) {
    Box(
        modifier = Modifier.size(tamanho).clip(CircleShape).background(fundo),
        contentAlignment = Alignment.Center,
    ) {
        Text(iniciais(nome), color = cor, fontWeight = FontWeight.Bold, fontSize = (tamanho.value * 0.36f).sp)
    }
}

@Composable
fun CabecalhoTela(titulo: String, subtitulo: String? = null, acoes: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodySmall)
            Text(titulo, style = MaterialTheme.typography.headlineLarge)
        }
        acoes()
    }
}

@Composable
fun BarraVoltar(titulo: String, aoVoltar: () -> Unit, acoes: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
        Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        acoes()
    }
}

@Composable
fun Carregando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Cores.Azul) }
}

@Composable
fun ErroTela(mensagem: String, aoTentar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Cores.Vermelho, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(mensagem, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = aoTentar, shape = RoundedCornerShape(14.dp)) { Text("Tentar de novo") }
    }
}

@Composable
fun Vazio(icone: ImageVector, titulo: String, texto: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(Cores.AzulClaro), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = null, tint = Cores.Azul, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Cores.Suave, textAlign = TextAlign.Center)
    }
}

/** Botão redondo com rótulo embaixo (ações rápidas do lead). */
@Composable
fun BotaoRedondo(icone: ImageVector, rotulo: String, cor: Color, fundo: Color, habilitado: Boolean = true, aoClicar: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = habilitado) { aoClicar() }.padding(6.dp),
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(if (habilitado) fundo else Cores.Linha),
            contentAlignment = Alignment.Center,
        ) { Icon(icone, contentDescription = rotulo, tint = if (habilitado) cor else Cores.Suave) }
        Spacer(Modifier.height(6.dp))
        Text(rotulo, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Cores.Texto, maxLines = 1)
    }
}

@Composable
fun BotaoCheio(texto: String, cor: Color = Cores.Azul, modifier: Modifier = Modifier, habilitado: Boolean = true, aoClicar: () -> Unit) {
    Button(
        onClick = aoClicar,
        enabled = habilitado,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = cor, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { Text(texto, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun BotaoContorno(texto: String, cor: Color = Cores.Texto, modifier: Modifier = Modifier, habilitado: Boolean = true, aoClicar: () -> Unit) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Cores.Linha, RoundedCornerShape(14.dp))
            .background(Cores.Cartao)
            .clickable(enabled = habilitado) { aoClicar() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, fontWeight = FontWeight.SemiBold, color = if (habilitado) cor else Cores.Suave, fontSize = 14.sp) }
}

@Composable
fun LinhaInfo(rotulo: String, valor: String?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Text(rotulo, color = Cores.Suave, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(valor?.ifBlank { null } ?: "—", fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.weight(1.3f))
    }
}

@Composable
fun TituloSecao(texto: String, modifier: Modifier = Modifier) {
    Text(texto.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Cores.Suave, letterSpacing = 0.8.sp, modifier = modifier)
}

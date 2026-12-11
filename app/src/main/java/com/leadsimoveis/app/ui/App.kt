package com.leadsimoveis.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.ApiErro
import kotlinx.coroutines.launch

/** Telas do app. As quatro primeiras são abas do menu flutuante. */
sealed interface Tela {
    data object Inicio : Tela
    data object Avisos : Tela
    data object Fila : Tela
    data object Mais : Tela
    data class Lead(val id: String) : Tela
    data class FormLead(val id: String?, val telefone: String? = null, val nome: String? = null) : Tela
    data object Campanhas : Tela
    data object RegioesPropostas : Tela
    data object Configuracoes : Tela
}

private val ABAS = setOf(Tela.Inicio, Tela.Avisos, Tela.Fila, Tela.Mais)

/** Ponto de entrada da interface: login ou o app com menu flutuante. */
@Composable
fun AppLeads(logado: Boolean, telaInicial: Tela?, aoEntrar: () -> Unit, aoSair: () -> Unit, erroLogin: String?) {
    TemaLeads {
        if (!logado) TelaLogin(erro = erroLogin, aoEntrar = aoEntrar)
        else Principal(telaInicial, aoSair)
    }
}

@Composable
private fun Principal(telaInicial: Tela?, aoSair: () -> Unit) {
    val pilha = remember { mutableStateListOf<Tela>(Tela.Inicio) }
    val snack = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()
    var avisosAbertos by remember { mutableIntStateOf(0) }
    var atualizar by remember { mutableIntStateOf(0) }

    LaunchedEffect(telaInicial) {
        if (telaInicial != null && telaInicial != pilha.lastOrNull()) {
            if (telaInicial in ABAS) { pilha.clear(); pilha.add(telaInicial) } else pilha.add(telaInicial)
        }
    }

    val acoes = remember {
        object : AcoesApp {
            override fun mostrar(texto: String) {
                escopo.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(texto) }
            }
            override fun ir(tela: Tela) {
                if (tela in ABAS) { pilha.clear(); pilha.add(tela) } else pilha.add(tela)
            }
            override fun voltar() {
                if (pilha.size > 1) pilha.removeAt(pilha.lastIndex)
            }
            override fun tratarErro(e: Throwable) {
                if (e is ApiErro && (e.semLogin || e.semAcesso)) aoSair()
                mostrar(e.message ?: "Algo deu errado. Tente de novo.")
            }
        }
    }

    val atual = pilha.last()
    BackHandler(enabled = pilha.size > 1 || atual != Tela.Inicio) {
        if (pilha.size > 1) acoes.voltar() else acoes.ir(Tela.Inicio)
    }

    CompositionLocalProvider(LocalApp provides acoes) {
        Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
            when (val t = atual) {
                Tela.Inicio -> TelaInicio(aoContarAvisos = { avisosAbertos = it }, chave = atualizar)
                Tela.Avisos -> TelaAvisos(aoContarAvisos = { avisosAbertos = it })
                Tela.Fila -> TelaFila()
                Tela.Mais -> TelaMais(aoSair = aoSair)
                is Tela.Lead -> TelaLead(t.id)
                is Tela.FormLead -> TelaFormLead(t.id, t.telefone, t.nome, aoSalvar = { lead ->
                    pilha.removeAt(pilha.lastIndex)
                    if (t.id == null) pilha.add(Tela.Lead(lead.id))
                    atualizar++
                })
                Tela.Campanhas -> TelaCampanhas()
                Tela.RegioesPropostas -> TelaRegioesPropostas()
                Tela.Configuracoes -> TelaConfiguracoes()
            }

            AnimatedVisibility(
                visible = atual in ABAS,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                MenuFlutuante(atual = atual, avisos = avisosAbertos, aoEscolher = { acoes.ir(it) }, aoNovo = { acoes.ir(Tela.FormLead(null)) })
            }

            SnackbarHost(
                hostState = snack,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (atual in ABAS) 96.dp else 16.dp),
            ) { dados ->
                Snackbar(snackbarData = dados, containerColor = Cores.Barra, contentColor = Color.White, shape = RoundedCornerShape(16.dp))
            }
        }
    }
}

@Composable
private fun MenuFlutuante(atual: Tela, avisos: Int, aoEscolher: (Tela) -> Unit, aoNovo: () -> Unit) {
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(68.dp)
            .shadow(18.dp, RoundedCornerShape(34.dp), ambientColor = Color(0x55000000), spotColor = Color(0x55000000))
            .clip(RoundedCornerShape(34.dp))
            .background(Cores.Barra)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemMenu(Icons.Rounded.Home, "Início", atual == Tela.Inicio) { aoEscolher(Tela.Inicio) }
        ItemMenu(Icons.Rounded.Notifications, "Avisos", atual == Tela.Avisos, contador = avisos) { aoEscolher(Tela.Avisos) }
        Box(
            Modifier.size(50.dp).clip(CircleShape).background(Cores.Azul).clickable { aoNovo() },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, contentDescription = "Novo lead", tint = Color.White, modifier = Modifier.size(28.dp)) }
        ItemMenu(Icons.AutoMirrored.Rounded.Send, "Fila", atual == Tela.Fila) { aoEscolher(Tela.Fila) }
        ItemMenu(Icons.Rounded.Menu, "Mais", atual == Tela.Mais) { aoEscolher(Tela.Mais) }
    }
}

@Composable
private fun ItemMenu(icone: ImageVector, rotulo: String, selecionado: Boolean, contador: Int = 0, aoClicar: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 60.dp, height = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selecionado) Color(0x26FFFFFF) else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { aoClicar() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = rotulo, tint = if (selecionado) Color.White else Color(0xB3FFFFFF), modifier = Modifier.size(26.dp))
        if (contador > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 4.dp).size(18.dp).clip(CircleShape).background(Color(0xFFFF3B5C)),
                contentAlignment = Alignment.Center,
            ) { Text(if (contador > 9) "9+" else "$contador", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

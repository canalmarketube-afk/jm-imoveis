package com.leadsimoveis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.Sessao
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.Repo
import kotlinx.coroutines.launch

@Composable
fun TelaMais(aoSair: () -> Unit) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    var dados by remember { mutableStateOf(Repo.ultimoInicio) }
    var confirmarSaida by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try { dados = Repo.inicio() } catch (e: Exception) { if (dados == null) app.tratarErro(e) }
    }

    val versao = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CabecalhoTela("Mais")
        val d = dados
        Column(Modifier.padding(horizontal = 16.dp)) {
            Cartao {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(d?.nome?.ifBlank { null } ?: d?.email ?: "?", Color.White, Cores.Azul, tamanho = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d?.nome?.ifBlank { null } ?: "Sua conta", style = MaterialTheme.typography.titleMedium)
                        Text(d?.email ?: "", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (d != null) {
                val r = d.painel.robo
                Cartao {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Robô do WhatsApp", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        PilulaRobo(r)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinhaInfo("Último sinal", r.ultimoContato?.let { "${Datas.curta(it)} (${Datas.relativo(it)})" })
                    LinhaInfo("Situação", r.status)
                    LinhaInfo("Na fila agora", "${d.painel.naFila}")
                    LinhaInfo("Enviadas hoje", "${d.painel.enviadosHoje} de ${r.limiteDia}")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "O robô fica no PC, escondido ao lado do relógio. Pelo ícone dele você liga, para ou reconecta o WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Cartao(espaco = 6.dp) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Cores.Azul.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = Cores.Azul)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tema escuro", style = MaterialTheme.typography.titleSmall)
                        Text("Vale no app e no site", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = TemaApp.escuro,
                        onCheckedChange = { novo ->
                            TemaApp.aplicar(ctx, novo)
                            escopo.launch {
                                try {
                                    Repo.salvarTema(novo)
                                } catch (e: Exception) {
                                    app.mostrar("Não consegui salvar o tema na sua conta. Vale só neste celular por enquanto.")
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Cores.Azul),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Cartao(espaco = 6.dp) {
                ItemMais(Icons.Rounded.Campaign, "Campanhas", "Tráfego pago", Cores.Azul) { app.ir(Tela.Campanhas) }
                Divisor()
                ItemMais(Icons.Rounded.Place, "Regiões e propostas", "O que vai em cada oportunidade", Cores.Violeta) { app.ir(Tela.RegioesPropostas) }
                Divisor()
                ItemMais(Icons.Rounded.Settings, "Configurações", "Prazos e mensagens automáticas", Cores.Ambar) { app.ir(Tela.Configuracoes) }
                Divisor()
                ItemMais(Icons.Rounded.Language, "Abrir no computador", "Para anexar imagem ou PDF nas propostas", Cores.Verde) {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Sessao.BASE)))
                }
            }
            Spacer(Modifier.height(12.dp))
            Cartao(espaco = 6.dp) {
                ItemMais(Icons.AutoMirrored.Rounded.Logout, "Sair da conta", null, Cores.Vermelho, seta = false) { confirmarSaida = true }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Leads Imóveis" + if (versao.isNotEmpty()) " · versão $versao" else "",
                fontSize = 12.sp,
                color = Cores.Suave,
                modifier = Modifier.fillMaxWidth().padding(bottom = 130.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            containerColor = Cores.Cartao,
            title = { Text("Sair da conta?") },
            text = { Text("Você para de receber os avisos neste celular até entrar de novo.") },
            confirmButton = {
                TextButton(onClick = { confirmarSaida = false; aoSair() }) { Text("Sair", color = Cores.Vermelho, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Divisor() = HorizontalDivider(Modifier.padding(start = 62.dp), color = Cores.Linha)

@Composable
fun ItemMais(icone: ImageVector, titulo: String, sub: String?, cor: Color, seta: Boolean = true, aoClicar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { aoClicar() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(cor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = null, tint = cor)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = if (seta) Cores.Texto else cor)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall)
        }
        if (seta) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Cores.Suave)
    }
}

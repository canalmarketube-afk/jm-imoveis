package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.DadosGrupo
import com.leadsimoveis.app.dados.Repo
import kotlinx.coroutines.launch

/** "Enviar agendamento para o grupo": confere/completa os dados e o robô manda no grupo (ex.: MKT). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FolhaGrupoAgendamento(leadId: String, aoFechar: () -> Unit, aoEnviar: () -> Unit) {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    val campos = remember { mutableStateMapOf<String, String>() }
    var opcoes by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var enviadoEm by remember { mutableStateOf<String?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var enviando by remember { mutableStateOf(false) }

    LaunchedEffect(leadId) {
        try {
            val d = Repo.dadosGrupo(leadId)
            campos.putAll(d.campos)
            opcoes = d.opcoes
            enviadoEm = d.enviadoEm
        } catch (e: Exception) {
            app.tratarErro(e)
            aoFechar()
        } finally {
            carregando = false
        }
    }

    ModalBottomSheet(onDismissRequest = aoFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Cores.Cartao) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Enviar agendamento para o grupo", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Confira e complete os dados. O robô manda no grupo do seu WhatsApp." +
                    (enviadoEm?.let { " Já enviado em ${Datas.curta(it)}." } ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
            if (carregando) {
                Carregando(Modifier.height(160.dp))
            } else {
                val set = { k: String -> { v: String -> campos[k] = v } }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoGrupo("Data", campos["data"] ?: "", set("data"), Modifier.weight(1f))
                    CampoGrupo("Horário", campos["horario"] ?: "", set("horario"), Modifier.weight(1f))
                }
                CampoGrupo("Endereço", campos["endereco"] ?: "", set("endereco"), opcoes = opcoes["endereco"].orEmpty())
                CampoGrupo("Nome", campos["nome"] ?: "", set("nome"), capitalizar = true)
                CampoGrupo("Telefone", campos["telefone"] ?: "", set("telefone"), teclado = KeyboardType.Phone)
                CampoGrupo("Mídia", campos["midia"] ?: "", set("midia"), opcoes = opcoes["midia"].orEmpty())
                CampoGrupo("Agente", campos["agente"] ?: "", set("agente"), opcoes = opcoes["agente"].orEmpty(), capitalizar = true)
                CampoGrupo("Grupo do WhatsApp", campos["grupo"] ?: "", set("grupo"), opcoes = opcoes["grupo"].orEmpty())

                TituloSecao("Prévia")
                Text(
                    DadosGrupo.montarMensagem(campos),
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF144D37)).padding(14.dp),
                )
                val faltando = DadosGrupo.CAMPOS.any { (campos[it] ?: "").isBlank() }
                if (faltando) Text("Preencha todos os campos para enviar.", fontSize = 12.sp, color = Cores.Ambar)
                BotaoCheio(
                    if (enviando) "Enviando..." else "Enviar para o grupo",
                    Cores.Azul,
                    Modifier.fillMaxWidth(),
                    !enviando && !faltando,
                ) {
                    escopo.launch {
                        enviando = true
                        try {
                            Repo.enviarGrupo(leadId, campos.toMap())
                            app.mostrar("Agendamento na fila. O robô manda no grupo ${campos["grupo"]} em instantes.")
                            aoEnviar()
                        } catch (e: Exception) {
                            app.tratarErro(e)
                        } finally {
                            enviando = false
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CampoGrupo(
    rotulo: String,
    valor: String,
    aoMudar: (String) -> Unit,
    modifier: Modifier = Modifier,
    opcoes: List<String> = emptyList(),
    teclado: KeyboardType = KeyboardType.Text,
    capitalizar: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = valor,
            onValueChange = aoMudar,
            label = { Text(rotulo) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = teclado, capitalization = if (capitalizar) KeyboardCapitalization.Words else KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Cores.Cartao,
                unfocusedContainerColor = Cores.Cartao,
                unfocusedBorderColor = Cores.Linha,
                focusedBorderColor = Cores.Azul,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        val sugestoes = opcoes.filter { it != valor }.take(4)
        if (sugestoes.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sugestoes.forEach { o ->
                    Box(
                        Modifier.clip(CircleShape).border(1.dp, Cores.Linha, CircleShape).background(Cores.Fundo)
                            .clickable { aoMudar(o) }.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(o, fontSize = 12.sp, color = Cores.Suave, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

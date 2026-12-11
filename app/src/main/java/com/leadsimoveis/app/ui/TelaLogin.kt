package com.leadsimoveis.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.R

@Composable
fun TelaLogin(erro: String?, aoEntrar: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Cores.AzulEscuro, Cores.Azul))),
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.padding(top = 48.dp)) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)),
                )
                Spacer(Modifier.height(28.dp))
                Text("Leads Imóveis", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Seus clientes, o funil e o robô do WhatsApp na palma da mão.",
                    color = Color(0xCCFFFFFF),
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                )
                Spacer(Modifier.height(36.dp))
                Destaque(Icons.Rounded.NotificationsActive, "Avisos na hora de cutucar, mandar proposta e confirmar visita")
                Destaque(Icons.Rounded.TouchApp, "Responda pelo próprio aviso: o robô envia pelo WhatsApp do PC")
                Destaque(Icons.Rounded.Dashboard, "Funil completo, cadastro de leads e fila de envios")
            }
            Column {
                if (erro != null) {
                    Text(
                        erro,
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x33FF3B5C)).padding(12.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Box(
                    Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .then(Modifier.padding(0.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.TextButton(onClick = aoEntrar, modifier = Modifier.fillMaxSize()) {
                        Text("Entrar", color = Cores.Azul, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Abre o navegador para você entrar com a sua conta. Depois toque em “Voltar para o app”.",
                    color = Color(0xB3FFFFFF),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Destaque(icone: ImageVector, texto: String) {
    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x26FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(14.dp))
        Text(texto, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp)
    }
}

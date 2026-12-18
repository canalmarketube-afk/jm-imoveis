package com.leadsimoveis.app.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val VELOCIDADES = listOf(1f, 1.5f, 2f)

private fun tempo(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** Player de áudio no estilo do WhatsApp (play/pausa, barra de progresso e velocidade 1x/1,5x/2x). */
@Composable
fun PlayerAudio(url: String, duracaoSeg: Int) {
    val ctx = LocalContext.current
    val player = remember(url) { arrayOfNulls<MediaPlayer>(1) }
    var tocando by remember(url) { mutableStateOf(false) }
    var preparando by remember(url) { mutableStateOf(false) }
    var posicao by remember(url) { mutableIntStateOf(0) }
    var total by remember(url) { mutableIntStateOf(duracaoSeg * 1000) }
    var velocidade by remember(url) { mutableFloatStateOf(1f) }

    DisposableEffect(url) {
        onDispose {
            player[0]?.release()
            player[0] = null
        }
    }
    LaunchedEffect(tocando) {
        while (tocando) {
            player[0]?.let { runCatching { posicao = it.currentPosition } }
            delay(200)
        }
    }

    fun aplicarVelocidade(mp: MediaPlayer) {
        runCatching { mp.playbackParams = mp.playbackParams.setSpeed(velocidade) }
    }

    fun alternar() {
        if (preparando) return
        val mp = player[0]
        if (mp != null) {
            if (mp.isPlaying) {
                mp.pause()
                tocando = false
            } else {
                mp.start()
                aplicarVelocidade(mp)
                tocando = true
            }
            return
        }
        preparando = true
        val novo = MediaPlayer()
        novo.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build(),
        )
        novo.setOnPreparedListener {
            preparando = false
            if (it.duration > 0) total = it.duration
            it.start()
            aplicarVelocidade(it)
            tocando = true
        }
        novo.setOnCompletionListener {
            tocando = false
            posicao = 0
            runCatching { it.seekTo(0) }
        }
        novo.setOnErrorListener { mpErro, _, _ ->
            preparando = false
            tocando = false
            Toast.makeText(ctx, "Não consegui tocar o áudio. Abra o lead de novo.", Toast.LENGTH_SHORT).show()
            mpErro.release()
            player[0] = null
            true
        }
        try {
            novo.setDataSource(url)
            player[0] = novo
            novo.prepareAsync()
        } catch (e: Exception) {
            preparando = false
            novo.release()
            Toast.makeText(ctx, "Não consegui tocar o áudio.", Toast.LENGTH_SHORT).show()
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(240.dp).padding(vertical = 2.dp)) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Cores.Verde).clickable { alternar() },
            contentAlignment = Alignment.Center,
        ) {
            when {
                preparando -> CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                tocando -> Icon(Icons.Rounded.Pause, contentDescription = "Pausar áudio", tint = Color.White)
                else -> Icon(Icons.Rounded.PlayArrow, contentDescription = "Ouvir áudio", tint = Color.White)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            LinearProgressIndicator(
                progress = { if (total > 0) (posicao.toFloat() / total).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = Cores.Verde,
                trackColor = Cores.Linha,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Cores.Suave, modifier = Modifier.size(13.dp))
                Text(" " + tempo(if (tocando || posicao > 0) posicao else total), fontSize = 12.sp, color = Cores.Suave)
                Spacer(Modifier.weight(1f))
                Text(
                    (if (velocidade == 1f) "1" else velocidade.toString().replace(".", ",")) + "x",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Cores.Texto,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Cores.Cinza).clickable {
                        velocidade = VELOCIDADES[(VELOCIDADES.indexOf(velocidade) + 1) % VELOCIDADES.size]
                        player[0]?.let { if (it.isPlaying) aplicarVelocidade(it) }
                    }.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

package com.leadsimoveis.app.dados

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Datas sempre no horário de Brasília, em português. */
object Datas {
    val zona: ZoneId = ZoneId.of("America/Sao_Paulo")
    private val br = Locale("pt", "BR")
    private val fHora = DateTimeFormatter.ofPattern("HH:mm", br)
    private val fDiaMes = DateTimeFormatter.ofPattern("dd/MM", br)
    private val fCompleta = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", br)
    private val fDiaSemana = DateTimeFormatter.ofPattern("EEEE, dd/MM 'às' HH:mm", br)

    fun ler(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return try { Instant.parse(iso) } catch (e: Exception) {
            try { OffsetDateTime.parse(iso).toInstant() } catch (e2: Exception) {
                try { LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC) } catch (e3: Exception) { null }
            }
        }
    }

    fun hora(iso: String?): String = ler(iso)?.atZone(zona)?.format(fHora) ?: "—"

    fun completa(iso: String?): String = ler(iso)?.atZone(zona)?.format(fCompleta) ?: "—"

    fun comDiaSemana(iso: String?): String =
        ler(iso)?.atZone(zona)?.format(fDiaSemana)?.replaceFirstChar { it.uppercase() } ?: "—"

    /** "hoje 10:30", "ontem 18:02" ou "05/12 09:15". */
    fun curta(iso: String?): String {
        val z = ler(iso)?.atZone(zona) ?: return "—"
        val hoje = LocalDate.now(zona)
        val dia = z.toLocalDate()
        return when (dia) {
            hoje -> "hoje ${z.format(fHora)}"
            hoje.minusDays(1) -> "ontem ${z.format(fHora)}"
            hoje.plusDays(1) -> "amanhã ${z.format(fHora)}"
            else -> "${z.format(fDiaMes)} ${z.format(fHora)}"
        }
    }

    fun relativo(iso: String?): String {
        val t = ler(iso) ?: return ""
        val min = Duration.between(t, Instant.now()).toMinutes()
        return when {
            min < 1 -> "agora"
            min < 60 -> "há $min min"
            min < 60 * 24 -> "há ${min / 60} h"
            else -> (min / (60 * 24)).let { if (it == 1L) "há 1 dia" else "há $it dias" }
        }
    }

    fun emQuanto(iso: String?): String {
        val t = ler(iso) ?: return ""
        val min = Duration.between(Instant.now(), t).toMinutes()
        return when {
            min <= 0 -> "agora"
            min < 60 -> "em $min min"
            else -> "em ${min / 60} h ${min % 60} min"
        }
    }

    fun minutosDesde(iso: String?): Long? = ler(iso)?.let { Duration.between(it, Instant.now()).toMinutes() }
}

object Telefone {
    fun formatar(t: String): String {
        val d = t.filter { it.isDigit() }
        val m = Regex("^55(\\d{2})(\\d{4,5})(\\d{4})$").find(d) ?: return t
        val (ddd, a, b) = m.destructured
        return "($ddd) $a-$b"
    }
}

fun iniciais(nome: String): String {
    val partes = nome.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        partes.isEmpty() -> "?"
        partes.size == 1 -> partes[0].take(2).uppercase()
        else -> (partes.first().take(1) + partes.last().take(1)).uppercase()
    }
}

fun primeiroNome(nome: String): String = nome.trim().split(Regex("\\s+")).firstOrNull()?.ifBlank { null } ?: ""

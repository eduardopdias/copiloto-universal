package com.barao.copilotouniversal.domain

import com.barao.copilotouniversal.data.LancamentoFinanceiro
import com.barao.copilotouniversal.data.OfertaDetectada
import com.barao.copilotouniversal.data.PerfilVeiculo
import com.barao.copilotouniversal.data.ResultadoAnalise
import com.barao.copilotouniversal.data.TipoLancamento
import com.barao.copilotouniversal.data.VereditoSemaforo
import java.util.Calendar

data class ResumoPeriodo(
    val bruto: Double,
    val despesas: Double,
    val lucroLiquido: Double,
    val kmTotal: Double,
    val mediaReaisPorKm: Double,
    val quantidadeCorridas: Int
)

object DecisionEngine {

    fun avaliarOferta(oferta: OfertaDetectada, perfil: PerfilVeiculo): ResultadoAnalise {
        val custoVariavel = oferta.kmTotal * perfil.custoVariavelTotalPorKm
        val lucroLiquidoEstimado = oferta.valorBruto - custoVariavel
        val ganhoPorHora = if (oferta.minutosEstimados > 0) {
            (oferta.valorBruto / oferta.minutosEstimados) * 60.0
        } else {
            0.0
        }

        val reaisPorKm = oferta.reaisPorKmBruto
        val kmColetaExcedido = perfil.maxKmColeta > 0 && oferta.kmColeta > perfil.maxKmColeta
        val abaixoPiso = oferta.valorBruto < perfil.pisoMinimoChamada
        val abaixoMinKm = reaisPorKm < perfil.minReaisPorKm
        val acimaIdealKm = reaisPorKm >= perfil.idealReaisPorKm

        return when {
            abaixoMinKm || (kmColetaExcedido && reaisPorKm < perfil.idealReaisPorKm) -> {
                val motivo = when {
                    abaixoMinKm && kmColetaExcedido ->
                        "R$/km %.2f abaixo do mín. e coleta %.1f km > %.1f km".format(
                            reaisPorKm, oferta.kmColeta, perfil.maxKmColeta
                        )
                    abaixoMinKm ->
                        "Ganho de R$ %.2f/km abaixo do mínimo de R$ %.2f/km".format(
                            reaisPorKm, perfil.minReaisPorKm
                        )
                    else ->
                        "Coleta de %.1f km acima do limite de %.1f km".format(
                            oferta.kmColeta, perfil.maxKmColeta
                        )
                }
                ResultadoAnalise(
                    oferta = oferta,
                    veredito = VereditoSemaforo.VERMELHO,
                    tituloVeredito = "EVITAR / RECUSAR",
                    motivo = motivo,
                    custoVariavelEstimado = custoVariavel,
                    lucroLiquidoEstimado = lucroLiquidoEstimado,
                    ganhoPorHoraEstimado = ganhoPorHora
                )
            }

            acimaIdealKm && !abaixoPiso && !kmColetaExcedido -> {
                ResultadoAnalise(
                    oferta = oferta,
                    veredito = VereditoSemaforo.VERDE,
                    tituloVeredito = "EXCELENTE / ACEITAR",
                    motivo = "R$ %.2f/km acima do ideal (R$ %.2f/km) e coleta ok".format(
                        reaisPorKm, perfil.idealReaisPorKm
                    ),
                    custoVariavelEstimado = custoVariavel,
                    lucroLiquidoEstimado = lucroLiquidoEstimado,
                    ganhoPorHoraEstimado = ganhoPorHora
                )
            }

            else -> {
                val motivo = when {
                    abaixoPiso ->
                        "Valor R$ %.2f abaixo do piso de R$ %.2f, mas R$ %.2f/km".format(
                            oferta.valorBruto, perfil.pisoMinimoChamada, reaisPorKm
                        )
                    kmColetaExcedido ->
                        "Coleta de %.1f km acima do limite, compensado por R$ %.2f/km".format(
                            oferta.kmColeta, reaisPorKm
                        )
                    else ->
                        "R$ %.2f/km entre o mínimo e o ideal (R$ %.2f/km)".format(
                            reaisPorKm, perfil.idealReaisPorKm
                        )
                }
                ResultadoAnalise(
                    oferta = oferta,
                    veredito = VereditoSemaforo.AMARELO,
                    tituloVeredito = "ATENÇÃO / AVALIAR",
                    motivo = motivo,
                    custoVariavelEstimado = custoVariavel,
                    lucroLiquidoEstimado = lucroLiquidoEstimado,
                    ganhoPorHoraEstimado = ganhoPorHora
                )
            }
        }
    }

    fun consolidarPeriodo(
        lancamentos: List<LancamentoFinanceiro>,
        inicioMillis: Long,
        fimMillis: Long
    ): ResumoPeriodo {
        val filtrados = lancamentos.filter { it.timestamp in inicioMillis..fimMillis }
        val bruto = filtrados.filter { it.tipo == TipoLancamento.GANHO }.sumOf { it.valor }
        val despesas = filtrados.filter { it.tipo == TipoLancamento.DESPESA }.sumOf { it.valor }
        val kmTotal = filtrados.sumOf { it.kmRodado }
        val corridas = filtrados.count { it.tipo == TipoLancamento.GANHO && it.valor > 0.0 }
        val mediaKm = if (kmTotal > 0.0) bruto / kmTotal else 0.0
        return ResumoPeriodo(
            bruto = bruto,
            despesas = despesas,
            lucroLiquido = bruto - despesas,
            kmTotal = kmTotal,
            mediaReaisPorKm = mediaKm,
            quantidadeCorridas = corridas
        )
    }

    fun intervaloHoje(agoraMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = agoraMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val inicio = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return inicio to (cal.timeInMillis - 1)
    }

    fun intervaloSemanaAtual(agoraMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = agoraMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val inicio = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 7)
        return inicio to (cal.timeInMillis - 1)
    }

    fun intervaloMesAtual(agoraMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = agoraMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val inicio = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return inicio to (cal.timeInMillis - 1)
    }
}

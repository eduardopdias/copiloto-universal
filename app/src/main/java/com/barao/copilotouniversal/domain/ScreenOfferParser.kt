package com.barao.copilotouniversal.domain

import com.barao.copilotouniversal.data.OfertaDetectada

object ScreenOfferParser {

    private val regexMoeda = Regex("""R\$\s*(\d{1,4}(?:[.,]\d{1,2})?)""", RegexOption.IGNORE_CASE)
    private val regexDistancia = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE)
    private val regexMinutos = Regex("""(\d{1,3})\s*min\b""", RegexOption.IGNORE_CASE)

    fun extrairOferta(
        textosTela: List<String>,
        appPacote: String,
        appNome: String
    ): OfertaDetectada? {
        if (textosTela.isEmpty()) return null
        val textoUnido = textosTela.joinToString(" | ")

        val valores = regexMoeda.findAll(textoUnido)
            .mapNotNull { match ->
                match.groupValues[1].replace(",", ".").toDoubleOrNull()
            }
            .filter { it >= 2.0 }
            .toList()

        if (valores.isEmpty()) return null
        val valorBruto = valores.maxOrNull() ?: return null

        val distanciasKm = regexDistancia.findAll(textoUnido)
            .mapNotNull { match ->
                val numero = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return@mapNotNull null
                val unidade = match.groupValues[2].lowercase()
                val emKm = if (unidade == "m") numero / 1000.0 else numero
                if (emKm in 0.05..300.0) emKm else null
            }
            .toList()

        if (distanciasKm.isEmpty()) return null

        val (kmColeta, kmEntrega) = if (distanciasKm.size >= 2) {
            distanciasKm[0] to distanciasKm[1]
        } else {
            0.0 to distanciasKm[0]
        }

        val minutos = regexMinutos.findAll(textoUnido)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 1..300 }
            .sum()

        return OfertaDetectada(
            appPacote = appPacote,
            appNome = appNome,
            valorBruto = valorBruto,
            kmColeta = kmColeta,
            kmEntrega = kmEntrega,
            minutosEstimados = minutos
        )
    }
}

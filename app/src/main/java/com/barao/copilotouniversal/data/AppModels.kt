package com.barao.copilotouniversal.data

import java.util.UUID

enum class TipoVeiculo(val titulo: String) {
    MOTO("Moto"),
    CARRO("Carro"),
    UTILITARIO("Utilitário / Van")
}

data class PerfilVeiculo(
    val id: String = UUID.randomUUID().toString(),
    val nome: String,
    val tipo: TipoVeiculo,
    val combustivel: String = "Gasolina",
    val consumoKmL: Double,
    val precoCombustivel: Double,
    val desgastePorKm: Double,
    val ipvaAnual: Double,
    val licenciamentoAnual: Double,
    val seguroAnual: Double,
    val outrosFixosMensais: Double,
    val pisoMinimoChamada: Double,
    val minReaisPorKm: Double,
    val idealReaisPorKm: Double,
    val maxKmColeta: Double,
    val metaDiaria: Double,
    val diasTrabalhoMes: Int = 22
) {
    val impostosAnuaisTotais: Double
        get() = ipvaAnual + licenciamentoAnual + seguroAnual

    val provisaoFixaMensal: Double
        get() = (impostosAnuaisTotais / 12.0) + outrosFixosMensais

    val provisaoFixaDiaria: Double
        get() = if (diasTrabalhoMes > 0) provisaoFixaMensal / diasTrabalhoMes else 0.0

    val custoCombustivelPorKm: Double
        get() = if (consumoKmL > 0) precoCombustivel / consumoKmL else 0.0

    val custoVariavelTotalPorKm: Double
        get() = custoCombustivelPorKm + desgastePorKm
}

enum class TipoLancamento {
    GANHO,
    DESPESA
}

enum class CategoriaLancamento(val titulo: String, val tipo: TipoLancamento) {
    CORRIDA_APP("Corrida / Entrega App", TipoLancamento.GANHO),
    BONUS_DINAMICO("Bônus / Dinâmico", TipoLancamento.GANHO),
    PARTICULAR("Corrida Particular / Pix", TipoLancamento.GANHO),
    COMBUSTIVEL("Combustível", TipoLancamento.DESPESA),
    MANUTENCAO("Manutenção / Óleo / Peças", TipoLancamento.DESPESA),
    ALIMENTACAO("Alimentação / Água na Rua", TipoLancamento.DESPESA),
    IMPOSTOS_FIXOS("Impostos / Seguro / Parcela", TipoLancamento.DESPESA),
    OUTROS("Outros Gastos", TipoLancamento.DESPESA)
}

data class LancamentoFinanceiro(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val tipo: TipoLancamento,
    val categoria: CategoriaLancamento,
    val descricao: String,
    val valor: Double,
    val kmRodado: Double = 0.0,
    val appOrigem: String = "99"
)

enum class VereditoSemaforo {
    VERDE,
    AMARELO,
    VERMELHO
}

data class OfertaDetectada(
    val appPacote: String,
    val appNome: String,
    val valorBruto: Double,
    val kmColeta: Double,
    val kmEntrega: Double,
    val minutosEstimados: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    val kmTotal: Double get() = kmColeta + kmEntrega
    val reaisPorKmBruto: Double get() = if (kmTotal > 0) valorBruto / kmTotal else 0.0
}

data class ResultadoAnalise(
    val oferta: OfertaDetectada,
    val veredito: VereditoSemaforo,
    val tituloVeredito: String,
    val motivo: String,
    val custoVariavelEstimado: Double,
    val lucroLiquidoEstimado: Double,
    val ganhoPorHoraEstimado: Double
)

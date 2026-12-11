package com.barao.copilotouniversal.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class StorageRepository(context: Context) {

    private val prefs = context.getSharedPreferences("copiloto_universal_db", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_PERFIS = "perfis_veiculos"
        private const val KEY_PERFIL_ATIVO_ID = "perfil_ativo_id"
        private const val KEY_LANCAMENTOS = "lancamentos_financeiros"
        private const val KEY_APPS_MONITORADOS = "apps_monitorados"
        private const val KEY_RADAR_ATIVO = "radar_ativo"

        val APPS_PADRAO = setOf(
            "com.taxis99",
            "com.ubercab.driver",
            "br.com.ifood.driver.app",
            "com.loggi.driver",
            "com.lalamove.global.driver.sea"
        )

        fun criarPerfilPadraoInicial(): PerfilVeiculo {
            return PerfilVeiculo(
                id = "perfil_padrao_moto",
                nome = "Moto Padrão (125cc–160cc)",
                tipo = TipoVeiculo.MOTO,
                combustivel = "Gasolina",
                consumoKmL = 36.0,
                precoCombustivel = 6.19,
                desgastePorKm = 0.14,
                ipvaAnual = 240.0,
                licenciamentoAnual = 110.0,
                seguroAnual = 0.0,
                outrosFixosMensais = 0.0,
                pisoMinimoChamada = 8.00,
                minReaisPorKm = 1.50,
                idealReaisPorKm = 1.80,
                maxKmColeta = 1.8,
                metaDiaria = 80.00,
                diasTrabalhoMes = 22
            )
        }
    }

    fun obterPerfis(): List<PerfilVeiculo> {
        val json = prefs.getString(KEY_PERFIS, null)
        if (json.isNullOrBlank()) {
            val padrao = listOf(criarPerfilPadraoInicial())
            salvarPerfis(padrao)
            return padrao
        }
        val type = object : TypeToken<List<PerfilVeiculo>>() {}.type
        val lista: List<PerfilVeiculo> = gson.fromJson(json, type) ?: emptyList()
        return if (lista.isEmpty()) {
            val padrao = listOf(criarPerfilPadraoInicial())
            salvarPerfis(padrao)
            padrao
        } else {
            lista
        }
    }

    fun salvarPerfis(perfis: List<PerfilVeiculo>) {
        prefs.edit().putString(KEY_PERFIS, gson.toJson(perfis)).apply()
    }

    fun obterPerfilAtivo(): PerfilVeiculo {
        val perfis = obterPerfis()
        val ativoId = prefs.getString(KEY_PERFIL_ATIVO_ID, null)
        return perfis.find { it.id == ativoId } ?: perfis.first()
    }

    fun definirPerfilAtivo(id: String) {
        prefs.edit().putString(KEY_PERFIL_ATIVO_ID, id).apply()
    }

    fun salvarOuAtualizarPerfil(perfil: PerfilVeiculo) {
        val lista = obterPerfis().toMutableList()
        val idx = lista.indexOfFirst { it.id == perfil.id }
        if (idx >= 0) {
            lista[idx] = perfil
        } else {
            lista.add(perfil)
        }
        salvarPerfis(lista)
        definirPerfilAtivo(perfil.id)
    }

    fun excluirPerfil(id: String) {
        val lista = obterPerfis().filter { it.id != id }
        val finalLista = lista.ifEmpty { listOf(criarPerfilPadraoInicial()) }
        salvarPerfis(finalLista)
        if (obterPerfilAtivo().id == id) {
            definirPerfilAtivo(finalLista.first().id)
        }
    }

    fun obterLancamentos(): List<LancamentoFinanceiro> {
        val json = prefs.getString(KEY_LANCAMENTOS, null) ?: return emptyList()
        val type = object : TypeToken<List<LancamentoFinanceiro>>() {}.type
        return (gson.fromJson<List<LancamentoFinanceiro>>(json, type) ?: emptyList())
            .sortedByDescending { it.timestamp }
    }

    fun adicionarLancamento(item: LancamentoFinanceiro) {
        val lista = obterLancamentos().toMutableList()
        lista.add(0, item)
        prefs.edit().putString(KEY_LANCAMENTOS, gson.toJson(lista)).apply()
    }

    fun removerLancamento(id: String) {
        val lista = obterLancamentos().filter { it.id != id }
        prefs.edit().putString(KEY_LANCAMENTOS, gson.toJson(lista)).apply()
    }

    fun obterAppsMonitorados(): Set<String> {
        return prefs.getStringSet(KEY_APPS_MONITORADOS, APPS_PADRAO) ?: APPS_PADRAO
    }

    fun salvarAppsMonitorados(pacotes: Set<String>) {
        prefs.edit().putStringSet(KEY_APPS_MONITORADOS, pacotes).apply()
    }

    fun isRadarAtivo(): Boolean = prefs.getBoolean(KEY_RADAR_ATIVO, true)

    fun setRadarAtivo(ativo: Boolean) {
        prefs.edit().putBoolean(KEY_RADAR_ATIVO, ativo).apply()
    }
}

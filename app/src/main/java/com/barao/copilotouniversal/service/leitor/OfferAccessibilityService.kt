package com.barao.copilotouniversal.service.leitor

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.barao.copilotouniversal.data.StorageRepository
import com.barao.copilotouniversal.domain.DecisionEngine
import com.barao.copilotouniversal.domain.ScreenOfferParser
import com.barao.copilotouniversal.service.overlay.OverlayCardManager

class OfferAccessibilityService : AccessibilityService() {

    private lateinit var storage: StorageRepository
    private lateinit var overlayManager: OverlayCardManager

    private var ultimaAssinaturaOferta: String? = null
    private var ultimoTimestampLeitura: Long = 0L

    override fun onCreate() {
        super.onCreate()
        storage = StorageRepository(applicationContext)
        overlayManager = OverlayCardManager(applicationContext, storage)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!storage.isRadarAtivo()) return

        val pacote = event.packageName?.toString() ?: return
        if (pacote == applicationContext.packageName) return

        val monitorados = storage.obterAppsMonitorados()
        if (!monitorados.contains(pacote)) return

        val raiz = rootInActiveWindow ?: return
        val textos = mutableListOf<String>()
        coletarTextos(raiz, textos)

        val appNome = obterNomeApp(pacote)
        val oferta = ScreenOfferParser.extrairOferta(textos, pacote, appNome) ?: return

        val assinatura = "${pacote}_${"%.2f".format(oferta.valorBruto)}_${"%.1f".format(oferta.kmTotal)}"
        val agora = System.currentTimeMillis()
        if (assinatura == ultimaAssinaturaOferta && (agora - ultimoTimestampLeitura) < 6000L) {
            return
        }

        ultimaAssinaturaOferta = assinatura
        ultimoTimestampLeitura = agora

        val perfilAtivo = storage.obterPerfilAtivo()
        val resultado = DecisionEngine.avaliarOferta(oferta, perfilAtivo)
        overlayManager.exibirCard(resultado)
    }

    override fun onInterrupt() {
        overlayManager.removerCard()
    }

    override fun onDestroy() {
        overlayManager.removerCard()
        super.onDestroy()
    }

    private fun coletarTextos(node: AccessibilityNodeInfo?, destino: MutableList<String>) {
        if (node == null) return
        val texto = node.text?.toString()?.trim()
        if (!texto.isNullOrBlank()) {
            destino.add(texto)
        }
        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrBlank() && desc != texto) {
            destino.add(desc)
        }
        for (i in 0 until node.childCount) {
            coletarTextos(node.getChild(i), destino)
        }
    }

    private fun obterNomeApp(pacote: String): String {
        return try {
            val pm = applicationContext.packageManager
            val info = pm.getApplicationInfo(pacote, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pacote
        }
    }
}

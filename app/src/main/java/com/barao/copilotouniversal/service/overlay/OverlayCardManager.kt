package com.barao.copilotouniversal.service.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.barao.copilotouniversal.data.CategoriaLancamento
import com.barao.copilotouniversal.data.LancamentoFinanceiro
import com.barao.copilotouniversal.data.ResultadoAnalise
import com.barao.copilotouniversal.data.StorageRepository
import com.barao.copilotouniversal.data.TipoLancamento
import com.barao.copilotouniversal.data.VereditoSemaforo

class OverlayCardManager(
    private val context: Context,
    private val storage: StorageRepository
) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cardView: View? = null
    private val autoDismissRunnable = Runnable { removerCard() }

    fun exibirCard(resultado: ResultadoAnalise) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            return
        }

        mainHandler.post {
            removerCard()

            val nomeApp = resultado.oferta.appNome

            val corBorda = when (resultado.veredito) {
                VereditoSemaforo.VERDE -> Color.parseColor("#1B8E3E")
                VereditoSemaforo.AMARELO -> Color.parseColor("#D98200")
                VereditoSemaforo.VERMELHO -> Color.parseColor("#C62828")
            }

            val fundo = GradientDrawable().apply {
                setColor(Color.parseColor("#14171C"))
                cornerRadius = 28f
                setStroke(6, corBorda)
            }

            val layout = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = fundo
                setPadding(32, 24, 32, 24)
            }

            val tvTopo = TextView(context).apply {
                text = "$nomeApp • ${resultado.tituloVeredito}"
                setTextColor(corBorda)
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            val tvNumeros = TextView(context).apply {
                val rKm = resultado.oferta.reaisPorKmBruto
                text = "R$ %.2f  |  %.1f km (Coleta %.1f km)  |  R$ %.2f/km".format(
                    resultado.oferta.valorBruto,
                    resultado.oferta.kmTotal,
                    resultado.oferta.kmColeta,
                    rKm
                )
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(0, 8, 0, 4)
            }

            val tvLiquido = TextView(context).apply {
                val horaTexto = if (resultado.ganhoPorHoraEstimado > 0) {
                    "  •  ~R$ %.0f/h".format(resultado.ganhoPorHoraEstimado)
                } else {
                    ""
                }
                text = "Líquido est. (variável): R$ %.2f$horaTexto".format(resultado.lucroLiquidoEstimado)
                setTextColor(Color.parseColor("#B0BEC5"))
                textSize = 13f
            }

            val tvMotivo = TextView(context).apply {
                text = resultado.motivo
                setTextColor(Color.parseColor("#E0E0E0"))
                textSize = 12f
                setPadding(0, 4, 0, 12)
            }

            val linhaBotoes = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val btnRegistrar = Button(context).apply {
                text = "+ Registrar Ganho"
                textSize = 12f
                setOnClickListener {
                    storage.adicionarLancamento(
                        LancamentoFinanceiro(
                            tipo = TipoLancamento.GANHO,
                            categoria = CategoriaLancamento.CORRIDA_APP,
                            descricao = "$nomeApp (${"%.1f".format(resultado.oferta.kmTotal)} km)",
                            valor = resultado.oferta.valorBruto,
                            kmRodado = resultado.oferta.kmTotal,
                            appOrigem = nomeApp
                        )
                    )
                    Toast.makeText(
                        context,
                        "Registrado R$ %.2f".format(resultado.oferta.valorBruto),
                        Toast.LENGTH_SHORT
                    ).show()
                    removerCard()
                }
            }

            val espaco = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(16, 1)
            }

            val btnFechar = Button(context).apply {
                text = "Fechar"
                textSize = 12f
                setOnClickListener { removerCard() }
            }

            linhaBotoes.addView(btnRegistrar)
            linhaBotoes.addView(espaco)
            linhaBotoes.addView(btnFechar)

            layout.addView(tvTopo)
            layout.addView(tvNumeros)
            layout.addView(tvLiquido)
            layout.addView(tvMotivo)
            layout.addView(linhaBotoes)

            val tipoJanela = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                tipoJanela,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = 0
                y = 90
            }

            try {
                windowManager.addView(layout, params)
                cardView = layout
                mainHandler.removeCallbacks(autoDismissRunnable)
                mainHandler.postDelayed(autoDismissRunnable, 9000L)
            } catch (_: Exception) {
                cardView = null
            }
        }
    }

    fun removerCard() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        val viewAtual = cardView ?: return
        cardView = null
        try {
            windowManager.removeView(viewAtual)
        } catch (_: Exception) {
        }
    }
}

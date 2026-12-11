package com.barao.copilotouniversal.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.barao.copilotouniversal.data.CategoriaLancamento
import com.barao.copilotouniversal.data.LancamentoFinanceiro
import com.barao.copilotouniversal.data.PerfilVeiculo
import com.barao.copilotouniversal.data.StorageRepository
import com.barao.copilotouniversal.data.TipoLancamento
import com.barao.copilotouniversal.data.TipoVeiculo
import com.barao.copilotouniversal.domain.DecisionEngine
import com.barao.copilotouniversal.service.leitor.OfferAccessibilityService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CopilotoAppRoot(storage: StorageRepository) {
    val context = LocalContext.current
    var abaSelecionada by remember { mutableIntStateOf(0) }
    var radarAtivo by remember { mutableStateOf(storage.isRadarAtivo()) }
    var perfilAtivo by remember { mutableStateOf(storage.obterPerfilAtivo()) }
    var perfis by remember { mutableStateOf(storage.obterPerfis()) }
    var lancamentos by remember { mutableStateOf(storage.obterLancamentos()) }
    var appsMonitorados by remember { mutableStateOf(storage.obterAppsMonitorados()) }

    fun recarregarTudo() {
        perfis = storage.obterPerfis()
        perfilAtivo = storage.obterPerfilAtivo()
        lancamentos = storage.obterLancamentos()
        appsMonitorados = storage.obterAppsMonitorados()
        radarAtivo = storage.isRadarAtivo()
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = abaSelecionada == 0,
                    onClick = { abaSelecionada = 0 },
                    icon = { Icon(Icons.Default.Radar, contentDescription = "Radar") },
                    label = { Text("Radar") }
                )
                NavigationBarItem(
                    selected = abaSelecionada == 1,
                    onClick = { abaSelecionada = 1 },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Lançamentos") },
                    label = { Text("Caixa") }
                )
                NavigationBarItem(
                    selected = abaSelecionada == 2,
                    onClick = { abaSelecionada = 2 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Relatórios") },
                    label = { Text("Relatórios") }
                )
                NavigationBarItem(
                    selected = abaSelecionada == 3,
                    onClick = { abaSelecionada = 3 },
                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Veículo") },
                    label = { Text("Veículo") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            when (abaSelecionada) {
                0 -> AbaRadar(
                    context = context,
                    radarAtivo = radarAtivo,
                    onToggleRadar = { ativo ->
                        storage.setRadarAtivo(ativo)
                        radarAtivo = ativo
                    },
                    perfilAtivo = perfilAtivo,
                    lancamentos = lancamentos,
                    appsMonitorados = appsMonitorados,
                    onToggleApp = { pacote, marcado ->
                        val atual = storage.obterAppsMonitorados().toMutableSet()
                        if (marcado) atual.add(pacote) else atual.remove(pacote)
                        storage.salvarAppsMonitorados(atual)
                        appsMonitorados = atual
                    },
                    onLancamentoRapido = { item ->
                        storage.adicionarLancamento(item)
                        recarregarTudo()
                    }
                )

                1 -> AbaLancamentos(
                    lancamentos = lancamentos,
                    onAdicionar = { item ->
                        storage.adicionarLancamento(item)
                        recarregarTudo()
                    },
                    onRemover = { id ->
                        storage.removerLancamento(id)
                        recarregarTudo()
                    }
                )

                2 -> AbaRelatorios(
                    lancamentos = lancamentos,
                    perfilAtivo = perfilAtivo
                )

                3 -> AbaVeiculoEPerfis(
                    perfis = perfis,
                    perfilAtivo = perfilAtivo,
                    onSelecionarPerfil = { id ->
                        storage.definirPerfilAtivo(id)
                        recarregarTudo()
                    },
                    onSalvarPerfil = { perfil ->
                        storage.salvarOuAtualizarPerfil(perfil)
                        recarregarTudo()
                    },
                    onExcluirPerfil = { id ->
                        storage.excluirPerfil(id)
                        recarregarTudo()
                    }
                )
            }
        }
    }
}

@Composable
private fun AbaRadar(
    context: Context,
    radarAtivo: Boolean,
    onToggleRadar: (Boolean) -> Unit,
    perfilAtivo: PerfilVeiculo,
    lancamentos: List<LancamentoFinanceiro>,
    appsMonitorados: Set<String>,
    onToggleApp: (String, Boolean) -> Unit,
    onLancamentoRapido: (LancamentoFinanceiro) -> Unit
) {
    val (iniHoje, fimHoje) = DecisionEngine.intervaloHoje()
    val resumoHoje = DecisionEngine.consolidarPeriodo(lancamentos, iniHoje, fimHoje)
    val temOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    val acessibilidadeAtiva = isAccessibilityEnabled(context)

    var valorRapido by remember { mutableStateOf("") }
    var kmRapido by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Copiloto Universal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Perfil ativo: ${perfilAtivo.nome} (${perfilAtivo.tipo.titulo})")
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Leitor Flutuante", fontWeight = FontWeight.Bold)
                        Switch(checked = radarAtivo, onCheckedChange = onToggleRadar)
                    }
                    Text("Sobreposição na tela: ${if (temOverlay) "Permitida" else "Pendente"}")
                    Text("Serviço de Acessibilidade: ${if (acessibilidadeAtiva) "Ativado" else "Desativado"}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) {
                            Text("Perm. Tela")
                        }
                        OutlinedButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }) {
                            Text("Acessibilidade")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resumo de Hoje (Meta: R$ %.2f)".format(perfilAtivo.metaDiaria), fontWeight = FontWeight.Bold)
                    Text("Bruto: R$ %.2f  |  Despesas: R$ %.2f".format(resumoHoje.bruto, resumoHoje.despesas))
                    Text("Lucro Líquido: R$ %.2f  |  KM: %.1f km".format(resumoHoje.lucroLiquido, resumoHoje.kmTotal), fontWeight = FontWeight.Bold)
                    Text("Média hoje: R$ %.2f/km  |  Corridas: %d".format(resumoHoje.mediaReaisPorKm, resumoHoje.quantidadeCorridas))
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Registro Rápido de Corrida", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valorRapido,
                            onValueChange = { valorRapido = it },
                            label = { Text("Valor R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kmRapido,
                            onValueChange = { kmRapido = it },
                            label = { Text("KM total") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val v = valorRapido.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val k = kmRapido.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (v > 0.0) {
                                onLancamentoRapido(
                                    LancamentoFinanceiro(
                                        tipo = TipoLancamento.GANHO,
                                        categoria = CategoriaLancamento.CORRIDA_APP,
                                        descricao = "Corrida rápida (${"%.1f".format(k)} km)",
                                        valor = v,
                                        kmRodado = k,
                                        appOrigem = "App"
                                    )
                                )
                                valorRapido = ""
                                kmRapido = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.height(0.dp))
                        Text(" Lançar Ganho de Hoje")
                    }
                }
            }
        }

        item {
            Text("Apps Monitorados", fontWeight = FontWeight.Bold)
        }

        items(StorageRepository.APPS_PADRAO.toList()) { pacote ->
            val marcada = appsMonitorados.contains(pacote)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = marcada,
                    onCheckedChange = { onToggleApp(pacote, it) }
                )
                Text(pacote, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AbaLancamentos(
    lancamentos: List<LancamentoFinanceiro>,
    onAdicionar: (LancamentoFinanceiro) -> Unit,
    onRemover: (String) -> Unit
) {
    var tipoSelecionado by remember { mutableStateOf(TipoLancamento.GANHO) }
    val categoriasDisponiveis = CategoriaLancamento.entries.filter { it.tipo == tipoSelecionado }
    var categoriaSelecionada by remember { mutableStateOf(categoriasDisponiveis.first()) }
    var valorTexto by remember { mutableStateOf("") }
    var kmTexto by remember { mutableStateOf("") }
    var descricaoTexto by remember { mutableStateOf("") }
    val sdf = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Lançamentos Financeiros", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = tipoSelecionado == TipoLancamento.GANHO,
                            onClick = {
                                tipoSelecionado = TipoLancamento.GANHO
                                categoriaSelecionada = CategoriaLancamento.CORRIDA_APP
                            },
                            label = { Text("Ganho (+)") }
                        )
                        FilterChip(
                            selected = tipoSelecionado == TipoLancamento.DESPESA,
                            onClick = {
                                tipoSelecionado = TipoLancamento.DESPESA
                                categoriaSelecionada = CategoriaLancamento.COMBUSTIVEL
                            },
                            label = { Text("Despesa (-)") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoriasDisponiveis.take(2).forEach { cat ->
                            FilterChip(
                                selected = categoriaSelecionada == cat,
                                onClick = { categoriaSelecionada = cat },
                                label = { Text(cat.titulo, maxLines = 1) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valorTexto,
                            onValueChange = { valorTexto = it },
                            label = { Text("Valor (R$)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kmTexto,
                            onValueChange = { kmTexto = it },
                            label = { Text("KM (opcional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = descricaoTexto,
                        onValueChange = { descricaoTexto = it },
                        label = { Text("Observação / Descrição") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val v = valorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val k = kmTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (v > 0.0) {
                                onAdicionar(
                                    LancamentoFinanceiro(
                                        tipo = tipoSelecionado,
                                        categoria = categoriaSelecionada,
                                        descricao = descricaoTexto.ifBlank { categoriaSelecionada.titulo },
                                        valor = v,
                                        kmRodado = k
                                    )
                                )
                                valorTexto = ""
                                kmTexto = ""
                                descricaoTexto = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Salvar Lançamento")
                    }
                }
            }
        }

        items(lancamentos, key = { it.id }) { item ->
            val sinal = if (item.tipo == TipoLancamento.GANHO) "+" else "-"
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.descricao} ($sinal R$ %.2f)".format(item.valor), fontWeight = FontWeight.Bold)
                        val kmInfo = if (item.kmRodado > 0) " • %.1f km".format(item.kmRodado) else ""
                        Text("${item.categoria.titulo} • ${sdf.format(Date(item.timestamp))}$kmInfo", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onRemover(item.id) }) {
                        Text("X", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AbaRelatorios(
    lancamentos: List<LancamentoFinanceiro>,
    perfilAtivo: PerfilVeiculo
) {
    val (iniSem, fimSem) = DecisionEngine.intervaloSemanaAtual()
    val (iniMes, fimMes) = DecisionEngine.intervaloMesAtual()

    val resSemana = DecisionEngine.consolidarPeriodo(lancamentos, iniSem, fimSem)
    val resMes = DecisionEngine.consolidarPeriodo(lancamentos, iniMes, fimMes)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Relatórios Financeiros", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Veículo: ${perfilAtivo.nome}")
        }

        item {
            CardResumoBloco("Resumo da Semana Atual", resSemana.bruto, resSemana.despesas, resSemana.lucroLiquido, resSemana.kmTotal, resSemana.mediaReaisPorKm)
        }

        item {
            CardResumoBloco("Resumo do Mês Atual", resMes.bruto, resMes.despesas, resMes.lucroLiquido, resMes.kmTotal, resMes.mediaReaisPorKm)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Impostos Anuais e Custos Fixos (${perfilAtivo.nome})", fontWeight = FontWeight.Bold)
                    Text("IPVA anual: R$ %.2f  |  Licenciamento: R$ %.2f".format(perfilAtivo.ipvaAnual, perfilAtivo.licenciamentoAnual))
                    Text("Seguro anual: R$ %.2f  |  Outros fixos/mês: R$ %.2f".format(perfilAtivo.seguroAnual, perfilAtivo.outrosFixosMensais))
                    Text("Reserva mensal de impostos/fixos: R$ %.2f/mês".format(perfilAtivo.provisaoFixaMensal), fontWeight = FontWeight.Bold)
                    Text("Estimativa diária de reserva: R$ %.2f/dia".format(perfilAtivo.provisaoFixaDiaria))
                    Text("Custo variável estimado por km: R$ %.2f/km".format(perfilAtivo.custoVariavelTotalPorKm))
                }
            }
        }
    }
}

@Composable
private fun CardResumoBloco(
    titulo: String,
    bruto: Double,
    despesas: Double,
    liquido: Double,
    km: Double,
    mediaKm: Double
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold)
            Text("Faturamento Bruto: R$ %.2f".format(bruto))
            Text("Despesas Registradas: R$ %.2f".format(despesas))
            Text("Lucro Líquido em Caixa: R$ %.2f".format(liquido), fontWeight = FontWeight.Bold)
            Text("KM Total: %.1f km  |  Média Bruta: R$ %.2f/km".format(km, mediaKm))
        }
    }
}

@Composable
private fun AbaVeiculoEPerfis(
    perfis: List<PerfilVeiculo>,
    perfilAtivo: PerfilVeiculo,
    onSelecionarPerfil: (String) -> Unit,
    onSalvarPerfil: (PerfilVeiculo) -> Unit,
    onExcluirPerfil: (String) -> Unit
) {
    var editandoNovo by remember { mutableStateOf(false) }
    var baseEdicao by remember(perfilAtivo.id, editandoNovo) {
        mutableStateOf(
            if (editandoNovo) {
                perfilAtivo.copy(
                    id = UUID.randomUUID().toString(),
                    nome = "Novo Perfil"
                )
            } else {
                perfilAtivo
            }
        )
    }

    var nome by remember(baseEdicao.id) { mutableStateOf(baseEdicao.nome) }
    var tipo by remember(baseEdicao.id) { mutableStateOf(baseEdicao.tipo) }
    var consumo by remember(baseEdicao.id) { mutableStateOf(baseEdicao.consumoKmL.toString()) }
    var precoComb by remember(baseEdicao.id) { mutableStateOf(baseEdicao.precoCombustivel.toString()) }
    var desgasteKm by remember(baseEdicao.id) { mutableStateOf(baseEdicao.desgastePorKm.toString()) }
    var ipvaAnual by remember(baseEdicao.id) { mutableStateOf(baseEdicao.ipvaAnual.toString()) }
    var licenciamentoAnual by remember(baseEdicao.id) { mutableStateOf(baseEdicao.licenciamentoAnual.toString()) }
    var seguroAnual by remember(baseEdicao.id) { mutableStateOf(baseEdicao.seguroAnual.toString()) }
    var pisoChamada by remember(baseEdicao.id) { mutableStateOf(baseEdicao.pisoMinimoChamada.toString()) }
    var minKm by remember(baseEdicao.id) { mutableStateOf(baseEdicao.minReaisPorKm.toString()) }
    var idealKm by remember(baseEdicao.id) { mutableStateOf(baseEdicao.idealReaisPorKm.toString()) }
    var maxColeta by remember(baseEdicao.id) { mutableStateOf(baseEdicao.maxKmColeta.toString()) }
    var metaDiaria by remember(baseEdicao.id) { mutableStateOf(baseEdicao.metaDiaria.toString()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Veículos e Regras", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { editandoNovo = true }) {
                    Text("+ Novo Perfil")
                }
            }
        }

        item {
            Text("Perfis Salvos (toque para ativar):", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                perfis.forEach { p ->
                    FilterChip(
                        selected = p.id == perfilAtivo.id && !editandoNovo,
                        onClick = {
                            editandoNovo = false
                            onSelecionarPerfil(p.id)
                        },
                        label = { Text(p.nome, maxLines = 1) }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editandoNovo) "Criar Novo Perfil" else "Editar Perfil: ${perfilAtivo.nome}", fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it },
                        label = { Text("Nome do perfil") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TipoVeiculo.entries.forEach { t ->
                            FilterChip(
                                selected = tipo == t,
                                onClick = { tipo = t },
                                label = { Text(t.titulo) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = consumo,
                            onValueChange = { consumo = it },
                            label = { Text("Consumo (km/L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = precoComb,
                            onValueChange = { precoComb = it },
                            label = { Text("Combustível R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = desgasteKm,
                            onValueChange = { desgasteKm = it },
                            label = { Text("Desgaste R$/km") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = metaDiaria,
                            onValueChange = { metaDiaria = it },
                            label = { Text("Meta diária R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Impostos Anuais (rateio automático ÷ 12)", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ipvaAnual,
                            onValueChange = { ipvaAnual = it },
                            label = { Text("IPVA/ano") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = licenciamentoAnual,
                            onValueChange = { licenciamentoAnual = it },
                            label = { Text("Licenc./ano") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = seguroAnual,
                        onValueChange = { seguroAnual = it },
                        label = { Text("Seguro anual (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Regras do Semáforo", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pisoChamada,
                            onValueChange = { pisoChamada = it },
                            label = { Text("Piso R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxColeta,
                            onValueChange = { maxColeta = it },
                            label = { Text("Max coleta km") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minKm,
                            onValueChange = { minKm = it },
                            label = { Text("Mín R$/km") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = idealKm,
                            onValueChange = { idealKm = it },
                            label = { Text("Ideal R$/km") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            val novo = PerfilVeiculo(
                                id = baseEdicao.id,
                                nome = nome.ifBlank { "Perfil Veículo" },
                                tipo = tipo,
                                combustivel = baseEdicao.combustivel,
                                consumoKmL = consumo.replace(",", ".").toDoubleOrNull() ?: baseEdicao.consumoKmL,
                                precoCombustivel = precoComb.replace(",", ".").toDoubleOrNull() ?: baseEdicao.precoCombustivel,
                                desgastePorKm = desgasteKm.replace(",", ".").toDoubleOrNull() ?: baseEdicao.desgastePorKm,
                                ipvaAnual = ipvaAnual.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                licenciamentoAnual = licenciamentoAnual.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                seguroAnual = seguroAnual.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                outrosFixosMensais = baseEdicao.outrosFixosMensais,
                                pisoMinimoChamada = pisoChamada.replace(",", ".").toDoubleOrNull() ?: baseEdicao.pisoMinimoChamada,
                                minReaisPorKm = minKm.replace(",", ".").toDoubleOrNull() ?: baseEdicao.minReaisPorKm,
                                idealReaisPorKm = idealKm.replace(",", ".").toDoubleOrNull() ?: baseEdicao.idealReaisPorKm,
                                maxKmColeta = maxColeta.replace(",", ".").toDoubleOrNull() ?: baseEdicao.maxKmColeta,
                                metaDiaria = metaDiaria.replace(",", ".").toDoubleOrNull() ?: baseEdicao.metaDiaria,
                                diasTrabalhoMes = baseEdicao.diasTrabalhoMes
                            )
                            onSalvarPerfil(novo)
                            editandoNovo = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Salvar Perfil")
                    }

                    if (!editandoNovo && perfis.size > 1) {
                        OutlinedButton(
                            onClick = { onExcluirPerfil(perfilAtivo.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Excluir Perfil Atual")
                        }
                    }
                }
            }
        }
    }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val expected = "${context.packageName}/${OfferAccessibilityService::class.java.name}"
    return enabledServices.split(":").any { it.equals(expected, ignoreCase = true) }
}

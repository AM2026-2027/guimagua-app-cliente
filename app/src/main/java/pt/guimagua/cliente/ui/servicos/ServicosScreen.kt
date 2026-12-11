package pt.guimagua.cliente.ui.servicos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.guimagua.cliente.BuildConfig
import pt.guimagua.cliente.ui.servicos.components.ActiveAppointmentCard
import pt.guimagua.cliente.ui.servicos.components.BottomNavigationBar
import pt.guimagua.cliente.ui.servicos.components.EmergencyPicketCard
import pt.guimagua.cliente.ui.servicos.components.HistoryItemCard
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicosScreen(
    modifier: Modifier = Modifier,
    viewModel: ServicosViewModel = viewModel(),
    onCallCompanyClick: () -> Unit = {},
    onEmergencyClick: () -> Unit = {},
    onPdfClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ASSISTÊNCIA TÉCNICA OFICIAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Serviços & Visitas",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(selectedTab = 1)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Seletor de cenários FAKE para testes — Visível apenas em modo DEBUG
            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.setScenario(TestScenario.IN_PROGRESS) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                    ) {
                        Text("Em Curso", fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { viewModel.setScenario(TestScenario.SCHEDULED_ONLY) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                    ) {
                        Text("Agendada", fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { viewModel.setScenario(TestScenario.EMPTY) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                    ) {
                        Text("Vazio", fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { viewModel.setScenario(TestScenario.ERROR) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                    ) {
                        Text("Erro", fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }

            when (val state = uiState) {
                is ServicosUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is ServicosUiState.Empty -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sem intervenções ou serviços registados.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is ServicosUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is ServicosUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Subtítulo descritivo
                        Text(
                            text = "Acompanhamento em tempo real das intervenções técnicas na sua piscina.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Cartão de Intervenção Ativa / Agendada
                        state.activeAppointment?.let { app ->
                            ActiveAppointmentCard(
                                osNumber = app.id, // OS number / ID: dado fictício sem equivalente direto no modelo
                                timeText = app.timeText,
                                serviceTitle = app.serviceTitle,
                                techName = app.techName, // pendente de confirmação da equipa Android (users/{tech_id})
                                checklist = app.checklist,
                                completedCount = app.completedCount,
                                totalCount = app.totalCount,
                                onCallClick = onCallCompanyClick
                            )
                        }

                        // Botão "Pedir Nova Intervenção / Avaria" (Placeholder sem ação - PR 1b fora de âmbito)
                        Button(
                            onClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pedir Nova Intervenção / Avaria",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        // Cabeçalho Histórico
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Histórico de Intervenções",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Filtrar Ano",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Itens de Histórico
                        state.history.forEach { hist ->
                            HistoryItemCard(
                                serviceName = hist.serviceName,
                                dateText = hist.dateText,
                                statusText = hist.statusText,
                                statusColor = hist.statusColor,
                                notes = hist.notes,
                                reportPdfPath = hist.reportPdfPath,
                                onPdfClick = { hist.reportPdfPath?.let(onPdfClick) }
                            )
                        }

                        // Cartão de Piquete de Avarias 24/7 (Oculto se EMERGENCY_PHONE vazio)
                        EmergencyPicketCard(
                            onCallClick = onEmergencyClick
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ServicosScreenPreview() {
    GuimaguaTheme {
        ServicosScreen()
    }
}

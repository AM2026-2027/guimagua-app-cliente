package pt.guimagua.cliente.ui.servicos

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.guimagua.cliente.ui.servicos.components.ActiveAppointmentCard
import pt.guimagua.cliente.ui.servicos.components.BottomNavigationBar
import pt.guimagua.cliente.ui.servicos.components.EmergencyPicketCard
import pt.guimagua.cliente.ui.servicos.components.HistoryItemCard
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicosScreen(
    modifier: Modifier = Modifier,
    onCallCompanyClick: () -> Unit = {},
    onEmergencyClick: () -> Unit = {},
    onPdfClick: (String) -> Unit = {}
) {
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

            // Cartão de Intervenção Ativa (Em curso)
            ActiveAppointmentCard(
                osNumber = "OS-2024-118",
                timeText = "10:30", // Mostra só a hora de início (date), conforme plano
                serviceTitle = "Manutenção Preventiva Quinzena + Calibração de Sonda pH",
                techName = "Rui Ferreira", // pendente de confirmação da equipa Android (users/{tech_id})
                checklist = mapOf(
                    "Análise laboratorial fotométrica no local" to true,
                    "Calibração da sonda redox e injeção de pH-" to false,
                    "Retrolavagem e enxaguamento do filtro" to false,
                    "Verificação do pré-filtro da bomba de circulação" to false
                ),
                completedCount = 1,
                totalCount = 4,
                onCallClick = onCallCompanyClick
            )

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

            // Itens de Histórico (sem "Água 100% Equilibrada", sem "Garantia", PDF condicional a reportPdfPath != null)
            HistoryItemCard(
                serviceName = "Manutenção Quinzenal",
                dateText = "10 Mai 2024",
                statusText = "Concluído",
                statusColor = MaterialTheme.colorScheme.primary,
                notes = "",
                reportPdfPath = "appointments/OS-2024-110/report.pdf",
                onPdfClick = { onPdfClick("appointments/OS-2024-110/report.pdf") }
            )

            HistoryItemCard(
                serviceName = "Tratamento de Choque & Areia Vidrada",
                dateText = "24 Abr 2024",
                statusText = "Concluído",
                statusColor = MaterialTheme.colorScheme.primary,
                notes = "",
                reportPdfPath = "appointments/OS-2024-095/report.pdf",
                onPdfClick = { onPdfClick("appointments/OS-2024-095/report.pdf") }
            )

            HistoryItemCard(
                serviceName = "Substituição Célula de Sal",
                dateText = "15 Mar 2024",
                statusText = "Concluído",
                statusColor = MaterialTheme.colorScheme.primary,
                notes = "",
                reportPdfPath = null, // Sem PDF para testar ocultação condicional
                onPdfClick = {}
            )

            // Cartão de Piquete de Avarias 24/7 (Oculto se EMERGENCY_PHONE vazio)
            EmergencyPicketCard(
                onCallClick = onEmergencyClick
            )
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

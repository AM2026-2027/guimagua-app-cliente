package pt.guimagua.cliente.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

/** Separador Perfil. O ViewModel vem do ecrã principal, que trata da navegação depois de terminar sessão. */
@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onProfileSaved: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.profile_save_success)
    val appVersion = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) {
            onProfileSaved(savedMessage)
            viewModel.onSavedShown()
        }
    }

    ProfileScreen(
        uiState = uiState,
        appVersion = appVersion,
        onEdit = viewModel::onEdit,
        onSignOut = viewModel::onSignOut,
        onRetry = viewModel::load,
        modifier = modifier,
    )

    uiState.editForm?.let { form ->
        EditBillingSheet(
            form = form,
            errors = uiState.editErrors,
            isSaving = uiState.isSaving,
            saveFailure = uiState.saveFailure,
            onChange = viewModel::onEditChange,
            onSave = viewModel::onSave,
            onDismiss = viewModel::onDismissEdit,
        )
    }
}

/** Perfil & Definições (adaptado do PR #9 da App Cliente): dados, piscinas, faturação e terminar sessão. */
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    appVersion: String,
    onEdit: () -> Unit,
    onSignOut: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val client = uiState.client
    when {
        uiState.isLoading -> Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        client == null -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }
            Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pools_retry))
            }
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") {
                Column {
                    Text(
                        text = stringResource(R.string.profile_kicker),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.settings_title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            item(key = "client") { ClientSummaryCard(client = client, initials = uiState.initials) }
            item(key = "pools") { ClientPoolsCard(pools = uiState.pools) }
            item(key = "billing") { BillingCard(client = client, onEdit = onEdit) }
            item(key = "sign_out") {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_logout),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sign_out),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (appVersion.isNotBlank()) {
                item(key = "version") {
                    Text(
                        text = stringResource(R.string.profile_app_version, appVersion),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@Composable
private fun ClientSummaryCard(client: Client, initials: String) {
    ProfileCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                if (initials.isNotBlank()) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = client.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (client.phone.isNotBlank()) ContactRow(iconRes = R.drawable.ic_phone, text = client.phone)
                if (client.email.isNotBlank()) ContactRow(iconRes = R.drawable.ic_email, text = client.email)
            }
        }
    }
}

@Composable
private fun ContactRow(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionTitle(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ClientPoolsCard(pools: List<Pool>) {
    ProfileCard {
        SectionTitle(iconRes = R.drawable.ic_tab_pools, text = stringResource(R.string.profile_section_pools))
        if (pools.isEmpty()) {
            Text(
                text = stringResource(R.string.profile_no_pools),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            pools.forEachIndexed { index, pool ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_location),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(text = pool.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (pool.label != pool.address && pool.address.isNotBlank()) {
                            Text(
                                text = pool.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillingCard(client: Client, onEdit: () -> Unit) {
    val notDefined = stringResource(R.string.profile_value_not_defined)
    ProfileCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                SectionTitle(iconRes = R.drawable.ic_edit, text = stringResource(R.string.profile_section_billing))
            }
            TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.profile_edit_action))
            }
        }
        val locality = listOfNotNull(client.postalCode, client.city).joinToString(" ")
        ProfileField(
            label = stringResource(R.string.field_address),
            value = listOf(client.address, locality).filter { it.isNotBlank() }.joinToString("\n").ifBlank { notDefined },
        )
        ProfileField(label = stringResource(R.string.profile_field_nif), value = client.nif ?: notDefined)
    }
}

@Composable
private fun ProfileField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProfileScreenPreview() {
    GuimaguaTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                isLoading = false,
                client = Client(
                    id = "c1",
                    userId = "u1",
                    name = "Maria Silva",
                    email = "empresa@gmail.com",
                    isActive = true,
                    phone = "912345678",
                    address = "Rua das Flores, 10",
                    postalCode = "4800-000",
                    city = "Guimarães",
                ),
                pools = listOf(Pool("p1", "c1", "Piscina Exterior", "Rua das Flores, 10", isActive = true)),
            ),
            appVersion = "1.0",
            onEdit = {},
            onSignOut = {},
            onRetry = {},
        )
    }
}

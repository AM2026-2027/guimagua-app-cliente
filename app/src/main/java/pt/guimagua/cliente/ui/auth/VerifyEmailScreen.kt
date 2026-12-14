package pt.guimagua.cliente.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.components.FormInfoMessage
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@Composable
fun VerifyEmailRoute(
    onNavigate: (SessionDestination) -> Unit,
    viewModel: VerifyEmailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.destination) {
        uiState.destination?.let { destination ->
            onNavigate(destination)
            viewModel.onNavigationHandled()
        }
    }
    VerifyEmailScreen(
        uiState = uiState,
        onCheck = viewModel::onCheck,
        onResend = viewModel::onResend,
        onSignOut = viewModel::onSignOut,
    )
}

@Composable
fun VerifyEmailScreen(
    uiState: VerifyEmailUiState,
    onCheck: () -> Unit,
    onResend: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthLayout(
        title = stringResource(R.string.verify_title),
        subtitle = uiState.email?.let { stringResource(R.string.verify_body, it) }
            ?: stringResource(R.string.verify_body_no_email),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.verify_spam),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }
        if (uiState.isNotYetVerified) FormErrorMessage(stringResource(R.string.verify_not_yet))
        if (uiState.isResent) FormInfoMessage(stringResource(R.string.verify_resent))

        SubmitButton(text = stringResource(R.string.verify_check), isSubmitting = uiState.isBusy, onClick = onCheck)
        OutlinedButton(
            onClick = onResend,
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.verify_resend))
        }
        TextButton(
            onClick = onSignOut,
            enabled = !uiState.isBusy,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.sign_out))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VerifyEmailScreenPreview() {
    GuimaguaTheme {
        VerifyEmailScreen(
            uiState = VerifyEmailUiState(email = "maria@exemplo.pt", isNotYetVerified = true),
            onCheck = {},
            onResend = {},
            onSignOut = {},
        )
    }
}

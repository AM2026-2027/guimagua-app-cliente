package pt.guimagua.cliente.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.FieldError
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.components.FormInfoMessage
import pt.guimagua.cliente.ui.components.FormTextField
import pt.guimagua.cliente.ui.components.PasswordField
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@Composable
fun LoginRoute(
    onNavigate: (SessionDestination) -> Unit,
    onCreateAccount: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.destination) {
        uiState.destination?.let { destination ->
            onNavigate(destination)
            viewModel.onNavigationHandled()
        }
    }
    LoginScreen(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = viewModel::onSubmit,
        onForgotPassword = viewModel::onForgotPassword,
        onCreateAccount = onCreateAccount,
    )
}

/** Entrar com email e palavra-passe; ligações para recuperar a palavra-passe e criar conta. */
@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onCreateAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSubmit()
    }

    AuthLayout(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(R.string.login_subtitle),
        centered = true,
        modifier = modifier,
    ) {
        uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }
        if (uiState.isResetSent) FormInfoMessage(stringResource(R.string.login_reset_sent))

        FormTextField(
            value = uiState.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = uiState.emailError?.let { stringResource(it.messageRes()) },
            enabled = !uiState.isSubmitting,
            keyboardType = KeyboardType.Email,
        )

        PasswordField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password),
            isVisible = uiState.isPasswordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isSubmitting,
            errorMessage = if (uiState.isPasswordMissing) stringResource(R.string.error_password_required) else null,
            imeAction = ImeAction.Done,
            onImeAction = submit,
        )

        SubmitButton(text = stringResource(R.string.login_submit), isSubmitting = uiState.isSubmitting, onClick = submit)

        TextButton(
            onClick = onForgotPassword,
            enabled = !uiState.isSubmitting,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.login_forgot_password))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.login_no_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onCreateAccount, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.login_create_account))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    GuimaguaTheme {
        LoginScreen(
            uiState = LoginUiState(email = "maria@exemplo.pt"),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onForgotPassword = {},
            onCreateAccount = {},
        )
    }
}

@Preview(name = "Com erros", showBackground = true)
@Composable
private fun LoginScreenErrorPreview() {
    GuimaguaTheme {
        LoginScreen(
            uiState = LoginUiState(
                email = "maria",
                emailError = FieldError.EMAIL_INVALID,
                isPasswordMissing = true,
                failure = AccessFailure.INVALID_CREDENTIALS,
            ),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onForgotPassword = {},
            onCreateAccount = {},
        )
    }
}

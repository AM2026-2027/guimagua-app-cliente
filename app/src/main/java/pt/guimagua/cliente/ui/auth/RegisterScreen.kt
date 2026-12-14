package pt.guimagua.cliente.ui.auth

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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.FieldError
import pt.guimagua.cliente.domain.auth.RegistrationErrors
import pt.guimagua.cliente.domain.auth.RegistrationForm
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.components.FormTextField
import pt.guimagua.cliente.ui.components.PasswordField
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@Composable
fun RegisterRoute(
    onNavigate: (SessionDestination) -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.destination) {
        uiState.destination?.let { destination ->
            onNavigate(destination)
            viewModel.onNavigationHandled()
        }
    }
    RegisterScreen(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPhoneChange = viewModel::onPhoneChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmationChange = viewModel::onConfirmationChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = viewModel::onSubmit,
        onBack = onBack,
    )
}

/** Criar conta na app (card #93, D-08). */
@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSubmit()
    }
    val enabled = !uiState.isSubmitting
    val errors = uiState.errors

    AuthLayout(
        title = stringResource(R.string.register_title),
        subtitle = stringResource(R.string.register_subtitle),
        modifier = modifier,
    ) {
        uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }

        FormTextField(
            value = uiState.form.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.field_name),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.name?.let { stringResource(it.messageRes()) },
            enabled = enabled,
            capitalization = KeyboardCapitalization.Words,
        )
        FormTextField(
            value = uiState.form.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.email?.let { stringResource(it.messageRes()) },
            enabled = enabled,
            keyboardType = KeyboardType.Email,
        )
        FormTextField(
            value = uiState.form.phone,
            onValueChange = onPhoneChange,
            label = stringResource(R.string.field_phone),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.phone?.let { stringResource(it.messageRes()) },
            supportingText = stringResource(R.string.field_phone_hint),
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
        )
        PasswordField(
            value = uiState.form.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password_new),
            isVisible = uiState.isPasswordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            errorMessage = errors.password?.let { stringResource(it.messageRes()) },
            imeAction = ImeAction.Next,
        )
        Text(
            text = stringResource(R.string.register_password_rules),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PasswordField(
            value = uiState.form.confirmation,
            onValueChange = onConfirmationChange,
            label = stringResource(R.string.field_password_confirmation),
            isVisible = uiState.isPasswordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            errorMessage = errors.confirmation?.let { stringResource(it.messageRes()) },
            imeAction = ImeAction.Done,
            onImeAction = submit,
        )

        SubmitButton(text = stringResource(R.string.register_submit), isSubmitting = uiState.isSubmitting, onClick = submit)

        TextButton(
            onClick = onBack,
            enabled = enabled,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.register_have_account))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterScreenPreview() {
    GuimaguaTheme {
        RegisterScreen(
            uiState = RegisterUiState(
                form = RegistrationForm(name = "Maria Silva", email = "maria@exemplo", phone = "912345678"),
                errors = RegistrationErrors(email = FieldError.EMAIL_INVALID),
                failure = AccessFailure.EMAIL_IN_USE,
            ),
            onNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onPasswordChange = {},
            onConfirmationChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onBack = {},
        )
    }
}

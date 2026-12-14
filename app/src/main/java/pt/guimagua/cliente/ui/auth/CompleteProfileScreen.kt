package pt.guimagua.cliente.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import pt.guimagua.cliente.domain.auth.FieldError
import pt.guimagua.cliente.domain.auth.ProfileErrors
import pt.guimagua.cliente.domain.auth.ProfileForm
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.components.FormTextField
import pt.guimagua.cliente.ui.theme.GuimaguaTheme

@Composable
fun CompleteProfileRoute(
    onNavigate: (SessionDestination) -> Unit,
    viewModel: CompleteProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.destination) {
        uiState.destination?.let { destination ->
            onNavigate(destination)
            viewModel.onNavigationHandled()
        }
    }
    CompleteProfileScreen(
        uiState = uiState,
        onAddressChange = viewModel::onAddressChange,
        onPostalCodeChange = viewModel::onPostalCodeChange,
        onCityChange = viewModel::onCityChange,
        onNifChange = viewModel::onNifChange,
        onSubmit = viewModel::onSubmit,
        onSignOut = viewModel::onSignOut,
    )
}

@Composable
fun CompleteProfileScreen(
    uiState: CompleteProfileUiState,
    onAddressChange: (String) -> Unit,
    onPostalCodeChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onNifChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSignOut: () -> Unit,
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
        title = stringResource(R.string.profile_title),
        subtitle = stringResource(R.string.profile_subtitle),
        modifier = modifier,
    ) {
        uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }

        FormTextField(
            value = uiState.form.address,
            onValueChange = onAddressChange,
            label = stringResource(R.string.field_address),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.address?.let { stringResource(it.messageRes()) },
            enabled = enabled,
            capitalization = KeyboardCapitalization.Sentences,
        )
        FormTextField(
            value = uiState.form.postalCode,
            onValueChange = onPostalCodeChange,
            label = stringResource(R.string.field_postal_code),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.postalCode?.let { stringResource(it.messageRes()) },
            supportingText = stringResource(R.string.field_postal_code_hint),
            enabled = enabled,
            keyboardType = KeyboardType.Number,
        )
        FormTextField(
            value = uiState.form.city,
            onValueChange = onCityChange,
            label = stringResource(R.string.field_city),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            capitalization = KeyboardCapitalization.Words,
        )
        FormTextField(
            value = uiState.form.nif,
            onValueChange = onNifChange,
            label = stringResource(R.string.field_nif),
            modifier = Modifier.fillMaxWidth(),
            errorMessage = errors.nif?.let { stringResource(it.messageRes()) },
            enabled = enabled,
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        )

        SubmitButton(text = stringResource(R.string.profile_submit), isSubmitting = uiState.isSubmitting, onClick = submit)

        TextButton(
            onClick = onSignOut,
            enabled = enabled,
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
private fun CompleteProfileScreenPreview() {
    GuimaguaTheme {
        CompleteProfileScreen(
            uiState = CompleteProfileUiState(
                form = ProfileForm(postalCode = "4800"),
                errors = ProfileErrors(address = FieldError.REQUIRED, postalCode = FieldError.POSTAL_CODE_INVALID),
            ),
            onAddressChange = {},
            onPostalCodeChange = {},
            onCityChange = {},
            onNifChange = {},
            onSubmit = {},
            onSignOut = {},
        )
    }
}

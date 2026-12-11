package pt.guimagua.cliente.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.client.ClientFormField
import pt.guimagua.cliente.domain.client.ClientValidationError

/** Folha modal para editar os dados pessoais e de faturação do cliente. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditBillingSheet(
    uiState: ProfileUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onNifChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_edit_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val nameError = uiState.validationErrors[ClientFormField.NAME]
            OutlinedTextField(
                value = uiState.editName,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.profile_input_name)) },
                singleLine = true,
                enabled = !uiState.isSaving,
                isError = nameError != null,
                supportingText = nameError?.let { { Text(stringResource(it.messageRes())) } },
                modifier = Modifier.fillMaxWidth(),
            )

            val phoneError = uiState.validationErrors[ClientFormField.PHONE]
            OutlinedTextField(
                value = uiState.editPhone,
                onValueChange = onPhoneChange,
                label = { Text(stringResource(R.string.profile_input_phone)) },
                singleLine = true,
                enabled = !uiState.isSaving,
                isError = phoneError != null,
                supportingText = phoneError?.let { { Text(stringResource(it.messageRes())) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )

            val addressError = uiState.validationErrors[ClientFormField.ADDRESS]
            OutlinedTextField(
                value = uiState.editAddress,
                onValueChange = onAddressChange,
                label = { Text(stringResource(R.string.profile_input_address)) },
                minLines = 2,
                maxLines = 3,
                enabled = !uiState.isSaving,
                isError = addressError != null,
                supportingText = addressError?.let { { Text(stringResource(it.messageRes())) } },
                modifier = Modifier.fillMaxWidth(),
            )

            val nifError = uiState.validationErrors[ClientFormField.NIF]
            OutlinedTextField(
                value = uiState.editNif,
                onValueChange = onNifChange,
                label = { Text(stringResource(R.string.profile_input_nif)) },
                singleLine = true,
                enabled = !uiState.isSaving,
                isError = nifError != null,
                supportingText = nifError?.let { { Text(stringResource(it.messageRes())) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            if (uiState.saveError) {
                Text(
                    text = stringResource(R.string.profile_save_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.profile_cancel_button))
                }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.profile_save_button))
                    }
                }
            }
        }
    }
}

private fun ClientValidationError.messageRes(): Int = when (this) {
    ClientValidationError.NAME_LENGTH -> R.string.profile_error_name_length
    ClientValidationError.PHONE_INVALID -> R.string.profile_error_phone_invalid
    ClientValidationError.ADDRESS_REQUIRED -> R.string.profile_error_address_required
    ClientValidationError.NIF_INVALID -> R.string.profile_error_nif_invalid
}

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.BillingErrors
import pt.guimagua.cliente.domain.auth.BillingForm
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage
import pt.guimagua.cliente.ui.components.FormTextField

/** Folha para editar os dados pessoais e de faturação, com as mesmas regras do registo e do backoffice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBillingSheet(
    form: BillingForm,
    errors: BillingErrors,
    isSaving: Boolean,
    saveFailure: AccessFailure?,
    onChange: (BillingForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val enabled = !isSaving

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
            )
            FormTextField(
                value = form.name,
                onValueChange = { onChange(form.copy(name = it)) },
                label = stringResource(R.string.field_name),
                modifier = Modifier.fillMaxWidth(),
                errorMessage = errors.name?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                capitalization = KeyboardCapitalization.Words,
            )
            FormTextField(
                value = form.phone,
                onValueChange = { onChange(form.copy(phone = it)) },
                label = stringResource(R.string.field_phone),
                modifier = Modifier.fillMaxWidth(),
                errorMessage = errors.phone?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                keyboardType = KeyboardType.Phone,
            )
            FormTextField(
                value = form.address,
                onValueChange = { onChange(form.copy(address = it)) },
                label = stringResource(R.string.field_address),
                modifier = Modifier.fillMaxWidth(),
                errorMessage = errors.address?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                capitalization = KeyboardCapitalization.Sentences,
            )
            FormTextField(
                value = form.postalCode,
                onValueChange = { onChange(form.copy(postalCode = it)) },
                label = stringResource(R.string.field_postal_code),
                modifier = Modifier.fillMaxWidth(),
                errorMessage = errors.postalCode?.let { stringResource(it.messageRes()) },
                supportingText = stringResource(R.string.field_postal_code_hint),
                enabled = enabled,
                keyboardType = KeyboardType.Number,
            )
            FormTextField(
                value = form.city,
                onValueChange = { onChange(form.copy(city = it)) },
                label = stringResource(R.string.field_city),
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                capitalization = KeyboardCapitalization.Words,
            )
            FormTextField(
                value = form.nif,
                onValueChange = { onChange(form.copy(nif = it)) },
                label = stringResource(R.string.field_nif),
                modifier = Modifier.fillMaxWidth(),
                errorMessage = errors.nif?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                keyboardType = KeyboardType.Number,
            )

            saveFailure?.let { FormErrorMessage(stringResource(it.messageRes())) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.profile_cancel_button))
                }
                Button(
                    onClick = onSave,
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    if (isSaving) {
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

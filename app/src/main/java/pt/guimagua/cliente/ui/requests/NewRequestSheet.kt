package pt.guimagua.cliente.ui.requests

import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.repository.CameraFile
import pt.guimagua.cliente.domain.requests.Equipment
import pt.guimagua.cliente.domain.requests.RequestErrors
import pt.guimagua.cliente.domain.requests.RequestForm
import pt.guimagua.cliente.domain.requests.RequestRules
import pt.guimagua.cliente.domain.requests.RequestType
import pt.guimagua.cliente.ui.auth.messageRes
import pt.guimagua.cliente.ui.components.FormErrorMessage

/**
 * "Novo pedido" (RF-CLI02, protótipo `pedido-avaria-orcamento`): tipo de pedido, piscina, equipamento (só nas
 * avarias), descrição, urgência e até 3 fotografias da câmara ou da galeria.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewRequestSheet(
    form: RequestForm,
    errors: RequestErrors,
    pools: List<Pool>,
    isSubmitting: Boolean,
    submitFailure: AccessFailure?,
    photoFailure: Boolean,
    onChange: (RequestForm) -> Unit,
    onStartCamera: () -> CameraFile?,
    onCameraResult: (Boolean) -> Unit,
    onCameraUnavailable: () -> Unit,
    onPhotoPicked: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val enabled = !isSubmitting
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), onCameraResult)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onPhotoPicked(it.toString()) }
    }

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
                text = stringResource(R.string.request_sheet_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            SectionLabel(stringResource(R.string.request_field_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RequestType.entries.forEach { type ->
                    FilterChip(
                        selected = form.type == type,
                        onClick = { onChange(form.copy(type = type, equipment = form.equipment.takeIf { type == RequestType.BREAKDOWN })) },
                        enabled = enabled,
                        label = { Text(stringResource(type.labelRes())) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Text(
                text = stringResource(form.type.hintRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (pools.size > 1) {
                SectionLabel(stringResource(R.string.request_field_pool))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pools.forEach { pool ->
                        FilterChip(
                            selected = form.poolId == pool.id,
                            onClick = { onChange(form.copy(poolId = pool.id)) },
                            enabled = enabled,
                            label = { Text(pool.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            errors.pool?.let { FormErrorMessage(stringResource(it.messageRes())) }

            if (form.type == RequestType.BREAKDOWN) {
                SectionLabel(stringResource(R.string.request_field_equipment))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Equipment.entries.forEach { equipment ->
                        FilterChip(
                            selected = form.equipment == equipment,
                            // Tocar no equipamento escolhido tira a escolha (o campo é opcional).
                            onClick = { onChange(form.copy(equipment = equipment.takeIf { form.equipment != it })) },
                            enabled = enabled,
                            label = { Text(stringResource(equipment.labelRes())) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            val descriptionError = errors.description?.let { stringResource(it.messageRes()) }
            OutlinedTextField(
                value = form.description,
                onValueChange = { onChange(form.copy(description = it)) },
                label = { Text(stringResource(R.string.request_field_description)) },
                placeholder = { Text(stringResource(R.string.request_field_description_hint)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                isError = descriptionError != null,
                supportingText = {
                    Text(
                        descriptionError ?: stringResource(
                            R.string.request_description_counter,
                            form.description.trim().length,
                            RequestRules.MAX_DESCRIPTION,
                        ),
                    )
                },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            val urgentLabel = stringResource(R.string.request_field_urgent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = urgentLabel, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(R.string.request_field_urgent_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = form.urgent,
                    onCheckedChange = { onChange(form.copy(urgent = it)) },
                    enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = urgentLabel },
                )
            }

            SectionLabel(stringResource(R.string.request_field_photos, form.photos.size, RequestRules.MAX_PHOTOS))
            if (form.photos.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    form.photos.forEachIndexed { index, path ->
                        PhotoThumbnail(
                            path = path,
                            index = index + 1,
                            enabled = enabled,
                            onRemove = { onRemovePhoto(path) },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val file = onStartCamera() ?: return@OutlinedButton
                        try {
                            camera.launch(file.contentUri.toUri())
                        } catch (_: ActivityNotFoundException) {
                            onCameraUnavailable()
                        }
                    },
                    enabled = enabled && form.canAddPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.request_photo_camera))
                }
                OutlinedButton(
                    onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = enabled && form.canAddPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.request_photo_gallery))
                }
            }
            if (photoFailure) FormErrorMessage(stringResource(R.string.request_photo_failed))
            errors.photos?.let { FormErrorMessage(stringResource(it.messageRes())) }

            submitFailure?.let { FormErrorMessage(stringResource(it.messageRes())) }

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
                    onClick = onSubmit,
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.request_submit))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
}

/** Miniatura lida do ficheiro local, já reduzida (não carrega a fotografia inteira na memória). */
@Composable
private fun PhotoThumbnail(path: String, index: Int, enabled: Boolean, onRemove: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { decodeThumbnail(path) }
    }
    val description = stringResource(R.string.request_photo_cd, index)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(THUMBNAIL_DP.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            bitmap?.let {
                Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(THUMBNAIL_DP.dp))
            }
        }
        TextButton(onClick = onRemove, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.request_photo_remove))
        }
    }
}

private fun decodeThumbnail(path: String): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= THUMBNAIL_PX) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}

private fun RequestType.hintRes(): Int = when (this) {
    RequestType.BREAKDOWN -> R.string.request_type_breakdown_hint
    RequestType.QUOTE -> R.string.request_type_quote_hint
    RequestType.MAINTENANCE -> R.string.request_type_maintenance_hint
}

private const val THUMBNAIL_DP = 88
private const val THUMBNAIL_PX = 256

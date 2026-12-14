package pt.guimagua.cliente.ui.requests

import androidx.annotation.StringRes
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.requests.ClientProgress
import pt.guimagua.cliente.domain.requests.Equipment
import pt.guimagua.cliente.domain.requests.RequestError
import pt.guimagua.cliente.domain.requests.RequestType

/** Rótulos PT-PT dos valores guardados no Firestore em `snake_case` (D-07). */
@StringRes
fun RequestType?.labelRes(): Int = when (this) {
    RequestType.BREAKDOWN -> R.string.request_type_breakdown
    RequestType.QUOTE -> R.string.request_type_quote
    RequestType.MAINTENANCE -> R.string.request_type_maintenance
    null -> R.string.request_type_other
}

@StringRes
fun Equipment.labelRes(): Int = when (this) {
    Equipment.FILTRATION_PUMP -> R.string.equipment_filtration_pump
    Equipment.FILTER -> R.string.equipment_filter
    Equipment.SALT_CHLORINATOR -> R.string.equipment_salt_chlorinator
    Equipment.HEATING -> R.string.equipment_heating
    Equipment.LIGHTING -> R.string.equipment_lighting
    Equipment.ELECTRICAL_PANEL -> R.string.equipment_electrical_panel
    Equipment.CLEANING_ROBOT -> R.string.equipment_cleaning_robot
    Equipment.STRUCTURE -> R.string.equipment_structure
    Equipment.OTHER -> R.string.equipment_other
}

@StringRes
fun ClientProgress.labelRes(): Int = when (this) {
    ClientProgress.RECEIVED -> R.string.progress_received
    ClientProgress.IN_ANALYSIS -> R.string.progress_in_analysis
    ClientProgress.RESPONDED -> R.string.progress_responded
    ClientProgress.DIAGNOSIS_PENDING -> R.string.progress_diagnosis_pending
    ClientProgress.DIAGNOSIS_SCHEDULED -> R.string.progress_diagnosis_scheduled
    ClientProgress.NOT_CONFIRMED -> R.string.progress_not_confirmed
    ClientProgress.QUOTE_IN_PREPARATION -> R.string.progress_quote_in_preparation
    ClientProgress.QUOTE_SENT -> R.string.progress_quote_sent
    ClientProgress.QUOTE_ACCEPTED -> R.string.progress_quote_accepted
    ClientProgress.QUOTE_REJECTED -> R.string.progress_quote_rejected
    ClientProgress.PAID -> R.string.progress_paid
    ClientProgress.REPAIR_SCHEDULED -> R.string.progress_repair_scheduled
}

/** Estados que já não esperam nada da Guimágua aparecem com a cor neutra. */
val ClientProgress.isClosed: Boolean
    get() = this == ClientProgress.RESPONDED || this == ClientProgress.NOT_CONFIRMED ||
        this == ClientProgress.QUOTE_REJECTED

@StringRes
fun RequestError.messageRes(): Int = when (this) {
    RequestError.POOL_REQUIRED -> R.string.request_error_pool
    RequestError.DESCRIPTION_TOO_SHORT -> R.string.request_error_description_short
    RequestError.DESCRIPTION_TOO_LONG -> R.string.request_error_description_long
    RequestError.TOO_MANY_PHOTOS -> R.string.request_error_photos
}

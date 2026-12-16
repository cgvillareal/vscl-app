package ar.gob.santacruzdellago.vscl.core.claims.domain

/** Foto ya procesada (≤ 1600 px, JPEG 80 %, sin EXIF) guardada en el almacenamiento de la app. */
data class LocalPhoto(val path: String)

data class PickedLocation(
    val point: GeoPoint,
    /** Precisión del GPS en metros; null si el vecino movió el pin a mano. */
    val accuracyMeters: Float? = null,
    val address: String? = null,
)

/** Reclamo armado por el vecino, antes de guardarlo en la cola. */
data class ClaimDraft(
    val localId: String,
    val type: ClaimType?,
    val severity: ClaimSeverity?,
    val description: String,
    val photos: List<LocalPhoto>,
    val location: PickedLocation?,
    val reference: String = "",
    val contact: String = "",
    val consent: Boolean = false,
)

enum class ClaimFormError {
    TYPE_REQUIRED,
    SEVERITY_REQUIRED,
    SEVERITY_NOT_ALLOWED,
    DESCRIPTION_LENGTH,
    PHOTO_REQUIRED,
    TOO_MANY_PHOTOS,
    LOCATION_REQUIRED,
    LOCATION_INACCURATE,
    CONTACT_INVALID,
    CONSENT_REQUIRED,
}

/** Pasos del formulario; cada uno valida solo lo suyo para poder avanzar. */
enum class ClaimFormStep { TYPE_AND_SEVERITY, PHOTOS_AND_DESCRIPTION, LOCATION }

object ClaimRules {
    const val DESCRIPTION_MIN = 10
    const val DESCRIPTION_MAX = 500
    const val MAX_PHOTOS = 3
    const val REFERENCE_MAX = 200
    const val CONTACT_MAX = 120

    /** Con peor precisión se pide ajustar el pin (plan: 50 m). */
    const val MAX_ACCURACY_METERS = 50f

    /** Radio para ofrecer sumarse a un reclamo existente del mismo tipo. */
    const val DUPLICATE_RADIUS_METERS = 50.0

    private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
    private val PHONE = Regex("""^\+?[\d\s()-]{8,20}$""")
    private const val MIN_PHONE_DIGITS = 8

    fun isValidContact(contact: String): Boolean {
        val value = contact.trim()
        return value.isEmpty() || EMAIL.matches(value) ||
            (PHONE.matches(value) && value.count(Char::isDigit) >= MIN_PHONE_DIGITS)
    }
}

fun ClaimDraft.photoRequired(): Boolean = type?.photoRequired == true || severity == ClaimSeverity.ALTA

fun ClaimDraft.validate(step: ClaimFormStep): Set<ClaimFormError> = when (step) {
    ClaimFormStep.TYPE_AND_SEVERITY -> typeAndSeverityErrors()
    ClaimFormStep.PHOTOS_AND_DESCRIPTION -> photosAndDescriptionErrors()
    ClaimFormStep.LOCATION -> locationErrors()
}

private fun ClaimDraft.typeAndSeverityErrors(): Set<ClaimFormError> = buildSet {
    if (type == null) add(ClaimFormError.TYPE_REQUIRED)
    when {
        severity == null -> add(ClaimFormError.SEVERITY_REQUIRED)
        type != null && severity !in type.allowedSeverities -> add(ClaimFormError.SEVERITY_NOT_ALLOWED)
    }
}

private fun ClaimDraft.photosAndDescriptionErrors(): Set<ClaimFormError> = buildSet {
    if (description.trim().length !in ClaimRules.DESCRIPTION_MIN..ClaimRules.DESCRIPTION_MAX) {
        add(ClaimFormError.DESCRIPTION_LENGTH)
    }
    if (photoRequired() && photos.isEmpty()) add(ClaimFormError.PHOTO_REQUIRED)
    if (photos.size > ClaimRules.MAX_PHOTOS) add(ClaimFormError.TOO_MANY_PHOTOS)
    if (!ClaimRules.isValidContact(contact)) add(ClaimFormError.CONTACT_INVALID)
}

private fun ClaimDraft.locationErrors(): Set<ClaimFormError> = buildSet {
    val accuracy = location?.accuracyMeters
    when {
        location == null -> add(ClaimFormError.LOCATION_REQUIRED)
        accuracy != null && accuracy > ClaimRules.MAX_ACCURACY_METERS -> add(ClaimFormError.LOCATION_INACCURATE)
    }
    if (!consent) add(ClaimFormError.CONSENT_REQUIRED)
}

/** Todo el formulario: lo que se exige antes de guardar en la cola. */
fun ClaimDraft.validate(): Set<ClaimFormError> = ClaimFormStep.entries.flatMapTo(mutableSetOf()) { validate(it) }

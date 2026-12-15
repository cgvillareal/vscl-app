package ar.gob.santacruzdellago.vscl.core.claims.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimDraftTest {

    private val luminaria = ClaimType(1, "LUMINARIA", "Luminaria", photoRequired = true)
    private val bache = ClaimType(2, "BACHE", "Bache")
    private val ruidos =
        ClaimType(7, "RUIDOS", "Ruidos molestos", allowedSeverities = setOf(ClaimSeverity.BAJA, ClaimSeverity.MEDIA))
    private val photo = LocalPhoto("/data/fotos/1.jpg")
    private val here = PickedLocation(GeoPoint(-31.37, -64.52), accuracyMeters = 12f)

    private fun draft(
        type: ClaimType? = bache,
        severity: ClaimSeverity? = ClaimSeverity.MEDIA,
        description: String = "Pozo grande en la esquina",
        photos: List<LocalPhoto> = emptyList(),
        location: PickedLocation? = here,
        contact: String = "",
        consent: Boolean = true,
    ) = ClaimDraft("local-1", type, severity, description, photos, location, contact = contact, consent = consent)

    @Test
    fun `paso 1 exige tipo y severidad sin valor por defecto y respeta las permitidas`() {
        assertEquals(
            setOf(ClaimFormError.TYPE_REQUIRED, ClaimFormError.SEVERITY_REQUIRED),
            draft(type = null, severity = null).validate(ClaimFormStep.TYPE_AND_SEVERITY),
        )
        assertEquals(
            setOf(ClaimFormError.SEVERITY_NOT_ALLOWED),
            draft(type = ruidos, severity = ClaimSeverity.ALTA).validate(ClaimFormStep.TYPE_AND_SEVERITY),
        )
        assertTrue(draft().validate(ClaimFormStep.TYPE_AND_SEVERITY).isEmpty())
    }

    @Test
    fun `paso 2 exige foto en tipos que la piden y en alta, descripcion y contacto valido`() {
        val step = ClaimFormStep.PHOTOS_AND_DESCRIPTION
        assertEquals(setOf(ClaimFormError.PHOTO_REQUIRED), draft(type = luminaria).validate(step))
        assertEquals(setOf(ClaimFormError.PHOTO_REQUIRED), draft(severity = ClaimSeverity.ALTA).validate(step))
        assertTrue(draft(severity = ClaimSeverity.ALTA, photos = listOf(photo)).validate(step).isEmpty())
        assertEquals(setOf(ClaimFormError.DESCRIPTION_LENGTH), draft(description = "  corto   ").validate(step))
        assertEquals(setOf(ClaimFormError.DESCRIPTION_LENGTH), draft(description = "x".repeat(501)).validate(step))
        assertEquals(setOf(ClaimFormError.TOO_MANY_PHOTOS), draft(photos = List(4) { photo }).validate(step))
        assertEquals(setOf(ClaimFormError.CONTACT_INVALID), draft(contact = "no es contacto").validate(step))
    }

    @Test
    fun `contacto opcional por mail o telefono`() {
        assertTrue(ClaimRules.isValidContact(""))
        assertTrue(ClaimRules.isValidContact("vecina@example.org"))
        assertTrue(ClaimRules.isValidContact("+54 9 3541 61-0200"))
        assertFalse(ClaimRules.isValidContact("1234"))
        assertFalse(ClaimRules.isValidContact("vecina@"))
    }

    @Test
    fun `paso 3 exige ubicacion precisa y consentimiento`() {
        val step = ClaimFormStep.LOCATION
        assertEquals(
            setOf(ClaimFormError.LOCATION_REQUIRED, ClaimFormError.CONSENT_REQUIRED),
            draft(location = null, consent = false).validate(step),
        )
        assertEquals(
            setOf(ClaimFormError.LOCATION_INACCURATE),
            draft(location = here.copy(accuracyMeters = 80f)).validate(step),
        )
        assertTrue(draft(location = here.copy(accuracyMeters = null)).validate(step).isEmpty(), "pin movido a mano")
    }

    @Test
    fun `el formulario completo junta los errores de los tres pasos`() {
        assertEquals(
            setOf(ClaimFormError.SEVERITY_REQUIRED, ClaimFormError.DESCRIPTION_LENGTH, ClaimFormError.CONSENT_REQUIRED),
            draft(severity = null, description = "", consent = false).validate(),
        )
    }

    @Test
    fun `zona de la localidad`() {
        assertTrue(MunicipalArea.contains(GeoPoint(-31.3684542, -64.5157734)))
        assertFalse(MunicipalArea.contains(GeoPoint(-31.2447, -64.4655))) // Cosquín, a unos 15 km
        assertEquals(
            24.0,
            MunicipalArea.distanceMeters(GeoPoint(-31.3700, -64.5170), GeoPoint(-31.3702, -64.5171)),
            2.0,
        )
    }
}

private fun assertTrue(condition: Boolean, message: String) = org.junit.Assert.assertTrue(message, condition)

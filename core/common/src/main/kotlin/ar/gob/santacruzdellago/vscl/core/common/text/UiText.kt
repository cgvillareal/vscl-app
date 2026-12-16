package ar.gob.santacruzdellago.vscl.core.common.text

import android.content.res.Resources
import androidx.annotation.StringRes
import ar.gob.santacruzdellago.vscl.core.common.R
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.error.asAppError

/**
 * Texto para la UI que el ViewModel arma sin conocer `Context`.
 * Se resuelve en la vista con [asString] o, en Compose, con `asString()` de core:designsystem.
 */
sealed interface UiText {

    data class Dynamic(val value: String) : UiText

    class Resource(@param:StringRes val id: Int, vararg val args: Any) : UiText {
        override fun equals(other: Any?): Boolean =
            other is Resource && id == other.id && args.contentEquals(other.args)

        override fun hashCode(): Int = 31 * id + args.contentHashCode()

        override fun toString(): String = "UiText.Resource(id=$id, args=${args.contentToString()})"
    }

    @Suppress("SpreadOperator") // getString recibe varargs: la copia es inevitable
    fun asString(resources: Resources): String = when (this) {
        is Dynamic -> value
        is Resource -> resources.getString(id, *args)
    }
}

/** Mensaje para el usuario según el tipo de error. */
fun Throwable.toUiText(): UiText = when (asAppError()) {
    is AppError.Network -> UiText.Resource(R.string.core_common_error_network)
    is AppError.NotFound -> UiText.Resource(R.string.core_common_error_not_found)
    is AppError.Unknown -> UiText.Resource(R.string.core_common_error_unknown)
}

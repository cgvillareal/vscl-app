package ar.gob.santacruzdellago.vscl.feature.news.presentation

import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import ar.gob.santacruzdellago.vscl.feature.news.domain.Notice
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NewsUiState(
    val isLoading: Boolean = true,
    val notices: List<NoticeUi> = emptyList(),
    val error: UiText? = null,
)

data class NoticeUi(
    val id: String,
    val title: String,
    val preview: String,
    /** “junio 2026”, o null si no se conoce. */
    val monthLabel: String?,
    val hasPdf: Boolean,
)

data class NoticeDetailUiState(
    val isLoading: Boolean = true,
    val notice: NoticeDetailUi? = null,
    val notFound: Boolean = false,
)

data class NoticeDetailUi(
    val title: String,
    val body: List<String>,
    val monthLabel: String?,
    val attachments: List<Attachment>,
)

private val SPANISH = Locale.forLanguageTag("es-AR")
private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", SPANISH)
private const val PREVIEW_LENGTH = 140

internal fun Notice.monthLabel(): String? = month?.format(MONTH_FORMAT)

internal fun Notice.toUi() = NoticeUi(
    id = id,
    title = title,
    preview = body.firstOrNull().orEmpty().let {
        if (it.length >
            PREVIEW_LENGTH
        ) {
            it.take(PREVIEW_LENGTH).trimEnd() + "…"
        } else {
            it
        }
    },
    monthLabel = monthLabel(),
    hasPdf = attachments.isNotEmpty(),
)

internal fun Notice.toDetailUi() = NoticeDetailUi(title, body, monthLabel(), attachments)

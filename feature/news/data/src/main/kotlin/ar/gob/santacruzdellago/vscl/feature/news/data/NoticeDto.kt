package ar.gob.santacruzdellago.vscl.feature.news.data

import ar.gob.santacruzdellago.vscl.core.database.entity.NoticeEntity
import ar.gob.santacruzdellago.vscl.core.network.NetworkJson
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import ar.gob.santacruzdellago.vscl.feature.news.domain.Notice
import java.time.YearMonth
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

@Serializable
internal data class AttachmentDto(val name: String, val url: String)

/** Ítem de `notices.json` (avisos de la portada, generados por `tools/scraper`). */
@Serializable
internal data class NoticeDto(
    val id: String,
    val title: String,
    val body: List<String>,
    val attachments: List<AttachmentDto> = emptyList(),
    val month: String? = null,
)

private val attachmentsSerializer = ListSerializer(AttachmentDto.serializer())
private const val PARAGRAPH_SEPARATOR = "\n\n"

internal fun NoticeDto.toEntity(position: Int) = NoticeEntity(
    id = id,
    title = title,
    body = body.joinToString(PARAGRAPH_SEPARATOR),
    attachmentsJson = NetworkJson.encodeToString(attachmentsSerializer, attachments),
    month = month,
    position = position,
)

internal fun NoticeEntity.toDomain() = Notice(
    id = id,
    title = title,
    body = body.split(PARAGRAPH_SEPARATOR).filter(String::isNotBlank),
    attachments = NetworkJson.decodeFromString(attachmentsSerializer, attachmentsJson).map {
        Attachment(it.name, it.url)
    },
    month = month?.let {
        try {
            YearMonth.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    },
)

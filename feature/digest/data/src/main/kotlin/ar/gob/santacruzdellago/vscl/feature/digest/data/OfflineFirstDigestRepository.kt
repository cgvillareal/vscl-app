package ar.gob.santacruzdellago.vscl.feature.digest.data

import ar.gob.santacruzdellago.vscl.core.database.dao.OrdinanceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.DatasetDto
import ar.gob.santacruzdellago.vscl.core.network.sync
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestQuery
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestRepository
import ar.gob.santacruzdellago.vscl.feature.digest.domain.Ordinance
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** Ítem de `ordinances.json` (contrato v1 de `tools/scraper`). */
@Serializable
internal data class OrdinanceDto(
    val id: String,
    val number: Int,
    val suffix: String? = null,
    val year: Int,
    val title: String,
    val url: String? = null,
    val labeledYear: Int? = null,
    val warnings: List<String> = emptyList(),
)

internal class OfflineFirstDigestRepository(
    private val fetcher: ConditionalJsonFetcher,
    private val ordinanceDao: OrdinanceDao,
    private val syncDao: SyncMetadataDao,
    private val clock: Clock,
) : DigestRepository {

    override fun observe(query: DigestQuery, year: Int?): Flow<List<Ordinance>> = when (query) {
        DigestQuery.All -> ordinanceDao.observe(year)
        is DigestQuery.ByNumber -> ordinanceDao.observeByNumber(query.number, query.year ?: year)
        is DigestQuery.ByWords -> ordinanceDao.search(ftsMatch(query.words), year)
    }.map { list -> list.map { it.toDomain() } }

    override fun observeYears(): Flow<List<Int>> = ordinanceDao.observeYears()

    override fun observeUpdatedOn(): Flow<LocalDate?> = syncDao.observe(FILE).map { metadata ->
        metadata?.version?.let {
            try {
                LocalDate.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }

    override suspend fun refresh(): Result<Unit> = fetcher.sync(
        path = FILE,
        etag = syncDao.get(FILE)?.etag,
        deserializer = DatasetDto.serializer(OrdinanceDto.serializer()),
    ) { dataset, etag ->
        ordinanceDao.replaceAll(dataset.items.map { it.toEntity() })
        syncDao.upsert(SyncMetadataEntity(FILE, etag, dataset.version, clock.millis()))
    }

    internal companion object {
        const val FILE = "ordinances.json"
        private const val SEPARATOR = "|"

        /**
         * Expresión FTS segura: cada palabra como prefijo, todas obligatorias (`"poda*" "arbol*"`).
         * Las palabras ya vienen sin signos desde [DigestQuery.parse], así que no hay operadores
         * FTS que escapar; se entrecomillan igual por si una palabra coincide con AND/OR/NOT.
         */
        fun ftsMatch(words: List<String>): String = words.joinToString(" ") { "\"$it*\"" }

        fun OrdinanceDto.toEntity() = OrdinanceEntity(
            id = id,
            number = number,
            suffix = suffix,
            year = year,
            title = title,
            url = url,
            labeledYear = labeledYear,
            warnings = warnings.joinToString(SEPARATOR),
        )

        fun OrdinanceEntity.toDomain() = Ordinance(
            id = id,
            number = number,
            suffix = suffix,
            year = year,
            title = title,
            url = url,
            labeledYear = labeledYear,
            warnings = warnings.split(SEPARATOR).mapNotNull { name ->
                OrdinanceWarning.entries.firstOrNull {
                    it.name ==
                        name
                }
            }.toSet(),
        )
    }
}

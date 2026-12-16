package ar.gob.santacruzdellago.vscl.scraper

import ar.gob.santacruzdellago.vscl.scraper.geo.HttpRedirectSource
import ar.gob.santacruzdellago.vscl.scraper.geo.MapsLocator
import ar.gob.santacruzdellago.vscl.scraper.model.Meta
import ar.gob.santacruzdellago.vscl.scraper.publish.DropGuard
import ar.gob.santacruzdellago.vscl.scraper.source.JsoupPageSource
import ar.gob.santacruzdellago.vscl.scraper.source.PageLocator
import ar.gob.santacruzdellago.vscl.scraper.source.SnapshotPageSource
import java.io.File
import kotlin.system.exitProcess
import kotlinx.serialization.json.Json

private const val BASE_URL = "https://santacruzdellago.gob.ar/"
private const val MAPS_PAUSE_MS = 500L
private const val USER_AGENT = "VSCL-Scraper/0.1 (+https://github.com/cgvillareal/vscl-app)"

private val json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

/**
 * `--out <dir>`: carpeta a publicar en GitHub Pages.
 * `--previous-meta <file>`: meta.json publicado hoy, para el control de caída (opcional).
 * `--services <file>`: services.json curado a mano (se copia tal cual).
 * `--snapshot <dir>`: lee una copia guardada del sitio en lugar de descargarlo (sitio caído o suspendido).
 */
fun main(args: Array<String>) {
    val options = args.toList().chunked(2).associate { it[0] to it.getOrElse(1) { "" } }
    val out = File(options["--out"] ?: "build/site").apply { mkdirs() }
    val previous = options["--previous-meta"]?.let(::File)?.takeIf(File::exists)
        ?.let { json.decodeFromString(Meta.serializer(), it.readText()).counts }
        .orEmpty()

    val web = JsoupPageSource(USER_AGENT)
    val snapshot = options["--snapshot"]?.let { SnapshotPageSource(File(it), BASE_URL) }
    val locator =
        PageLocator(BASE_URL, snapshot ?: web) { term -> web.fetchText(PageLocator.searchUrl(BASE_URL, term)) }
    val maps = MapsLocator(HttpRedirectSource(USER_AGENT)) { Thread.sleep(MAPS_PAUSE_MS) }
    val result = Scraper(locator, maps::locate).run()

    result.unparsedOrdinances.forEach { println("Aviso: ordenanza sin formato reconocible: $it") }
    val problems = DropGuard.check(previous, result.meta.counts)
    if (problems.isNotEmpty()) {
        System.err.println("No se publica:\n" + problems.joinToString("\n") { "  - $it" })
        exitProcess(1)
    }

    with(Scraper.Files) {
        File(out, ACCOMMODATIONS).writeText(json.encodeToString(result.accommodations))
        File(out, GASTRONOMY).writeText(json.encodeToString(result.gastronomy))
        File(out, ORDINANCES).writeText(json.encodeToString(result.ordinances))
        File(out, NOTICES).writeText(json.encodeToString(result.notices))
        File(out, META).writeText(json.encodeToString(result.meta))
        options["--services"]?.let { File(it).copyTo(File(out, SERVICES), overwrite = true) }
    }
    println("Publicado en ${out.path}: ${result.meta.counts}")
}

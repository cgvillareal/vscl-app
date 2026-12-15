package ar.gob.santacruzdellago.vscl.core.testing.compose

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Reglas de accesibilidad del proyecto sobre el árbol de semántica (lo que lee TalkBack):
 *  - todo lo que se toca ofrece al menos 48 × 48 dp de área táctil;
 *  - todo lo que se toca o se escribe tiene un nombre (texto, descripción o etiqueta).
 *
 * El Accessibility Test Framework no reporta nada bajo Robolectric; esto cubre lo esencial en los tests
 * JVM. Compose ya amplía a 48 dp el área táctil de todo nodo con clic (lo prueba AccessibilityChecksTest),
 * así que el chequeo de tamaño es un resguardo; el de nombres es el que encuentra problemas reales.
 */
fun SemanticsNodeInteractionsProvider.assertAccessible() {
    val problems = mutableListOf<String>()
    // Varias raíces cuando hay un diálogo abierto; ninguna si el test no dibujó nada.
    onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).forEach { collect(it, problems) }
    if (problems.isNotEmpty()) throw AssertionError("Problemas de accesibilidad:\n" + problems.joinToString("\n"))
}

private fun collect(node: SemanticsNode, problems: MutableList<String>) {
    val config = node.config
    val actionable = config.getOrNull(SemanticsActions.OnClick) != null
    val editable = config.getOrNull(SemanticsActions.SetText) != null
    if ((actionable || editable) && config.getOrNull(SemanticsProperties.InvisibleToUser) == null) {
        val density = node.layoutInfo.density.density
        // El área táctil que Compose informa a TalkBack y a Accessibility Scanner (Material 3 y `clickable`
        // la amplían a 48 dp) o el tamaño sin recortar si un borde la corta. Solo lo visible: una lista
        // perezosa retiene fuera de pantalla nodos con medidas viejas.
        val touch = node.touchBoundsInRoot
        val width = maxOf(node.size.width.toFloat(), touch.width)
        val height = maxOf(node.size.height.toFloat(), touch.height)
        val minPx = MIN_TOUCH_DP * density - ROUNDING_PX
        if (!node.boundsInRoot.isEmpty && (width < minPx || height < minPx)) {
            problems += "  área táctil ${dp(width, density)}×${dp(height, density)} dp < 48: ${node.describe()}"
        }
        if (node.name().isBlank()) problems += "  sin nombre para TalkBack: ${node.describe()}"
    }
    node.children.forEach { collect(it, problems) }
}

private fun SemanticsNode.name(): String = listOfNotNull(
    config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
    config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
    config.getOrNull(SemanticsActions.OnClick)?.label,
    // Un campo sin texto lleva su etiqueta en Text; con texto, alcanza con lo escrito.
    config.getOrNull(SemanticsProperties.EditableText)?.text,
).joinToString(" ")

private fun SemanticsNode.describe(): String =
    "nodo $id «${name().take(DESCRIPTION_LENGTH)}» rol=${config.getOrNull(SemanticsProperties.Role)} "

private fun dp(px: Float, density: Float) = (px / density).toInt()

/** Corre [assertAccessible] al terminar cada test, sobre lo que quedó en pantalla. */
class AccessibilityChecks(private val compose: ComposeTestRule) : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            base.evaluate()
            if (description.getAnnotation(SkipAccessibilityChecks::class.java) == null) compose.assertAccessible()
        }
    }
}

/** Para tests que terminan sin contenido o con contenido ajeno (mapas nativos). Explicar el motivo. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class SkipAccessibilityChecks(val reason: String)

private const val MIN_TOUCH_DP = 48f
private const val ROUNDING_PX = 0.5f
private const val DESCRIPTION_LENGTH = 40

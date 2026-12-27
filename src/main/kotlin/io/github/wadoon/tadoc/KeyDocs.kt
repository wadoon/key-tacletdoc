package io.github.wadoon.tadoc

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.io.File

data class KeyParameter(
    val name: String,
    val type: String,
    val description: String,
    val kind: String?,
    val required: Boolean,
    val position: Int?,
    val varargs: Boolean,
)

data class KeySignature(
    val parameters: List<KeyParameter>,
    val documentation: String,
    val negated: Boolean,
)

data class KeyDocEntry(
    val name: String,
    val documentation: String,
    val signatures: List<KeySignature>,
    val category: String?,
    val deprecated: Boolean,
    val aliases: List<String>,
)

data class KeyDocSet(
    val varconds: List<KeyDocEntry>,
    val scriptCommands: List<KeyDocEntry>,
    val transformers: List<KeyDocEntry>,
)

/** Reads a JSON doc file from [folder] if given, else from bundled `/key-docs/` resources. */
class KeyDocsSource(
    val folder: File? = null,
) {
    fun read(name: String): String {
        if (folder != null) {
            val f = File(folder, name)
            check(f.isFile) { "key docs: cannot find $name in ${folder.absolutePath}" }
            return f.readText()
        }
        val stream = KeyDocsSource::class.java.getResourceAsStream("/key-docs/$name")
            ?: error("key docs: cannot find bundled resource /key-docs/$name")
        return stream.use { it.readBytes().decodeToString() }
    }
}

object KeyDocs {
    fun load(source: KeyDocsSource): KeyDocSet =
        KeyDocSet(
            varconds = loadOne(source, "varconds.json"),
            scriptCommands = loadOne(source, "script-commands.json"),
            transformers = loadOne(source, "code-transformers.json"),
        )

    private fun loadOne(source: KeyDocsSource, name: String): List<KeyDocEntry> {
        val text = source.read(name)
        return try {
            parseKeyDocs(text)
        } catch (e: Exception) {
            throw IllegalStateException("key docs: cannot parse $name: ${e.message}", e)
        }
    }
}

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.bool(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.booleanOrNull ?: false

private fun JsonObject.int(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private fun JsonObject.arr(key: String): JsonArray =
    this[key] as? JsonArray ?: JsonArray(emptyList())

private fun JsonElement.obj(): JsonObject =
    this as? JsonObject ?: JsonObject(emptyMap())

fun parseKeyDocs(json: String): List<KeyDocEntry> {
    val root = Json.parseToJsonElement(json)
    val array = root as? JsonArray ?: error("key docs: expected a JSON array")
    return array.map { el ->
        val o = el.obj()
        val signatures =
            o.arr("signatures").map { sEl ->
                val s = sEl.obj()
                val params =
                    s.arr("parameters").map { pEl ->
                        val p = pEl.obj()
                        KeyParameter(
                            name = p.str("name") ?: "",
                            type = p.str("type") ?: "",
                            description = p.str("description") ?: "",
                            kind = p.str("kind"),
                            required = p.bool("required"),
                            position = p.int("position"),
                            varargs = p.bool("varargs"),
                        )
                    }
                KeySignature(
                    parameters = params,
                    documentation = s.str("documentation") ?: "",
                    negated = s.bool("negated"),
                )
            }
        KeyDocEntry(
            name = o.str("name") ?: "",
            documentation = o.str("documentation") ?: "",
            signatures = signatures,
            category = o.str("category"),
            deprecated = o.bool("deprecated"),
            aliases = o.arr("aliases").mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
        )
    }
}

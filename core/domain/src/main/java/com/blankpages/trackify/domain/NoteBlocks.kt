package com.blankpages.trackify.domain

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import org.json.JSONArray
import org.json.JSONObject

data class NoteBlock(val type: Type, val text: String, val lineIndex: Int, val checked: Boolean = false) {
    enum class Type { PARAGRAPH, HEADING, BULLET, TASK }
}

object NoteBlocks {
    private val checkedTask = Regex("^\\[x\\]\\s?(.*)$", RegexOption.IGNORE_CASE)
    private val uncheckedTask = Regex("^\\[ \\]\\s?(.*)$")

    fun parse(content: String): List<NoteBlock> {
        val rust = TrackifyRustBridge.evalValue("note_parse", JSONObject().put("content", content))
        if (rust is JSONArray) {
            return List(rust.length()) { i ->
                val o = rust.getJSONObject(i)
                val type = runCatching {
                    NoteBlock.Type.valueOf(o.optString("type"))
                }.getOrDefault(NoteBlock.Type.PARAGRAPH)
                NoteBlock(
                    type = type,
                    text = o.optString("text"),
                    lineIndex = o.optInt("lineIndex", i),
                    checked = o.optBoolean("checked", false),
                )
            }
        }
        if (content.isBlank()) return emptyList()
        return content.lines().mapIndexed { index, line ->
            val checkedMatch = checkedTask.matchEntire(line)
            val uncheckedMatch = uncheckedTask.matchEntire(line)
            when {
                line.startsWith("# ") -> NoteBlock(NoteBlock.Type.HEADING, line.removePrefix("# "), index)
                line.startsWith("- ") -> NoteBlock(NoteBlock.Type.BULLET, line.removePrefix("- "), index)
                checkedMatch != null -> NoteBlock(NoteBlock.Type.TASK, checkedMatch.groupValues[1], index, true)
                uncheckedMatch != null -> NoteBlock(NoteBlock.Type.TASK, uncheckedMatch.groupValues[1], index)
                else -> NoteBlock(NoteBlock.Type.PARAGRAPH, line, index)
            }
        }
    }

    fun serialize(blocks: List<NoteBlock>): String {
        val arr = JSONArray()
        blocks.forEach { block ->
            arr.put(
                JSONObject().put(
                    "type",
                    block.type.name,
                ).put("text", block.text).put("lineIndex", block.lineIndex).put("checked", block.checked),
            )
        }
        val rust = TrackifyRustBridge.evalValue("note_serialize", JSONObject().put("blocks", arr))
        if (rust is String) return rust
        return blocks.joinToString("\n") { block ->
            when (block.type) {
                NoteBlock.Type.HEADING -> "# ${block.text}"
                NoteBlock.Type.BULLET -> "- ${block.text}"
                NoteBlock.Type.TASK -> if (block.checked) "[x] ${block.text}" else "[ ] ${block.text}"
                NoteBlock.Type.PARAGRAPH -> block.text
            }
        }.trimEnd()
    }
}

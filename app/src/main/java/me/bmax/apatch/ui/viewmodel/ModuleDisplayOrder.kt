package me.bmax.apatch.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.bmax.apatch.APApplication
import org.json.JSONArray

internal class ModuleDisplayOrder(private val key: String) {
    private val prefs = APApplication.sharedPreferences
    private var savedIds by mutableStateOf(readOrder())

    private fun readOrder(): List<String> = runCatching {
        val array = JSONArray(prefs.getString(key, null) ?: "[]")
        List(array.length()) { array.getString(it) }.distinct()
    }.getOrDefault(emptyList())

    fun <T> apply(modules: List<T>, id: (T) -> String): List<T> {
        if (savedIds.isEmpty()) return modules
        val positions = savedIds.withIndex().associate { it.value to it.index }
        return modules.sortedBy { positions[id(it)] ?: Int.MAX_VALUE }
    }

    fun move(ids: List<String>, id: String, targetId: String) {
        val from = ids.indexOf(id)
        val position = ids.indexOf(targetId)
        if (from < 0 || position < 0 || from == position) return

        val reordered = ids.toMutableList()
        reordered.add(position, reordered.removeAt(from))
        val currentIds = ids.toSet()
        val next = reordered.iterator()
        savedIds = savedIds.map { if (it in currentIds) next.next() else it } + next.asSequence().toList()
        prefs.edit { putString(key, JSONArray(savedIds).toString()) }
    }
}

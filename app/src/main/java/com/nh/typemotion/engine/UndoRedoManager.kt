package com.nh.typemotion.engine

import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ProjectJsonCodec

class UndoRedoManager(private val maxEntries: Int = 50) {

    data class Snapshot(
        val label: String,
        val json: String
    )

    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun recordBeforeChange(currentProject: Project, actionLabel: String) {
        val snap = Snapshot(actionLabel, ProjectJsonCodec.encode(currentProject))
        undoStack.addLast(snap)
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(currentProject: Project): Project? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        redoStack.addLast(Snapshot(prev.label, ProjectJsonCodec.encode(currentProject)))
        return ProjectJsonCodec.decode(prev.json)
    }

    fun redo(currentProject: Project): Project? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(Snapshot(next.label, ProjectJsonCodec.encode(currentProject)))
        return ProjectJsonCodec.decode(next.json)
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

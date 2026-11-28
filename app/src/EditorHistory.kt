package com.example.notebook.ui.editor

import com.example.notebook.domain.model.EditorCommand

/**
 * 轻量命令栈，只记录可逆编辑操作。
 * 数据保存仍由 Repository 负责，命令栈用于恢复用户刚才的编辑动作。
 */
internal class EditorHistory(
    private val capacity: Int = 50
) {
    private val undoStack = ArrayDeque<EditorCommand>()
    private val redoStack = ArrayDeque<EditorCommand>()

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    fun record(command: EditorCommand) {
        undoStack.addLast(command)
        while (undoStack.size > capacity) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): EditorCommand? {
        val command = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(command)
        return command
    }

    fun redo(): EditorCommand? {
        val command = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(command)
        return command
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

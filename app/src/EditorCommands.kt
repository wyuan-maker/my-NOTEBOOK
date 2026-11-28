package com.example.notebook.domain.model

/** 编辑操作的领域快照，撤销和重做不依赖 Compose 或数据库状态。 */
sealed interface EditorCommand {
    data class SaveStroke(val before: InkStroke?, val after: InkStroke) : EditorCommand
    data class ReplaceStrokes(
        val pageId: String,
        val before: List<InkStroke>,
        val after: List<InkStroke>
    ) : EditorCommand
    data class AddPage(val beforePageCount: Int, val pageId: String, val backgroundType: String) : EditorCommand
    data class DeletePage(
        val pageId: String,
        val pageIndex: Int,
        val backgroundType: String,
        val strokes: List<InkStroke>
    ) : EditorCommand
    data class MovePages(val beforePageIds: List<String>, val afterPageIds: List<String>) : EditorCommand
}

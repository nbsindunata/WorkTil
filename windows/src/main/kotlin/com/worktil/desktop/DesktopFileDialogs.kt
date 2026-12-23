package com.worktil.desktop

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

object DesktopFileDialogs {
    fun pickSingleFile(title: String = "Select File"): File? {
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        dialog.isVisible = true
        val dir = dialog.directory ?: return null
        val file = dialog.file ?: return null
        return File(dir, file)
    }

    fun pickMultipleFiles(title: String = "Select Files"): List<File> {
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        dialog.isMultipleMode = true
        dialog.isVisible = true
        return dialog.files?.toList().orEmpty()
    }

    fun saveFile(title: String = "Save File", defaultName: String = "output.pdf"): File? {
        val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
        dialog.file = defaultName
        dialog.isVisible = true
        val dir = dialog.directory ?: return null
        val file = dialog.file ?: return null
        return File(dir, file)
    }
}

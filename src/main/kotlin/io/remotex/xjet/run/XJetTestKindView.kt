package io.remotex.xjet.run

import com.intellij.icons.AllIcons
import com.intellij.ide.macro.MacrosDialog
import com.intellij.javascript.testFramework.util.TestFullNameView
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.components.fields.ExtendableTextComponent
import com.intellij.ui.components.fields.ExtendableTextField
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.SwingHelper
import com.intellij.webcore.ui.PathShortener
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Direct equivalent of JetBrains' bundled `MochaTestKindView` and the
 * `Mocha{Directory,TestFile,Suite,Test}View` implementations. Each radio
 * option owns a small panel that swaps in below the radio row.
 *
 * Suite/Test name fields use [TestFullNameView] — the same widget the Jest,
 * Mocha, and Vitest run-config editors use. Its `[...]` button opens a popup
 * with per-segment add / remove / edit / reorder controls.
 */
sealed class XJetTestKindView {
    abstract val component: JComponent
    abstract fun resetFrom(settings: XJetRunSettings)
    abstract fun applyTo(settings: XJetRunSettings)

    object All : XJetTestKindView() {
        override val component: JComponent = JPanel()
        override fun resetFrom(settings: XJetRunSettings) {}
        override fun applyTo(settings: XJetRunSettings) {}
    }

    class Directory(project: Project) : XJetTestKindView() {
        private val field = browseFolderField(project, "Test Directory")
        override val component: JComponent = FormBuilder.createFormBuilder()
            .setAlignLabelOnRight(false)
            .addLabeledComponent("Test &directory:", field)
            .panel

        override fun resetFrom(settings: XJetRunSettings) { field.text = settings.testDirPath }
        override fun applyTo(settings: XJetRunSettings) { settings.testDirPath = field.text.trim() }
    }

    class File(project: Project) : XJetTestKindView() {
        private val field = browseFileField(project, "Test File")
        override val component: JComponent = FormBuilder.createFormBuilder()
            .setAlignLabelOnRight(false)
            .addLabeledComponent("Test &file:", field)
            .panel

        override fun resetFrom(settings: XJetRunSettings) { field.text = settings.testFilePath }
        override fun applyTo(settings: XJetRunSettings) { settings.testFilePath = field.text.trim() }
    }

    class Suite(project: Project) : XJetTestKindView() {
        private val fileField = browseFileField(project, "Test File")
        private val nameView = TestFullNameView("Suite Name")
        override val component: JComponent = FormBuilder.createFormBuilder()
            .setAlignLabelOnRight(false)
            .addLabeledComponent("Test &file:", fileField)
            .addLabeledComponent("&Suite name:", nameView.component)
            .panel

        override fun resetFrom(settings: XJetRunSettings) {
            fileField.text = settings.testFilePath
            nameView.names = settings.testNameSegments()
        }

        override fun applyTo(settings: XJetRunSettings) {
            settings.testFilePath = fileField.text.trim()
            settings.setTestNameSegments(nameView.names)
        }
    }

    class Test(project: Project) : XJetTestKindView() {
        private val fileField = browseFileField(project, "Test File")
        private val nameView = TestFullNameView("Test Name")
        override val component: JComponent = FormBuilder.createFormBuilder()
            .setAlignLabelOnRight(false)
            .addLabeledComponent("Test &file:", fileField)
            .addLabeledComponent("&Test name:", nameView.component)
            .panel

        override fun resetFrom(settings: XJetRunSettings) {
            fileField.text = settings.testFilePath
            nameView.names = settings.testNameSegments()
        }

        override fun applyTo(settings: XJetRunSettings) {
            settings.testFilePath = fileField.text.trim()
            settings.setTestNameSegments(nameView.names)
        }
    }

    companion object {
        fun forKind(scope: XJetScope, project: Project): XJetTestKindView = when (scope) {
            XJetScope.ALL -> All
            XJetScope.DIRECTORY -> Directory(project)
            XJetScope.FILE -> File(project)
            XJetScope.SUITE -> Suite(project)
            XJetScope.TEST -> Test(project)
        }

        /**
         * Replicates JetBrains' `MochaTestFileView` ctor: plain
         * [TextFieldWithBrowseButton], `PathShortener`, and
         * `SwingHelper.installFileCompletionAndBrowseDialog`. Then attaches a
         * `+` extension that opens the macro picker — per the user's request,
         * macro insertion lives only on test-file / test-directory fields.
         */
        private fun browseFileField(project: Project, title: String): TextFieldWithBrowseButton {
            val inner = ExtendableTextField()
            val field = TextFieldWithBrowseButton(inner)
            PathShortener.enablePathShortening(field.textField, null)
            val descriptor: FileChooserDescriptor =
                @Suppress("DEPRECATION")
                FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor().withTitle(title)
            SwingHelper.installFileCompletionAndBrowseDialog(project, field, descriptor)
            attachMacroPlus(inner)
            return field
        }

        private fun browseFolderField(project: Project, title: String): TextFieldWithBrowseButton {
            val inner = ExtendableTextField()
            val field = TextFieldWithBrowseButton(inner)
            PathShortener.enablePathShortening(field.textField, null)
            val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor().withTitle(title)
            SwingHelper.installFileCompletionAndBrowseDialog(project, field, descriptor)
            attachMacroPlus(inner)
            return field
        }

        private fun attachMacroPlus(field: ExtendableTextField) {
            val ext = ExtendableTextComponent.Extension.create(
                AllIcons.General.InlineAdd,
                AllIcons.General.InlineAddHover,
                "Insert macro…"
            ) { MacrosDialog.show(field) }
            field.addExtension(ext)
        }
    }
}

private var TestFullNameView.names: List<String>
    get() = this.getNames()
    set(value) { this.setNames(value) }

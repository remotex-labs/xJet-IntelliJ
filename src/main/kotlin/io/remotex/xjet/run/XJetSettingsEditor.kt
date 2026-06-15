package io.remotex.xjet.run

import com.intellij.execution.configuration.EnvironmentVariablesData
import com.intellij.execution.configuration.EnvironmentVariablesTextFieldWithBrowseButton
import com.intellij.javascript.nodejs.interpreter.NodeJsInterpreterField
import com.intellij.javascript.nodejs.interpreter.NodeJsInterpreterRef
import com.intellij.javascript.nodejs.util.NodePackage
import com.intellij.javascript.nodejs.util.NodePackageField
import com.intellij.javascript.nodejs.util.NodePackageRef
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.SettingsEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.RawCommandLineEditor
import com.intellij.ui.components.JBRadioButton
import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.SwingHelper
import com.intellij.util.ui.UIUtil
import com.intellij.webcore.ui.PathShortener
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.util.EnumMap
import javax.swing.ButtonGroup
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Field layout, per the user's spec:
 *
 *   Name                              (provided by the run-config infra)
 *   Configuration file:               [TextFieldWithBrowseButton + macros]
 *   ─── separator ───
 *   Node runtime:                     [NodeJsInterpreterField]
 *   Node options:                     [RawCommandLineEditor]
 *   xJet package:                     [NodePackageField]
 *   Working directory:                [TextFieldWithBrowseButton + macros]   (defaults to project root)
 *   xJet options:                     [RawCommandLineEditor]
 *   Environment variables:            [EnvironmentVariablesTextFieldWithBrowseButton]
 *   ─── separator ───
 *           ( ) All tests  ( ) Directory  ( ) Test file  ( ) Suite  ( ) Test     (centred)
 *   [selected-kind view]
 *
 * Path fields support `$PROJECT_DIR$`, `$FILE_DIR$`, etc. through
 * [MacrosDialog.addMacroSupport]. The test/suite name fields use a
 * [XJetNameListPanel] so users can build an ancestry path with the standard
 * + / − / ✎ / ↑ / ↓ toolbar.
 */
class XJetSettingsEditor(private val project: Project) : SettingsEditor<XJetRunConfiguration>() {

    private val configFileField = createBrowseFileField(
        "xJet Configuration File",
        "Leave blank to auto-detect xJet/config.xjet.ts"
    )

    private val nodeField = NodeJsInterpreterField(project, false)
    private val nodeOptions = RawCommandLineEditor()
    private val packageField = NodePackageField(nodeField, "@remotex-labs/xjet")
    private val workingDirField = createBrowseFolderField("Working Directory")
    private val xjetOptions = RawCommandLineEditor()
    private val envField = EnvironmentVariablesTextFieldWithBrowseButton()

    private val radioMap = EnumMap<XJetScope, JBRadioButton>(XJetScope::class.java)
    private val viewMap = EnumMap<XJetScope, XJetTestKindView>(XJetScope::class.java)
    private val selectedKindPanel = JPanel(BorderLayout())

    init {
        for (scope in XJetScope.values()) {
            radioMap[scope] = JBRadioButton(UIUtil.replaceMnemonicAmpersand(scope.label()))
            viewMap[scope] = XJetTestKindView.forKind(scope, project)
        }
        ButtonGroup().apply { radioMap.values.forEach { add(it) } }
        radioMap[XJetScope.ALL]!!.isSelected = true

        for ((scope, button) in radioMap) {
            button.addActionListener { if (button.isSelected) setSelectedView(scope) }
        }
    }

    private fun setSelectedView(scope: XJetScope) {
        val view = viewMap.getValue(scope)
        selectedKindPanel.removeAll()
        selectedKindPanel.add(view.component, BorderLayout.CENTER)
        selectedKindPanel.revalidate()
        selectedKindPanel.repaint()
    }

    /** Centred horizontal row of radio buttons (the user asked for centring; Mocha is left-aligned). */
    private fun createTestKindRadioRow(): JPanel {
        val panel = JPanel(FlowLayout(FlowLayout.CENTER, JBUIScale.scale(30), 0))
        panel.border = JBUI.Borders.empty(4, 0)
        for (scope in XJetScope.values()) {
            panel.add(radioMap[scope])
        }
        return panel
    }

    override fun createEditor(): JComponent {
        return FormBuilder.createFormBuilder()
            .setAlignLabelOnRight(false)
            .addLabeledComponent("&Configuration file:", configFileField)
            .addSeparator(8)
            .addLabeledComponent("&Node runtime:", nodeField)
            .addLabeledComponent("Node &options:", nodeOptions)
            .addLabeledComponent("x&Jet package:", packageField)
            .addLabeledComponent("&Working directory:", workingDirField)
            .addLabeledComponent("xJet o&ptions:", xjetOptions)
            .addLabeledComponent("&Environment variables:", envField)
            .addSeparator(8)
            .addComponent(createTestKindRadioRow())
            .addComponent(selectedKindPanel)
            .addComponentFillVertically(JPanel(), 0)
            .panel
    }

    private fun selectedScope(): XJetScope =
        radioMap.entries.firstOrNull { it.value.isSelected }?.key ?: XJetScope.ALL

    override fun resetEditorFrom(s: XJetRunConfiguration) {
        val v = s.settings
        nodeField.interpreterRef = if (v.nodeInterpreterRef.isBlank())
            NodeJsInterpreterRef.createProjectRef()
        else
            NodeJsInterpreterRef.create(v.nodeInterpreterRef)

        nodeOptions.text = v.nodeOptions
        // Default the working directory to the project root when not set.
        workingDirField.text = v.workingDir.ifBlank { project.basePath.orEmpty() }
        envField.data = EnvironmentVariablesData.create(v.envs, v.passParentEnvs)
        if (v.xjetPackageDir.isNotBlank()) {
            packageField.selectedRef = NodePackageRef.create(NodePackage(v.xjetPackageDir))
        }
        configFileField.text = v.configPath
        xjetOptions.text = v.xjetOptions

        for ((scope, view) in viewMap) {
            view.resetFrom(v)
            radioMap[scope]!!.isSelected = (scope == v.scope)
        }
        setSelectedView(v.scope)
    }

    override fun applyEditorTo(s: XJetRunConfiguration) {
        val v = s.settings
        v.nodeInterpreterRef = nodeField.interpreterRef.referenceName
        v.nodeOptions = nodeOptions.text
        v.workingDir = workingDirField.text.trim()

        val envData = envField.data
        v.envs = envData.envs.toMutableMap()
        v.passParentEnvs = envData.isPassParentEnvs

        v.xjetPackageDir = packageField.selectedRef
            .constantPackage?.systemDependentPath.orEmpty()
        v.configPath = configFileField.text.trim()
        v.xjetOptions = xjetOptions.text

        val scope = selectedScope()
        v.scope = scope
        viewMap.getValue(scope).applyTo(v)
    }

    private fun createBrowseFolderField(title: String): TextFieldWithBrowseButton {
        val field = TextFieldWithBrowseButton()
        PathShortener.enablePathShortening(field.textField, null)
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor().withTitle(title)
        SwingHelper.installFileCompletionAndBrowseDialog(project, field, descriptor)
        return field
    }

    private fun createBrowseFileField(title: String, description: String?): TextFieldWithBrowseButton {
        val field = TextFieldWithBrowseButton()
        PathShortener.enablePathShortening(field.textField, null)
        @Suppress("DEPRECATION")
        val descriptor = FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor().withTitle(title)
        SwingHelper.installFileCompletionAndBrowseDialog(project, field, descriptor)
        if (description != null) field.textField.toolTipText = description
        return field
    }
}

private fun XJetScope.label(): String = when (this) {
    XJetScope.ALL -> "&All tests"
    XJetScope.DIRECTORY -> "&Directory"
    XJetScope.FILE -> "Test &file"
    XJetScope.SUITE -> "&Suite"
    XJetScope.TEST -> "&Test"
}

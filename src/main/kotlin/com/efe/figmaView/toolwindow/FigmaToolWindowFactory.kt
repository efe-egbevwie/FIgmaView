package com.efe.figmaView.toolwindow

import com.efe.figmaView.util.urlIsFigmaDesignFileUrl
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComponentValidator
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.ui.content.ContentFactory
import com.intellij.ui.jcef.JBCefApp
import com.intellij.util.ui.JBUI
import java.awt.Component
import java.awt.Dimension
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.util.function.Supplier
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JTextArea

class FigmaToolWindowFactory : ToolWindowFactory, DumbAware {


    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = if (JBCefApp.isSupported()) {
            createUrlEntryPanel(project, toolWindow)
        } else {
            createJcefUnavailablePanel()
        }

        val content = ContentFactory.getInstance().createContent(panel, "Home", false)
        content.isCloseable = false
        toolWindow.contentManager.addContent(content)

        if (JBCefApp.isSupported()) {
            FigmaToolWindowHelper.restorePersistedTabs(project, toolWindow)
        }
    }

    private fun createJcefUnavailablePanel(): JPanel {
        val card = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = JBUI.Borders.empty(16)

            add(JBLabel("JCEF is required").apply {
                font = font.deriveFont(Font.BOLD, 16f)
                alignmentX = Component.CENTER_ALIGNMENT
            })
            add(Box.createVerticalStrut(JBUI.scale(12)))
            add(
                JTextArea(
                    "This plugin requires the JCEF (Chromium Embedded Framework) runtime.\n\n" +
                            "To enable it:\n" +
                            "1. Open Help → Find Action  (Shift+Ctrl+A / ⇧⌘A)\n" +
                            "2. Search for \"Choose Boot Java Runtime for the IDE\"\n" +
                            "3. Select a JetBrains Runtime that includes JCEF\n" +
                            "4. Restart the IDE"
                ).apply {
                    font = font.deriveFont(Font.PLAIN, 13f)
                    isEditable = false
                    isOpaque = false
                    alignmentX = Component.CENTER_ALIGNMENT
                    background = null
                    border = null
                })
        }

        return JPanel(GridBagLayout()).apply {
            add(card, GridBagConstraints())
        }
    }

    private fun createUrlEntryPanel(project: Project, toolWindow: ToolWindow): JPanel {
        val urlField = JBTextField().apply {
            columns = 30
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            alignmentX = Component.LEFT_ALIGNMENT
        }

        val goButton = JButton("Go").apply {
            alignmentX = Component.LEFT_ALIGNMENT
        }

        val validator = ComponentValidator(toolWindow.disposable)
            .withValidator(
                Supplier {
                    val text = urlField.text.trim()
                    if (text.isNotEmpty() && !urlIsFigmaDesignFileUrl(text)) {
                        ValidationInfo("Invalid Figma URL", urlField)
                    } else null
                }
            )
            .installOn(urlField)

        fun openNewFigmaTab() {
            validator.revalidate()
            val url = urlField.text.trim()
            if (urlIsFigmaDesignFileUrl(url = url)) {
                FigmaToolWindowHelper.openUrl(project, url)
            }
        }

        urlField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_ENTER) openNewFigmaTab()
            }
        })

        goButton.addActionListener { openNewFigmaTab() }

        val card = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = JBUI.Borders.empty(16)

            add(JBLabel("Enter a Figma file URL").apply {
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(JBUI.scale(6)))
            add(urlField)
            add(Box.createVerticalStrut(JBUI.scale(8)))
            add(goButton)
        }

        return JPanel(GridBagLayout()).apply {
            add(card, GridBagConstraints())
        }
    }
}

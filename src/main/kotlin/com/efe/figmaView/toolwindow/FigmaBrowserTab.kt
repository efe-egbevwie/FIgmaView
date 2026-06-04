package com.efe.figmaView.toolwindow

import com.efe.figmaView.util.urlIsFigmaPopup
import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.*
import com.intellij.openapi.ui.SimpleToolWindowPanel
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.registry.Registry
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.util.ui.JBUI
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import java.awt.BorderLayout
import javax.swing.JPanel
import javax.swing.JProgressBar
import javax.swing.SwingUtilities

class FigmaBrowserTab(
    fileUrl: String,
    private val onPageUrlChanged: (String) -> Unit = {},
    private val onPopup: (String) -> Unit = {},
) : Disposable {
    val browser: JBCefBrowser = JBCefBrowser.createBuilder()
        .setOffScreenRendering(true)
        .setEnableOpenDevToolsMenuItem(true)
        .setMouseWheelEventEnable(true)
        .setWindowlessFramerate(120)
        .setUrl(fileUrl)
        .build()
    private val progressBar = JProgressBar().apply {
        isIndeterminate = true
        isVisible = false
        border = JBUI.Borders.empty(4)
    }

    val browserPanel: SimpleToolWindowPanel = SimpleToolWindowPanel(true, true).also { panel ->
        val toolbar = ActionManager.getInstance().createActionToolbar(
            "FigmaBrowserToolbar",
            DefaultActionGroup(
                BackAction(browser),
                ForwardAction(browser),
                ReloadAction(browser),
            ),
            true,
        ).also { it.targetComponent = panel }

        panel.toolbar = toolbar.component

        val content = JPanel(BorderLayout()).apply {
            add(progressBar, BorderLayout.NORTH)
            add(browser.component, BorderLayout.CENTER)
        }
        panel.setContent(content)
    }

    init {
        setScrollWheelFactor()

        Disposer.register(this, browser)

        browser.jbCefClient.addLoadHandler(object : CefLoadHandlerAdapter() {
            override fun onLoadingStateChange(
                browser: CefBrowser?,
                isLoading: Boolean,
                canGoBack: Boolean,
                canGoForward: Boolean,
            ) {
                SwingUtilities.invokeLater {
                    progressBar.isVisible = isLoading
                    if (!isLoading) {
                        browser?.url?.let(onPageUrlChanged)
                    }
                }
            }
        }, browser.cefBrowser)

        browser.jbCefClient.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
            override fun onBeforePopup(
                browser: CefBrowser?,
                frame: CefFrame?,
                targetUrl: String?,
                targetFrameName: String?,
            ): Boolean {
                if (targetUrl != null && urlIsFigmaPopup(targetUrl)) {
                    SwingUtilities.invokeLater { onPopup(targetUrl) }
                    return true
                }
                return false
            }
        }, browser.cefBrowser)
    }

    override fun dispose() {
        resetScrollWheelFactor()
    }

    private fun setScrollWheelFactor(){
        Registry.get("ide.browser.jcef.osr.wheelRotation.factor").setValue(3)
    }

    private fun resetScrollWheelFactor(){
        Registry.get("ide.browser.jcef.osr.wheelRotation.factor").setValue(10)
    }

}

private class BackAction(private val browser: JBCefBrowser) :
    AnAction("Back", "Go back", AllIcons.Actions.Back) {

    override fun getActionUpdateThread() = ActionUpdateThread.EDT
    override fun actionPerformed(e: AnActionEvent) = browser.cefBrowser.goBack()
    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = browser.cefBrowser.canGoBack()
    }
}

private class ForwardAction(private val browser: JBCefBrowser) :
    AnAction("Forward", "Go forward", AllIcons.Actions.Forward) {

    override fun getActionUpdateThread() = ActionUpdateThread.EDT
    override fun actionPerformed(e: AnActionEvent) = browser.cefBrowser.goForward()
    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = browser.cefBrowser.canGoForward()
    }
}

private class ReloadAction(private val browser: JBCefBrowser) :
    AnAction("Reload", "Reload page", AllIcons.Actions.Refresh) {

    override fun actionPerformed(e: AnActionEvent) = browser.cefBrowser.reload()
}
package com.efe.figmaView.toolwindow

import com.efe.figmaView.util.extractFigmaFileName
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.Content
import com.intellij.ui.content.ContentFactory
import com.intellij.ui.content.ContentManagerEvent
import com.intellij.ui.content.ContentManagerListener
import java.awt.GridBagLayout
import javax.swing.JLabel
import javax.swing.JPanel

object FigmaToolWindowHelper {
    const val ID: String = "FigmaView"
    private val URL_KEY: Key<String> = Key.create("figma.toolwindow.url")

    fun openUrl(project: Project, url: String) {
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow(ID) ?: return
        val normalizedUrl = normalizeUrl(url)
        val existing = toolWindow.contentManager.contents.firstOrNull { it.getUserData(URL_KEY) == normalizedUrl }

        if (existing != null) {
            toolWindow.openAndFocusExistingTab(existing)
        } else {
            toolWindow.addBrowserTab(project, normalizedUrl, activate = true)
        }
    }

    fun restorePersistedTabs(project: Project, toolWindow: ToolWindow) {
        ProjectService.getInstance(project).openUrls.forEach { url ->
            toolWindow.addBrowserTab(project, url, activate = false)
        }
    }

    private fun ToolWindow.openAndFocusExistingTab(content: Content) {
        contentManager.setSelectedContent(content)
        activate(null, true)
    }

    private fun ToolWindow.addBrowserTab(project: Project, url: String, activate: Boolean) {
        ProjectService.getInstance(project).addUrl(url)

        if (activate) {
            val content = ContentFactory.getInstance().createContent(null, makeTitle(url), false)
            content.putUserData(URL_KEY, url)
            val tab = FigmaBrowserTab(
                fileUrl = url,
                onPageUrlChanged = { newUrl ->
                    val previousUrl = content.getUserData(URL_KEY) ?: url
                    content.displayName = makeTitle(newUrl)
                    content.putUserData(URL_KEY, newUrl)
                    ProjectService.getInstance(project).updateUrl(previousUrl, newUrl)
                },
                onPopup = { popupUrl -> openUrl(project, popupUrl) },
            )
            content.component = tab.browserPanel
            content.isCloseable = true
            content.setDisposer(tab.browser)
            contentManager.addContentManagerListener(object : ContentManagerListener {
                override fun contentRemoved(event: ContentManagerEvent) {
                    if (event.content == content) {
                        ProjectService.getInstance(project).removeUrl(content.getUserData(URL_KEY) ?: url)
                        contentManager.removeContentManagerListener(this)
                    }
                }
            })
            contentManager.addContent(content)
            contentManager.setSelectedContent(content)
            this.activate(null, true)
        } else {
            val content = ContentFactory.getInstance().createContent(placeholderPanel(), makeTitle(url), false)
            content.putUserData(URL_KEY, url)
            content.isCloseable = true
            contentManager.addContentManagerListener(object : ContentManagerListener {
                private var initialized = false

                override fun selectionChanged(event: ContentManagerEvent) {
                    if (event.content != content || initialized) return
                    initialized = true
                    val tab = FigmaBrowserTab(
                        fileUrl = url,
                        onPageUrlChanged = { newUrl ->
                            val previousUrl = content.getUserData(URL_KEY) ?: url
                            content.displayName = makeTitle(newUrl)
                            content.putUserData(URL_KEY, newUrl)
                            ProjectService.getInstance(project).updateUrl(previousUrl, newUrl)
                        },
                        onPopup = { popupUrl -> openUrl(project, popupUrl) },
                    )
                    content.component = tab.browserPanel
                    content.setDisposer(tab.browser)
                }

                override fun contentRemoved(event: ContentManagerEvent) {
                    if (event.content == content) {
                        ProjectService.getInstance(project).removeUrl(content.getUserData(URL_KEY) ?: url)
                        contentManager.removeContentManagerListener(this)
                    }
                }
            })
            contentManager.addContent(content)
        }
    }

    private fun placeholderPanel() = JPanel(GridBagLayout()).apply {
        add(JLabel("Loading…"))
    }

    private fun makeTitle(url: String): String =
        extractFigmaFileName(url) ?: url

    private fun normalizeUrl(url: String): String =
        if (url.startsWith("http://", ignoreCase = true))
            url.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
        else url
}
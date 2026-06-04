package com.efe.figmaView.toolwindow

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.project.Project

@State(name = "FigmaViewTabsState", storages = [Storage("figmaView.xml")])
@Service(Service.Level.PROJECT)
class ProjectService : PersistentStateComponent<ProjectService.State> {

    data class State (
        var openedUrls: MutableList<String> = mutableListOf()
    )


    private var tabsState = State()

    override fun getState() = tabsState
    override fun loadState(state: State) { tabsState = state }

    fun addUrl(url: String) {
        if (!tabsState.openedUrls.contains(url)) {
            tabsState.openedUrls.add(url)
        }
    }

    fun removeUrl(url: String) {
        tabsState.openedUrls.remove(url)
    }

    fun updateUrl(oldUrl: String, newUrl: String) {
        val index = tabsState.openedUrls.indexOf(oldUrl)
        if (index >= 0) tabsState.openedUrls[index] = newUrl else addUrl(newUrl)
    }

    val openUrls: List<String> get() = tabsState.openedUrls.toList()

    companion object {
        fun getInstance(project: Project): ProjectService =
            project.getService(ProjectService::class.java)
    }
}
package com.rawedit.app

import android.app.Application
import com.rawedit.app.data.ProjectRepository
import com.rawedit.core.plugins.PluginJsRuntime
import com.rawedit.core.plugins.PluginRepository

class RawEditApplication : Application() {
    lateinit var projectRepository: ProjectRepository
        private set
    lateinit var pluginRepository: PluginRepository
        private set
    lateinit var pluginJsRuntime: PluginJsRuntime
        private set

    override fun onCreate() {
        super.onCreate()
        projectRepository = ProjectRepository.create(this)
        pluginRepository = PluginRepository.create(this)
        pluginJsRuntime = PluginJsRuntime(pluginRepository.apiKeyVault)
    }
}

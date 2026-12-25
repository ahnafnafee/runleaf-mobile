package dev.runleaf.hexcode.app

import dev.runleaf.hexcode.firstrun.ConnectResult
import dev.runleaf.hexcode.firstrun.FirstRunEnvironment
import dev.runleaf.hexcode.firstrun.ModelChoice
import dev.runleaf.hexcode.firstrun.ModelTesting
import dev.runleaf.hexcode.firstrun.PairingConnector
import dev.runleaf.hexcode.firstrun.ProjectChoice
import dev.runleaf.mobile.domain.filesystem.FilesystemRepository
import dev.runleaf.mobile.domain.model.ModelRepository
import dev.runleaf.mobile.domain.project.ProjectRepository

/** First run on the app's real services. In Settings ([forSettings]) the model page saves the model and nothing else. */
class HexFirstRunEnvironment(
    private val services: HexServices,
    private val forSettings: Boolean = false,
) : FirstRunEnvironment {
    override val pairing: PairingConnector get() = services.pairing
    override val projects: ProjectRepository get() = services.projects
    override val filesystem: FilesystemRepository get() = services.filesystem
    override val models: ModelRepository get() = services.models
    override val modelTester: ModelTesting get() = services.modelTester

    override suspend fun useServer(result: ConnectResult.Connected) {
        services.useServer(result.profile)
        // The sign-in is renewed once it's a week old (app-plan.md, Sign-in renewal).
        services.settings.setSignedInAt(System.currentTimeMillis())
        val home = runCatching { services.filesystem.getPaths().home }.getOrNull()
        services.settings.setServer(home = home, version = result.version)
    }

    override suspend fun isSameComputer(result: ConnectResult.Connected): Boolean = services.isSameComputer(result)

    override suspend fun switchServer(result: ConnectResult.Connected) =
        services.switchServer(result) { runCatching { services.filesystem.getPaths().home }.getOrNull() }

    override suspend fun saveProject(project: ProjectChoice) = services.settings.setProject(project)

    override suspend fun finish(
        model: ModelChoice,
        name: String,
    ) = if (forSettings) services.settings.setModel(model, name) else services.settings.finishFirstRun(model, name)

    override suspend fun savedModel(): ModelChoice? = services.settings.current().model

    override fun getSpeechModel() {
        services.loadSpeech()
    }
}

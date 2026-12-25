package dev.runleaf.mobile.domain.model

interface ModelRepository {
    suspend fun listModelOptions(directory: String? = null): ModelSelectionCatalog
}

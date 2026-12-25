package dev.runleaf.mobile.domain.live

import dev.runleaf.mobile.domain.session.QuestionRequest
import kotlinx.coroutines.flow.Flow

interface QuestionLiveStore {
    fun observeQuestions(directory: String): Flow<List<QuestionRequest>>

    fun clearCache()

    fun invalidate(directory: String?) {}
}

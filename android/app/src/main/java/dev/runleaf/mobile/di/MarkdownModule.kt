package dev.runleaf.mobile.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.markdown.HighlightCoreHighlightingEngine
import dev.runleaf.mobile.markdown.TextMateHighlightingEngine
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MarkdownModule {
    /**
     * Session Chat code fences on the #872 highlight-core library. It runs on the caller's thread
     * (the message preparer's worker) under its own per-call deadline.
     */
    @Provides
    @Singleton
    fun provideTextMateHighlightingEngine(): TextMateHighlightingEngine = HighlightCoreHighlightingEngine()
}

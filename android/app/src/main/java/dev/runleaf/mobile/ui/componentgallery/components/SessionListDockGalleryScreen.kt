package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafSessionListDock
import dev.runleaf.mobile.ui.components.SessionListFilterTab
import dev.runleaf.mobile.ui.components.SessionListProjectPickerRows
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun SessionListDockGalleryScreen(modifier: Modifier = Modifier) {
    var selectedFilterId by rememberSaveable { mutableStateOf(SessionListFilterTab.ALL_ID) }
    var showCreateError by rememberSaveable { mutableStateOf(false) }
    var oneProject by rememberSaveable { mutableStateOf(false) }
    var showProjectPicker by rememberSaveable { mutableStateOf(false) }
    var showNewSessionPicker by rememberSaveable { mutableStateOf(false) }
    // Null until the picker reorders, so the samples keep their authored order
    // until someone drags one. Lets the gallery exercise reorder and swipe-to-
    // remove on the same rows.
    var worktreeOrder by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var loadStep by rememberSaveable { mutableStateOf(GalleryScopeLoadStep.None) }
    val baseTabs =
        run {
            val base =
                if (oneProject) {
                    sessionListDockGalleryOneProjectFilterTabs
                } else {
                    sessionListDockGalleryFilterTabs
                }
            val order = worktreeOrder ?: return@run base
            val byId = base.associateBy { it.id }
            base.filter { it.isAll } + order.mapNotNull { byId[it] }
        }
    val filterTabs = galleryTabsWithNewProject(base = baseTabs, oneProject = oneProject, load = loadStep.load)

    Box(modifier = modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RunleafChoiceBadge(
                label = "1 project",
                selected = oneProject,
                onClick = {
                    oneProject = !oneProject
                    selectedFilterId =
                        if (oneProject) {
                            sessionListDockGalleryOneProjectFilterTabs.first().id
                        } else {
                            SessionListFilterTab.ALL_ID
                        }
                    loadStep = GalleryScopeLoadStep.None
                },
            )
            RunleafChoiceBadge(
                label = loadStep.label,
                selected = loadStep != GalleryScopeLoadStep.None,
                onClick = {
                    loadStep = loadStep.next()
                    selectedFilterId =
                        when {
                            loadStep != GalleryScopeLoadStep.None -> GALLERY_NEW_PROJECT_WORKTREE
                            oneProject -> sessionListDockGalleryOneProjectFilterTabs.first().id
                            else -> SessionListFilterTab.ALL_ID
                        }
                },
            )
            RunleafChoiceBadge(
                label = "Create error",
                selected = showCreateError,
                onClick = { showCreateError = !showCreateError },
            )
        }

        RunleafSessionListDock(
            filterTabs = filterTabs,
            selectedFilterId = selectedFilterId,
            createError = if (showCreateError) "Could not create session. Try again." else null,
            onOpenProjectPicker = { showProjectPicker = true },
            onFilterSelected = { selectedFilterId = it },
            onAddProject = {},
            onNewSession = {},
            onNewSessionLongPress =
                if (!oneProject) {
                    { showNewSessionPicker = true }
                } else {
                    null
                },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
        )
    }

    RunleafBottomSheet(
        visible = showProjectPicker,
        title = "Filter by project",
        // Half + Keep keeps today's fixed height and keyboard policy; Dismiss would be more
        // natural for this list (#680).
        height = RunleafBottomSheetHeight.Half,
        keyboard = RunleafBottomSheetKeyboard.Keep,
        onDismissRequest = { showProjectPicker = false },
    ) {
        SessionListProjectPickerRows(
            tabs = filterTabs,
            onSelect = { id ->
                selectedFilterId = id
                showProjectPicker = false
            },
            onRemoveProject = { worktree ->
                val remaining = filterTabs.filter { it.id != worktree }
                selectedFilterId = remaining.firstOrNull()?.id ?: selectedFilterId
                showProjectPicker = false
            },
            onReorderProjects = { worktrees -> worktreeOrder = worktrees },
        )
    }

    RunleafBottomSheet(
        visible = showNewSessionPicker,
        title = "New session",
        onDismissRequest = { showNewSessionPicker = false },
    ) {
        filterTabs.filterNot { it.isAll }.forEach { tab ->
            RunleafBottomSheetEntry(
                title = tab.title,
                startDecorator =
                    BottomSheetEntryDecorator.Icon(RunleafIcons.Folder),
                onClick = { showNewSessionPicker = false },
            )
        }
    }
}

internal val sessionListDockGalleryFilterTabs =
    listOf(
        SessionListFilterTab.all(projectCount = 3, hasSessions = true),
        SessionListFilterTab.project(
            worktree = "/Users/example/opencode-mobile",
            title = "opencode-mobile",
            hasSessions = true,
        ),
        SessionListFilterTab.project(worktree = "/Users/example/playground", title = "playground", hasSessions = true),
        SessionListFilterTab.project(worktree = "/Users/example/api-client", title = "api-client", hasSessions = true),
    )

internal val sessionListDockGalleryOneProjectFilterTabs =
    listOf(
        SessionListFilterTab.project(
            worktree = "/Users/example/opencode-mobile",
            title = "opencode-mobile",
            hasSessions = true,
        ),
    )

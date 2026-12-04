package com.madovygabor.maturimate.features.appOnboarding.presentation.subjects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarController
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarKind
import com.madovygabor.maturimate.features.appOnboarding.presentation.profileSetup.error.toUiText
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.domain.LevelChoice
import com.madovygabor.maturimate.features.userProfile.domain.SubjectChoice
import com.madovygabor.maturimate.features.userProfile.domain.SubjectItem
import com.madovygabor.maturimate.features.userProfile.domain.UserProfileRepository
import com.madovygabor.maturimate.features.userProfile.domain.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.madovygabor.maturimate.core.presentation.utils.readOrNull

data class SubjectsUiState(
    val role: UserRole? = null,
    val items: List<SubjectItem> = emptyList(),
    val level: LevelChoice? = null,
    val saving: Boolean = false,
) {
    val needsLevel: Boolean get() = SubjectChoice.needsLevel(items)
    val canContinue: Boolean get() = SubjectChoice.isValid(items, level) && !saving
}

/**
 * The subjects question: compulsory subjects come from the teaching language and are locked for
 * students; English also asks for its level (docs/onboarding/README.md, section 3). A teacher
 * gets the subjects of both school languages and picks English B1 and B2 as two subjects.
 */
class SubjectsViewModel(
    private val repository: UserProfileRepository,
    private val snackbarController: SnackbarController,
) : ViewModel() {

    private val _state = MutableStateFlow(SubjectsUiState())
    val state: StateFlow<SubjectsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = readOrNull { repository.currentProfile() }
            val role = profile?.role
            val saved = profile?.subjects.orEmpty()
            val items = SubjectChoice.items(role, profile?.teachingLanguage, saved)
            val savedLevel = SubjectChoice.savedLevel(role, saved)
            _state.update {
                it.copy(
                    role = role,
                    items = items,
                    level = it.level ?: savedLevel,
                )
            }
        }
    }

    fun onToggled(subject: CatalogSubject) {
        _state.update { state ->
            state.copy(items = state.items.map { item ->
                if (item.subject == subject && !item.locked) item.copy(selected = !item.selected) else item
            })
        }
    }

    fun onLevelSelected(level: LevelChoice) {
        _state.update { it.copy(level = level) }
    }

    /** Saves the chosen subjects, then calls [onSaved] with the user's role. */
    fun onNext(onSaved: (UserRole?) -> Unit) {
        val current = _state.value
        if (!current.canContinue) return
        _state.update { it.copy(saving = true) }
        val subjects = SubjectChoice.toUserSubjects(current.items, current.level)
        viewModelScope.launch {
            when (val result = repository.saveSubjects(subjects)) {
                is OperationResult.Success -> onSaved(current.role)
                is OperationResult.Error -> snackbarController.showSnackbar(message = result.error.toUiText(), kind = SnackbarKind.ERROR)
            }
            _state.update { it.copy(saving = false) }
        }
    }
}

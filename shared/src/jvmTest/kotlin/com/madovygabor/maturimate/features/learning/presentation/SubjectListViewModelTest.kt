package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.ProgressRepository
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgress
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.testutil.awaitCondition
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.flushMain
import com.madovygabor.maturimate.testutil.runOnMain
import com.madovygabor.maturimate.testutil.unsupported
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SubjectListViewModelTest : LearningViewModelTestBase() {

    private suspend fun SubjectListViewModel.loaded(): SubjectListUiState {
        refresh()
        return state.awaitFirst { it !is SubjectListUiState.Loading }
    }

    @Test
    fun subjectsShowTheUsersSubjectsWithTheirProgress() = runOnMain {
        val repository = profileOf(CatalogSubject.ENGLISH_B2, CatalogSubject.HUNGARIAN)
        val state = SubjectListViewModel(repository, course(completed = setOf(50))).loaded()

        assertIs<SubjectListUiState.Ready>(state)
        // in the order of the catalog, whatever order they were saved in
        assertEquals(listOf(CatalogSubject.HUNGARIAN, CatalogSubject.ENGLISH_B2), state.cards.map { it.subject })
        assertEquals(StepCount(1, 2), state.cards[0].progress!!.steps)
        // no content for English yet: "Hamarosan"
        assertEquals(null, state.cards[1].progress)
    }

    @Test
    fun subjectsFailWhenTheProgressCannotBeRead() = runOnMain {
        val state = SubjectListViewModel(profileOf(CatalogSubject.HUNGARIAN), course(fails = true)).loaded()
        assertIs<SubjectListUiState.Failed>(state)
    }

    @Test
    fun aLaterFailedReadKeepsWhatIsShown() = runOnMain {
        var fails = false
        var failedReadRan = false
        val repository = profileOf(CatalogSubject.HUNGARIAN)
        val viewModel = SubjectListViewModel(
            repository,
            LearningCourse(content, object : ProgressRepository by unsupported<ProgressRepository>() {
                override suspend fun unitProgress(): OperationResult<List<UnitProgress>, LearningError> {
                    if (fails) {
                        failedReadRan = true
                        return OperationResult.Error(LearningError.DATABASE_ERROR)
                    }
                    return OperationResult.Success(emptyList())
                }
            }),
        )
        assertIs<SubjectListUiState.Ready>(viewModel.loaded())

        fails = true
        viewModel.refresh()
        awaitCondition { failedReadRan }
        flushMain()
        assertIs<SubjectListUiState.Ready>(viewModel.state.value)
    }
}

package com.madovygabor.maturimate.features.learning.presentation.test

import com.madovygabor.maturimate.features.learning.presentation.TestUiState

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.Density
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerChecker
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.TestRecorder
import com.madovygabor.maturimate.features.learning.domain.model.AcceptedAnswer
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest

@OptIn(ExperimentalTestApi::class)
abstract class TestScreenTestBase {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    protected fun text(key: StringResource) = runBlocking { getString(key) }

    protected fun choiceTask(
        id: Long,
        format: TaskFormat,
        question: String,
        options: List<Pair<String, String>>,
        right: String,
        why: Map<String, String> = emptyMap(),
        explanation: String? = null,
    ) = Task(
        id, 1, format, question, explanation, 1, null, true,
        options = options.map { (label, text) -> TaskOption(label, text, OptionRole.ANSWER, why[label], isTrue = if (format == TaskFormat.TRUE_FALSE) text == "igaz" else null) },
        key = listOf(KeySlot(1, right, null)), acceptedAnswers = emptyList(), attachments = emptyList(),
    )

    protected val multipleChoice = choiceTask(
        1, TaskFormat.MC_SINGLE, "Melyik szókép azonosít két dolgot?",
        listOf("A" to "hasonlat", "B" to "metafora", "C" to "megszemélyesítés"), right = "B",
        why = mapOf("A" to "A hasonlat összehasonlít."), explanation = "A metafora azonosít.",
    )
    protected val trueFalse = choiceTask(2, TaskFormat.TRUE_FALSE, "A hasonlatban szerepel a *mint*.", listOf("I" to "igaz", "H" to "hamis"), right = "I")
    protected val shortAnswer = Task(
        3, 1, TaskFormat.SHORT_ANSWER, "Hogy hívjuk?", "Megszemélyesítés.", 1, 1, true,
        options = emptyList(), key = emptyList(), acceptedAnswers = listOf(AcceptedAnswer(1, "megszemélyesítés", false)), attachments = emptyList(),
    )

    private fun option(label: String, text: String, role: OptionRole = OptionRole.ANSWER) = TaskOption(label, text, role)

    protected val matching = Task(
        4, 1, TaskFormat.MATCHING, "Párosítsd a példát a szóképpel!", null, 2, null, true,
        options = listOf(option("1", "Olyan, mint a tűz.", OptionRole.PROMPT), option("A", "hasonlat"), option("2", "Te vagy a napom.", OptionRole.PROMPT), option("B", "metafora")),
        key = listOf(KeySlot(1, "A", "1"), KeySlot(2, "B", "2")), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    protected val ordering = Task(
        5, 1, TaskFormat.ORDERING, "Tedd sorrendbe a lépéseket!", null, 1, null, true,
        options = listOf(option("A", "Megnevezem."), option("B", "Elolvasom."), option("C", "Megmagyarázom."), option("D", "Megkeresem.")),
        key = listOf(KeySlot(1, "B", null), KeySlot(2, "D", null), KeySlot(3, "A", null), KeySlot(4, "C", null)), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    protected val gapChoice = Task(
        6, 1, TaskFormat.GAP_CHOICE, "Az [[1]] ismétel, az [[2]] szembeállít.", null, 2, null, true,
        options = listOf(option("A", "anafora"), option("B", "ellentét"), option("C", "fokozás")),
        key = listOf(KeySlot(1, "A", null), KeySlot(2, "B", null)), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    protected val gapFill = Task(
        7, 1, TaskFormat.GAP_FILL, "A metafora [[1]], a hasonlat [[2]].", null, 2, null, true,
        options = emptyList(), key = emptyList(),
        acceptedAnswers = listOf(AcceptedAnswer(1, "azonosít", false), AcceptedAnswer(2, "összehasonlít", false)), attachments = emptyList(),
    )

    protected fun ready(
        index: Int,
        selected: String? = null,
        typed: String = "",
        hintShown: Boolean = false,
        check: Boolean = false,
        choices: Map<Int, String>? = null,
        texts: Map<Int, String>? = null,
        activeSlot: Int? = null,
    ): TestUiState.Ready {
        val tasks = listOf(multipleChoice, trueFalse, shortAnswer, matching, ordering, gapChoice, gapFill)
        val state = TestUiState.Ready(
            "Mini teszt", tasks, index,
            choices = choices ?: selected?.let { mapOf(1 to it) }.orEmpty(),
            texts = texts ?: if (typed.isEmpty()) emptyMap() else mapOf(1 to typed),
            activeSlot = activeSlot,
            hintShown = hintShown,
        )
        return if (check) state.copy(result = AnswerChecker.check(state.task, state.answer)) else state
    }

    protected class Calls {
        var close = 0
        val selected = mutableListOf<String>()
        var typed = ""
        var hint = 0
        var check = 0
        var next = 0
        val picked = mutableListOf<String>()
        val cleared = mutableListOf<Int>()
        val activated = mutableListOf<Int>()
        val typedIn = mutableListOf<Pair<Int, String>>()
    }

    protected fun ComposeUiTest.show(
        state: TestUiState,
        calls: Calls = Calls(),
        fontScale: Float = 1f,
        titleOverride: String? = null,
    ) = setContent {
        AppTheme {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TestContent(
                    state = state,
                    titleOverride = titleOverride,
                    actions = TestActions(
                        onClose = { calls.close++ },
                        onSelect = { calls.selected += it },
                        onType = { calls.typed = it },
                        onHint = { calls.hint++ },
                        onCheck = { calls.check++ },
                        onNext = { calls.next++ },
                        onPick = { calls.picked += it },
                        onClear = { calls.cleared += it },
                        onActivate = { calls.activated += it },
                        onTypeIn = { slot, text -> calls.typedIn += slot to text },
                    ),
                )
            }
        }
    }

    protected fun entry(task: Task, answer: Answer): RoundEntry {
        val result = AnswerChecker.check(task, answer)
        return RoundEntry(task, answer, result, TestRecorder.earnedPoints(task, result), task.maxPoints)
    }

    protected fun result(vararg entries: RoundEntry) = TestUiState.Result("Mini teszt", entries.toList())

    protected val twoRightOneWrong = result(
        entry(multipleChoice, Answer.Choice(mapOf(1 to "A"))), // wrong, A has a why
        entry(trueFalse, Answer.Choice(mapOf(1 to "I"))),
        entry(shortAnswer, Answer.Typed(mapOf(1 to "Megszemélyesítés"))),
    )
}

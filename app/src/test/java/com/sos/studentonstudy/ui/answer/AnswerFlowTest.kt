package com.sos.studentonstudy.ui.answer

import androidx.lifecycle.SavedStateHandle
import com.sos.studentonstudy.data.local.AnswerCount
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.testutil.FakeAnswerRepository
import com.sos.studentonstudy.testutil.FakeRequestRepository
import com.sos.studentonstudy.testutil.MainDispatcherRule
import com.sos.studentonstudy.testutil.answer
import com.sos.studentonstudy.testutil.request
import com.sos.studentonstudy.ui.balance.formatSignedIdr
import com.sos.studentonstudy.ui.balance.transactionTitle
import com.sos.studentonstudy.ui.history.historyItems
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AnswerFlowTest {
    @get:Rule val mainRule = MainDispatcherRule()

    // --- pure functions ---

    @Test fun `answer text needs at least 10 characters`() {
        assertEquals("Write your answer", validateAnswer("   "))
        assertEquals("Answer must be at least 10 characters", validateAnswer("too short"))
        assertNull(validateAnswer("Use a for loop over the list"))
    }

    @Test fun `signed amounts show plus for money in and minus for money out`() {
        assertEquals("+IDR 50,000", formatSignedIdr(50_000))
        assertEquals("-IDR 5,000", formatSignedIdr(-5_000))
    }

    @Test fun `every server transaction kind has a title`() {
        assertEquals("Answer reward", transactionTitle("answer_reward"))
        assertEquals("Request posted", transactionTitle("bounty_posted"))
        assertEquals("Transaction", transactionTitle("something_new"))
    }

    @Test fun `history marks a request answered when an answer was accepted`() {
        val open = request(1, "Open one").let { it.copy(request = it.request.copy(remoteId = 10)) }
        val accepted = request(2, "Accepted one").let { it.copy(request = it.request.copy(remoteId = 20)) }
        val done = request(3, "Closed one").let { it.copy(request = it.request.copy(remoteId = 30, status = RequestStatus.DONE)) }
        val counts = listOf(AnswerCount(10, 2, false), AnswerCount(20, 1, true))

        val items = historyItems(listOf(open, accepted, done), counts)

        assertEquals(listOf(2, 1, 0), items.map { it.answerCount })
        assertEquals(listOf(false, true, true), items.map { it.answered })
    }

    // --- Submit Answer ---

    private fun TestScope.formVm(answers: FakeAnswerRepository, requestId: Long = 1L, answerId: Long = AnswerFormViewModel.NONE): AnswerFormViewModel {
        val requests = FakeRequestRepository(initialOwn = listOf(request(1, "Kotlin help").let { it.copy(request = it.request.copy(remoteId = 10)) }))
        val handle = SavedStateHandle(mapOf(AnswerFormViewModel.REQUEST_ID_ARG to requestId, AnswerFormViewModel.ANSWER_ID_ARG to answerId))
        return AnswerFormViewModel(handle, requests, answers)
    }

    @Test fun `submitting a valid answer saves it`() = runTest {
        val answers = FakeAnswerRepository()
        val vm = formVm(answers)
        vm.onContentChange("Use a for loop over the list")
        vm.submit()

        assertTrue(vm.uiState.value.saved)
        assertEquals(10L, answers.items.value.single().requestRemoteId)
    }

    @Test fun `a short answer is rejected`() = runTest {
        val answers = FakeAnswerRepository()
        val vm = formVm(answers)
        vm.onContentChange("short")
        vm.submit()

        assertEquals("Answer must be at least 10 characters", vm.uiState.value.contentError)
        assertTrue(answers.items.value.isEmpty())
    }

    @Test fun `answering offline shows a message`() = runTest {
        val vm = formVm(FakeAnswerRepository(isOnline = false))
        vm.onContentChange("Use a for loop over the list")
        vm.submit()

        assertEquals("Answers need an internet connection", vm.uiState.value.message)
        assertFalse(vm.uiState.value.saved)
    }

    @Test fun `revising loads the old answer and the requester's note`() = runTest {
        val sentBack = answer(5, helper = FakeAnswerRepository.ME, status = AnswerStatus.REVISION).copy(revisionNote = "Add an example")
        val vm = formVm(FakeAnswerRepository(listOf(sentBack)), answerId = 5)

        assertTrue(vm.uiState.value.isRevision)
        assertEquals("Add an example", vm.uiState.value.revisionNote)
        assertEquals(sentBack.content, vm.uiState.value.content)
    }

    // --- Review Answer ---

    private fun TestScope.reviewVm(answers: FakeAnswerRepository): ReviewAnswerViewModel {
        val vm = ReviewAnswerViewModel(SavedStateHandle(mapOf(ReviewAnswerViewModel.ANSWER_ID_ARG to 1L)), answers)
        backgroundScope.launch(mainRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    @Test fun `accepting needs a rating first`() = runTest {
        val answers = FakeAnswerRepository(listOf(answer(1)))
        val vm = reviewVm(answers)
        vm.askAccept()

        assertEquals("Choose a rating first", vm.uiState.value.error)
        assertFalse(vm.uiState.value.confirmAccept)
    }

    @Test fun `accept and pay closes the review`() = runTest {
        val answers = FakeAnswerRepository(listOf(answer(1)))
        val vm = reviewVm(answers)
        vm.onRatingChange(5)
        vm.askAccept()
        assertTrue(vm.uiState.value.confirmAccept)
        vm.accept()

        assertTrue(vm.uiState.value.done)
        assertEquals(AnswerStatus.ACCEPTED, answers.items.value.single().status)
        assertEquals(5, answers.items.value.single().rating)
    }

    @Test fun `a failed payment keeps the screen open with an error`() = runTest {
        val answers = FakeAnswerRepository(listOf(answer(1))).apply { result = false }
        val vm = reviewVm(answers)
        vm.onRatingChange(4)
        vm.askAccept()
        vm.accept()

        assertFalse(vm.uiState.value.done)
        assertEquals("Could not accept the answer. Check your connection and try again", vm.uiState.value.error)
    }

    @Test fun `asking for a revision needs a note`() = runTest {
        val answers = FakeAnswerRepository(listOf(answer(1)))
        val vm = reviewVm(answers)
        vm.requestRevision()
        assertEquals(0, answers.revisionCalls)

        vm.onNoteChange("Please add an example")
        vm.requestRevision()
        assertTrue(vm.uiState.value.done)
        assertEquals(AnswerStatus.REVISION, answers.items.value.single().status)
    }
}

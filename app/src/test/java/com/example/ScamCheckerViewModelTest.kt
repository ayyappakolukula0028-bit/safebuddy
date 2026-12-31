package com.example

import com.example.data.ConcernLevel
import com.example.data.SafeBuddySamples
import com.example.data.ScamAnalysisResult
import com.example.data.ScamAnalysisValidator
import com.example.data.ScamAnalyzerRepository
import com.example.ui.checker.CheckerUiState
import com.example.ui.checker.ScamCheckerViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScamCheckerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun checkMessage_emptyInputShowsValidationErrorWithoutCallingRepo() = runTest {
        var called = false
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult {
                called = true
                error("Should not be called")
            }
        })

        vm.checkMessage()
        advanceUntilIdle()

        assertTrue(!called)
        assertNotNull(vm.state.value.validationError)
        assertTrue(vm.state.value.analysisState is CheckerUiState.Idle)
    }

    @Test
    fun checkMessage_longInputShowsValidationError() = runTest {
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult {
                error("Should not be called")
            }
        })

        vm.onMessageChanged("x".repeat(ScamAnalysisValidator.MAX_MESSAGE_LENGTH + 50))
        vm.checkMessage()
        advanceUntilIdle()

        assertNotNull(vm.state.value.validationError)
        assertTrue(vm.state.value.analysisState is CheckerUiState.Idle)
    }

    @Test
    fun selectSampleAndCheck_emitsHighConcernAndClearResetsState() = runTest {
        val sample = SafeBuddySamples.sampleMessages.first { it.id == "upi_refund" }
        val expected = ScamAnalysisResult(
            concernLevel = ConcernLevel.HIGH_CONCERN,
            headline = "Likely UPI fraud attempt",
            warningSigns = listOf("Requests UPI PIN to receive cashback"),
            simpleExplanation = "UPI PIN is only for sending money.",
            safeNextSteps = listOf("Ignore the link", "Call 1930 if money was lost"),
            uncertaintyNotice = "AI cannot verify live links.",
            detectedLinks = listOf("http://ebill-quickverify.example/pay"),
        )
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult = expected
        })

        vm.selectSample(sample)
        assertEquals(sample.message, vm.state.value.messageInput)

        vm.checkMessage()
        advanceUntilIdle()

        val uiState = vm.state.value.analysisState
        assertTrue(uiState is CheckerUiState.Success)
        assertEquals(ConcernLevel.HIGH_CONCERN, (uiState as CheckerUiState.Success).result.concernLevel)

        vm.clearAll()
        assertEquals("", vm.state.value.messageInput)
        assertNull(vm.state.value.selectedSampleId)
        assertTrue(vm.state.value.analysisState is CheckerUiState.Idle)
    }

    @Test
    fun checkMessage_networkErrorShowsFriendlyErrorMessage() = runTest {
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult {
                throw IOException("Network unavailable")
            }
        })

        vm.selectSample(SafeBuddySamples.sampleMessages.first())
        vm.checkMessage()
        advanceUntilIdle()

        val uiState = vm.state.value.analysisState
        assertTrue(uiState is CheckerUiState.Error)
        assertTrue((uiState as CheckerUiState.Error).message.contains("internet connection", ignoreCase = true))
    }

    @Test
    fun pasteAndCheck_emptyClipboardShowsFriendlyMessage() = runTest {
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult {
                error("Should not be called")
            }
        })

        vm.pasteAndCheck("   ")
        advanceUntilIdle()

        assertNotNull(vm.state.value.validationError)
        assertTrue(vm.state.value.validationError!!.contains("clipboard", ignoreCase = true))
    }

    @Test
    fun selectSampleWithAutoCheck_immediatelyRunsAnalysis() = runTest {
        val sample = SafeBuddySamples.sampleMessages.first { it.id == "trading_crypto" }
        val expected = ScamAnalysisResult(
            concernLevel = ConcernLevel.HIGH_CONCERN,
            headline = "Guaranteed profit scam",
            warningSigns = listOf("Guaranteed 25% weekly return"),
            simpleExplanation = "Real trading never guarantees profits.",
            safeNextSteps = listOf("Do not install private APKs"),
            uncertaintyNotice = "AI cannot verify live links.",
        )
        val vm = ScamCheckerViewModel(object : ScamAnalyzerRepository {
            override suspend fun analyzeMessage(message: String): ScamAnalysisResult = expected
        })

        vm.selectSample(sample, autoCheck = true)
        advanceUntilIdle()

        assertTrue(vm.state.value.instantClues.isNotEmpty())
        assertTrue(vm.state.value.analysisState is CheckerUiState.Success)
    }
}

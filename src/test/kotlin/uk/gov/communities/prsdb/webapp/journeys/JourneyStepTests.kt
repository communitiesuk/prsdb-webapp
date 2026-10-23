package uk.gov.communities.prsdb.webapp.journeys

import jakarta.validation.Validation
import jakarta.validation.constraints.NotNull
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNull
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.validation.BindingResult
import org.springframework.validation.beanvalidation.SpringValidatorAdapter
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.exceptions.JourneyInitialisationException
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.FormModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysFalseValidator
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator
import kotlin.test.assertEquals
import kotlin.test.assertSame

class JourneyStepTests {
    class TestFormModel : FormModel {
        var field: String = ""

        @NotNull(message = "missing")
        var number: Int? = null
    }

    class TestListFormModel : FormModel {
        var field: String = ""

        var items: MutableList<String?> = mutableListOf()

        var readOnlyItems: List<String> = emptyList()
    }

    companion object {
        @JvmStatic
        fun journeyStepProvider(): List<Arguments?> {
            val requestableStepConfig: AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState> = mock()
            val internalStepConfig: AbstractInternalStepConfig<TestEnum, JourneyState> = mock()
            return listOf(
                Arguments.argumentSet("Requestable Step", JourneyStep.RequestableStep(requestableStepConfig), "stepId"),
                Arguments.argumentSet("Internal Step", JourneyStep.InternalStep(internalStepConfig), null),
            )
        }
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `step is reachable if its parentage allows it`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val isReachable = step.isStepReachable

        // Assert
        assertTrue(isReachable)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `step is not reachable if its parentage does not allow it`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(false)
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val isReachable = step.isStepReachable

        // Assert
        assertFalse(isReachable)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `validateSubmittedData binds valid data to form model with no errors`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.formModelClass).thenReturn(TestFormModel::class)
        whenever(step.stepConfig.validator).thenReturn(AlwaysTrueValidator())
        val formData = mapOf("field" to "value")
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.enrichSubmittedDataBeforeValidation(anyOrNull(), any())).thenCallRealMethod()
        whenever(step.stepConfig.afterPrimaryValidation(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val bindingResult = step.validateSubmittedData(formData)

        // Assert
        assertFalse(bindingResult.hasErrors())
        val formModel = bindingResult.target as TestFormModel
        assertEquals("value", formModel.field)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `validateSubmittedData binds invalid data to form model with errors`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.validator).thenReturn(AlwaysFalseValidator())
        whenever(step.stepConfig.formModelClass).thenReturn(TestFormModel::class)
        val formData = mapOf("field" to "value")
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        whenever(step.stepConfig.enrichSubmittedDataBeforeValidation(anyOrNull(), any())).thenCallRealMethod()
        whenever(step.stepConfig.afterPrimaryValidation(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val bindingResult = step.validateSubmittedData(formData)

        // Assert
        assertTrue(bindingResult.hasErrors())
        val formModel = bindingResult.target as TestFormModel
        assertEquals("value", formModel.field)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `validateSubmittedData replaces a type mismatch with the field's validation error`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.formModelClass).thenReturn(TestFormModel::class)
        val formData = mapOf("field" to "value", "number" to "not-a-number")
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.enrichSubmittedDataBeforeValidation(anyOrNull(), any())).thenCallRealMethod()
        whenever(step.stepConfig.afterPrimaryValidation(anyOrNull(), any())).thenCallRealMethod()

        Validation.buildDefaultValidatorFactory().use { validatorFactory ->
            whenever(step.stepConfig.validator).thenReturn(SpringValidatorAdapter(validatorFactory.validator))

            // Act
            val bindingResult = step.validateSubmittedData(formData)

            // Assert
            assertEquals(1, bindingResult.errorCount)
            val numberError = bindingResult.getFieldError("number")!!
            assertEquals("missing", numberError.defaultMessage)
            assertFalse(numberError.isBindingFailure)
            assertEquals("value", (bindingResult.target as TestFormModel).field)
        }
    }

    @Test
    fun `validateSubmittedData throws a 400 when a field name is an unbindable property path`() {
        // Arrange
        val step = initialisedListFormModelStep()

        val formData = mapOf("field[0]" to "value")

        // Act & Assert
        val exception = assertThrows<ResponseStatusException> { step.validateSubmittedData(formData) }
        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @ParameterizedTest
    @ValueSource(strings = ["items[256]", "items[-1]", "items[abc]", "items[0][0]"])
    fun `validateSubmittedData throws a 400 when a list field has an invalid index`(fieldName: String) {
        // Arrange
        val step = initialisedListFormModelStep()

        // Act & Assert
        val exception = assertThrows<ResponseStatusException> { step.validateSubmittedData(mapOf(fieldName to "value")) }
        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `validateSubmittedData throws a 400 when an indexed field is a read-only list`() {
        // Arrange
        val step = initialisedListFormModelStep()

        // Act & Assert
        val exception = assertThrows<ResponseStatusException> { step.validateSubmittedData(mapOf("readOnlyItems[0]" to "value")) }
        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `validateSubmittedData binds a list field at the highest allowed index`() {
        // Arrange
        val step = initialisedListFormModelStep()

        // Act
        val bindingResult = step.validateSubmittedData(mapOf("items[255]" to "value"))

        // Assert
        assertEquals("value", (bindingResult.target as TestListFormModel).items[255])
    }

    private fun initialisedListFormModelStep(): JourneyStep.RequestableStep<TestEnum, TestListFormModel, JourneyState> {
        val stepConfig: AbstractRequestableStepConfig<TestEnum, TestListFormModel, JourneyState> = mock()
        whenever(stepConfig.validator).thenReturn(AlwaysTrueValidator())
        whenever(stepConfig.formModelClass).thenReturn(TestListFormModel::class)
        whenever(stepConfig.enrichSubmittedDataBeforeValidation(anyOrNull(), any())).thenCallRealMethod()
        whenever(stepConfig.afterPrimaryValidation(anyOrNull(), any())).thenCallRealMethod()
        val step = JourneyStep.RequestableStep(stepConfig)
        step.initialize(
            "stepId",
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        return step
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `getPageVisitContent adds back link and an empty form model to the content when there's no submitted data`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.formModelClass).thenReturn(TestFormModel::class)
        step.initialize(
            routeSegment,
            mock(),
            { Destination.ExternalUrl("backLink") },
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        whenever(step.stepConfig.resolvePageContent(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val content = step.getPageVisitContent()

        // Assert
        assertEquals("backLink", content["backUrl"])
        assertTrue(content["formModel"] is TestFormModel)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `getPageVisitContent adds back link and existing form model to the content when there's submitted data`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val existingFormModel = TestFormModel().apply { field = "existingValue" }
        whenever(step.stepConfig.getFormModelFromStateOrNull(anyOrNull())).thenReturn(existingFormModel)
        step.initialize(
            routeSegment,
            mock(),
            { Destination.ExternalUrl("backLink") },
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.resolvePageContent(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val content = step.getPageVisitContent()

        // Assert
        assertEquals("backLink", content["backUrl"])
        val formModel = content["formModel"] as TestFormModel
        assertEquals("existingValue", formModel.field)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `getInvalidSubmissionContent adds back link and submitted form model with errors`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.formModelClass).thenReturn(TestFormModel::class)
        step.initialize(
            routeSegment,
            mock(),
            { Destination.ExternalUrl("backLink") },
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        val bindingResult: BindingResult = mock()
        whenever(step.stepConfig.resolvePageContent(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val content = step.getInvalidSubmissionContent(bindingResult)

        // Assert
        assertEquals("backLink", content["backUrl"])
        assertSame(bindingResult, content[BindingResult.MODEL_KEY_PREFIX + "formModel"])
    }

    @Test
    fun `submitFormData stores data returned by enrichStepDataBeforeItIsAdded`() {
        // Arrange
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)
        whenever(stepConfig.formModelClass).thenReturn(TestFormModel::class)
        whenever(stepConfig.urlPath).thenReturn("stepId")
        whenever(stepConfig.stepDataKey).thenReturn("stepId")
        val state = mock<JourneyState>()
        step.initialize(
            "stepId",
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        val formModel = TestFormModel().apply { field = "secret" }
        val sanitisedData = mapOf("complete" to true)
        val bindingResult: BindingResult = mock()
        whenever(bindingResult.target).thenReturn(formModel)
        whenever(stepConfig.enrichStepDataBeforeItIsAdded(state, formModel.toPageData())).thenReturn(sanitisedData)

        // Act
        step.submitFormData(bindingResult)

        // Assert
        verify(state).addStepData("stepId", sanitisedData)
    }

    @Test
    fun `submitFormData calls step methods in the correct order for a visitable step`() {
        // Arrange
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)
        whenever(stepConfig.formModelClass).thenReturn(TestFormModel::class)
        whenever(stepConfig.urlPath).thenReturn("stepId")
        whenever(stepConfig.stepDataKey).thenReturn("stepId")
        val state = mock<JourneyState>()
        step.initialize(
            "stepId",
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        val formModel = TestFormModel().apply { field = "submittedValue" }
        val sanitisedData = mapOf("complete" to true)
        val bindingResult: BindingResult = mock()
        whenever(bindingResult.target).thenReturn(formModel)
        whenever(stepConfig.enrichStepDataBeforeItIsAdded(state, formModel.toPageData())).thenReturn(sanitisedData)

        // Act
        step.submitFormData(bindingResult)

        // Assert
        val inOrder = org.mockito.kotlin.inOrder(stepConfig, state)
        inOrder.verify(stepConfig).beforeStepDataIsAdded(state, formModel.toPageData())
        inOrder.verify(stepConfig).enrichStepDataBeforeItIsAdded(state, formModel.toPageData())
        inOrder.verify(state).addStepData("stepId", sanitisedData)
        inOrder.verify(stepConfig).afterStepDataIsAdded(state)
    }

    @Test
    fun `submitFormData marks answers changed before afterStepDataIsAdded when the step config changes answers`() {
        // Arrange
        val (step, stepConfig, state) = initialisedStepWithChangesAnswers(true)

        // Act
        step.submitFormData(bindingResultFor(TestFormModel()))

        // Assert
        val inOrder = org.mockito.kotlin.inOrder(stepConfig, state)
        inOrder.verify(state).addStepData(any(), any())
        inOrder.verify(state).markAnswersChanged()
        inOrder.verify(stepConfig).afterStepDataIsAdded(state)
    }

    @Test
    fun `submitFormData does not mark answers changed when the step config does not change answers`() {
        // Arrange
        val (step, _, state) = initialisedStepWithChangesAnswers(false)

        // Act
        step.submitFormData(bindingResultFor(TestFormModel()))

        // Assert
        verify(state, org.mockito.kotlin.never()).markAnswersChanged()
    }

    private fun bindingResultFor(formModel: TestFormModel): BindingResult {
        val bindingResult: BindingResult = mock()
        whenever(bindingResult.target).thenReturn(formModel)
        return bindingResult
    }

    @Suppress("ktlint:standard:max-line-length")
    private fun initialisedStepWithChangesAnswers(
        changesAnswers: Boolean,
    ): Triple<JourneyStep.RequestableStep<TestEnum, TestFormModel, JourneyState>, AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>, JourneyState> {
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)
        whenever(stepConfig.formModelClass).thenReturn(TestFormModel::class)
        whenever(stepConfig.urlPath).thenReturn("stepId")
        whenever(stepConfig.stepDataKey).thenReturn("stepId")
        whenever(stepConfig.changesAnswers).thenReturn(changesAnswers)
        whenever(stepConfig.enrichStepDataBeforeItIsAdded(any(), any())).thenReturn(mapOf("complete" to true))
        val state = mock<JourneyState>()
        step.initialize(
            "stepId",
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        return Triple(step, stepConfig, state)
    }

    @Test
    fun `submitFormData saves does nothing for a InternalStep`() {
        // Arrange
        val internalStepConfig: AbstractInternalStepConfig<TestEnum, JourneyState> = mock()
        val step = JourneyStep.InternalStep(internalStepConfig)
        whenever(step.stepConfig.formModelClass).thenReturn(Nothing::class)
        whenever(step.stepConfig.urlPath).thenReturn("stepId")
        val state = mock<JourneyState>()
        step.initialize(
            null,
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        val formModel = TestFormModel().apply { field = "submittedValue" }
        val bindingResult: BindingResult = mock()
        whenever(bindingResult.target).thenReturn(formModel)

        // Act
        step.submitFormData(bindingResult)

        // Assert
        verify(state, times(0)).addStepData(anyOrNull(), anyOrNull())
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `if the step is accessible, the outcome is the step config's mode`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val outcome = step.outcome

        // Assert
        assertEquals(TestEnum.ENUM_VALUE, outcome)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `if the step is not accessible, the outcome is null`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(false)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val outcome = step.outcome

        // Assert
        assertNull(outcome)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `isStepReachable is memoized and only evaluates parentage once`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val first = step.isStepReachable
        val second = step.isStepReachable

        // Assert
        assertEquals(first, second)
        verify(parentage, times(1)).allowsChild()
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `outcome is memoized and only evaluates step config mode once`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val first = step.outcome
        val second = step.outcome

        // Assert
        assertEquals(first, second)
        verify(step.stepConfig, times(1)).mode(any())
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `working out and reading the outcome is reported to the access observer`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)
        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        val observer = RecordingAccessObserver()

        observer.observe {
            step.outcome
            step.outcome
        }

        assertEquals(listOf("outcomeRead", "modeStarted", "modeFinished:ENUM_VALUE", "outcomeRead"), observer.events)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `choosing the next destination reports the step as passed with its mode`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val state: JourneyState = mock()
        whenever(state.journeyId).thenReturn("jid123")
        step.initialize(
            routeSegment,
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.beforeChoosingNextDestination(any())).thenCallRealMethod()
        whenever(step.stepConfig.resolveNextDestination(anyOrNull(), any())).thenCallRealMethod()
        val observer = RecordingAccessObserver()

        observer.observe { step.getNextDestination() }

        assertEquals(listOf("modeStarted", "modeFinished:ENUM_VALUE", "stepPassed:ENUM_VALUE"), observer.events)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `working out the next destination for a link does not report the step as passed`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)
        val state: JourneyState = mock()
        whenever(state.journeyId).thenReturn("jid123")
        step.initialize(
            routeSegment,
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.beforeChoosingNextDestination(any())).thenCallRealMethod()
        whenever(step.stepConfig.resolveNextDestination(anyOrNull(), any())).thenCallRealMethod()
        val observer = RecordingAccessObserver()

        val destination = observer.observe { step.getNextDestinationForLink() }

        assertEquals("redirect", (destination as Destination.ExternalUrl).externalUrl)
        assertEquals(listOf("modeStarted", "modeFinished:ENUM_VALUE"), observer.events)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `determine redirect returns the result of the redirectProvider if the step config's mode is not null`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.mode(any())).thenReturn(TestEnum.ENUM_VALUE)

        val state: JourneyState = mock()
        whenever(state.journeyId).thenReturn("jid123")

        step.initialize(
            routeSegment,
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )
        whenever(step.stepConfig.beforeChoosingNextDestination(any())).thenCallRealMethod()
        whenever(step.stepConfig.resolveNextDestination(anyOrNull(), any())).thenCallRealMethod()

        // Act
        val redirectDestination = step.getNextDestination()

        // Assert
        assertTrue(redirectDestination is Destination.ExternalUrl)
        with(redirectDestination as Destination.ExternalUrl) {
            assertEquals("redirect", externalUrl)
        }
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `determine next destination throws an unrecoverable journey exception if the step config's mode is null`(
        journeyStep: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(journeyStep.stepConfig.mode(any())).thenReturn(null)
        whenever(journeyStep.stepConfig.urlPath).thenReturn("stepId")

        val state: JourneyState = mock()
        whenever(state.journeyId).thenReturn("jid123")

        journeyStep.initialize(
            routeSegment,
            state,
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act & Assert
        val exception =
            assertThrows<UnrecoverableJourneyStateException> {
                journeyStep.getNextDestination()
            }

        // Assert
        assertEquals("jid123", exception.journeyId)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `formModelIfReachableOrNull returns form model when step is reachable and has form data`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val formModel = TestFormModel().apply { field = "testValue" }
        whenever(step.stepConfig.getFormModelFromStateOrNull(any())).thenReturn(formModel)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val result = step.formModelIfReachableOrNull

        // Assert
        assertSame(formModel, result)
        assertEquals("testValue", result?.field)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `formModelIfReachableOrNull returns null when step is reachable but has no form data`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        whenever(step.stepConfig.getFormModelFromStateOrNull(any())).thenReturn(null)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(true)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val result = step.formModelIfReachableOrNull

        // Assert
        assertNull(result)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `formModelIfReachableOrNull returns null when step is not reachable even if form data exists`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val formModel = TestFormModel().apply { field = "testValue" }
        whenever(step.stepConfig.getFormModelFromStateOrNull(any())).thenReturn(formModel)
        val parentage: Parentage = mock()
        whenever(parentage.allowsChild()).thenReturn(false)

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            parentage,
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Act
        val result = step.formModelIfReachableOrNull

        // Assert
        assertNull(result)
    }

    @ParameterizedTest
    @MethodSource("journeyStepProvider")
    fun `initialize throws if the journey step has already been initialised`(
        step: JourneyStep<TestEnum, TestFormModel, JourneyState>,
        routeSegment: String?,
    ) {
        // Arrange
        val stepConfig = step.stepConfig

        step.initialize(
            routeSegment,
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        whenever(stepConfig.isUrlPathInitialised()).thenReturn(true)

        // Act & Assert
        assertThrows<JourneyInitialisationException> {
            step.initialize(
                "stepId",
                mock(),
                mock(),
                { Destination.ExternalUrl("redirect") },
                mock(),
                { Destination.ExternalUrl("unreachable") },
                false,
            )
        }
    }

    @Test
    fun `initialising the route segment for a RequestableStep with a null route segment throws`() {
        // Arrange
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)

        // Act & Assert
        assertThrows<JourneyInitialisationException> {
            step.initialize(
                null,
                mock(),
                mock(),
                { Destination.ExternalUrl("redirect") },
                mock(),
                { Destination.ExternalUrl("unreachable") },
                false,
            )
        }
    }

    @Test
    fun `initialising the route segment for a RequestableStep sets it on the config`() {
        // Arrange
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)

        // Act
        step.initialize(
            "stepId",
            mock(),
            mock(),
            { Destination.ExternalUrl("redirect") },
            mock(),
            { Destination.ExternalUrl("unreachable") },
            false,
        )

        // Assert
        verify(stepConfig).urlPath = "stepId"
    }

    @Test
    fun `initialising the route segment for an InternalStep with a non-null route segment throws`() {
        // Arrange
        val internalStepConfig: AbstractInternalStepConfig<TestEnum, JourneyState> = mock()
        val step = JourneyStep.InternalStep(internalStepConfig)

        // Act & Assert
        assertThrows<JourneyInitialisationException> {
            step.initialize(
                "stepId",
                mock(),
                mock(),
                { Destination.ExternalUrl("redirect") },
                mock(),
                { Destination.ExternalUrl("unreachable") },
                false,
            )
        }
    }

    @Test
    fun `lifecycleOrchestrator is determined by the step's config`() {
        // Arrange
        val stepConfig = mock<AbstractRequestableStepConfig<TestEnum, TestFormModel, JourneyState>>()
        val step = JourneyStep.RequestableStep(stepConfig)
        val stepLifecycleOrchestrator = StepLifecycleOrchestrator.RedirectingStepLifecycleOrchestrator(step)
        whenever(stepConfig.getStepLifecycleOrchestrator(step)).thenReturn(stepLifecycleOrchestrator)

        // Act & Assert
        assertEquals(stepLifecycleOrchestrator, step.lifecycleOrchestrator)
    }
}

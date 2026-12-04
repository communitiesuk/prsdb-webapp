---
applyTo: "**/controllers/**"
---

# Controller Instructions

## Naming Conventions
- Controllers: `{Feature}Controller.kt` (e.g., `LandlordController.kt`)
- Test classes: `{Feature}ControllerTests.kt`

## Annotations
```kotlin
@PrsdbController  // Custom controller annotation (combines @Controller)
@RequestMapping("/path")
class ExampleController {
    
    @GetMapping("/page")
    fun getPage(): ModelAndView { }
    
    @PostMapping("/submit")
    fun handleSubmit(): RedirectView { }
}
```

`@PrsdbRestController` is used for REST API endpoints that return JSON (e.g., local API stubs).

## Permission Handling
- Use `@PreAuthorize` for role-based access
- Common roles: `LANDLORD`, `LOCAL_COUNCIL_USER`, `LOCAL_COUNCIL_ADMIN`
- Check ownership/access in service layer, not controller

## Page View Audit
- Pages that show a landlord or property record must record each view with `PageViewAuditService`, so when adding or
  changing a controller, check whether its pages need to call it
- Record the view once nothing else can stop the page rendering (the record is found, access is checked and any data
  the page needs, e.g. the compliance record, has loaded), so failed requests aren't recorded
- See "Page View Audit" in `database.instructions.md`

## Journey Controllers
- Delegate to `Journey.getModelAndViewForStep()` for GET requests
- Delegate to `Journey.completeStep()` for POST requests
- Use `@PathVariable` for step IDs and subpages

## Response Patterns
```kotlin
// Page rendering
return ModelAndView("templateName", mapOf("key" to value))

// Redirect after POST
return RedirectView("/next-page", true)

// With flash attributes
redirectAttributes.addFlashAttribute("message", "Success")
```

## Handling Binding Errors
When a non-journey endpoint binds a `@ModelAttribute` with a `BindingResult`, always pass the result through
`replaceBindingFailuresWithValidationErrors` before rendering the form again. Spring skips validation for fields that
fail type conversion (e.g. `wantsToProceed=maybe` for a `Boolean?`), so the page would otherwise show Spring's raw
"Failed to convert…" message, which exposes internal class names, instead of our missing-answer error. Do this even
when the model only has `String` fields. It does nothing in that case, but it keeps every controller consistent and
stays safe if a non-string field is added later. Journey steps already do this in `JourneyStep.validateSubmittedData`.

```kotlin
class ExampleController(
    private val validator: Validator,
) {
    @PostMapping
    fun submit(
        model: Model,
        @Valid @ModelAttribute("formModel") formModel: ExampleFormModel,
        bindingResult: BindingResult,
    ): String {
        if (bindingResult.hasErrors()) {
            model.addAttribute(
                BindingResult.MODEL_KEY_PREFIX + "formModel",
                bindingResult.replaceBindingFailuresWithValidationErrors(validator),
            )
            return "exampleTemplate"
        }
        // ...
    }
}
```

## Controller Tests
```kotlin
@WebMvcTest(ExampleController::class)
class ExampleControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    
    @MockitoBean
    private lateinit var myService: MyService
    
    @Test
    fun `returns page with expected content`() {
        mvc.get("/path/page")
            .andExpect { status { isOk() } }
            .andExpect { view { name("templateName") } }
    }
}
```

The `ControllerTest` base class provides `mvc` (MockMvc) and auto-mocks common dependencies: `BackUrlStorageService`, `ClientRegistrationRepository`, `UserRolesService`, `PrsdbWebMvcRegistration`.

## Local API Stubs
- Place in `local/api/controllers/`
- Annotate with `@Profile("local")`
- Match real API contract for integration testing

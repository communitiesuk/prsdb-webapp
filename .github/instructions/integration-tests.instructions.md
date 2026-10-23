---
applyTo: "**/integration/**"
---

# Integration Test Instructions

## Documentation Reference
- Full guide: [docs/documentation/IntegrationTestReadMe.md](../../docs/documentation/IntegrationTestReadMe.md)

## Test Base Classes

### Choose the Right Base Class
- `IntegrationTestWithMutableData`: Resets DB before **each test** (tests modify data)
- `IntegrationTestWithImmutableData`: Resets DB before **each class** (read-only tests)
- `IntegrationTest`: No DB reset (use nested classes for different seed data)

All integration test classes are annotated with `@UsePlaywright` (from Playwright) and `@ActiveProfiles("local", "local-no-auth")`.

### Nested Classes
- `NestedIntegrationTestWithMutableData`: For tests needing different seed data
- `NestedIntegrationTestWithImmutableData`: Same, for read-only tests

## Seed Data
```kotlin
class ExampleTests : IntegrationTestWithMutableData("seed-data-script.sql") {
    // Tests here use seed-data-script.sql
}
```

### Overlay Scripts

The base classes also accept a list of scripts, applied in order. Prefer a small **overlay** script on top of an
existing base seed (usually `data-local.sql`) over copying a large base script just to change a few rows:

```kotlin
class ExampleTests : IntegrationTestWithMutableData(
    listOf("data-local.sql", "data-overlay-mockuser-is-not-a-landlord.sql"),
)
```

Overlay scripts are named `data-overlay-<description>.sql`, start with a header comment explaining what they change
and what to apply them on top of, and only contain the `INSERT`/`UPDATE`/`DELETE` statements needed for that change.
Existing overlays include:

- `data-overlay-mockuser-is-not-a-landlord.sql` — removes the signed-in mock user's landlord role
- `data-overlay-mockuser-is-org-landlord-user.sql` — makes the signed-in mock user an organisational landlord user

Most older tests predate this pattern and use a bespoke standalone base script instead. Follow the overlay pattern for
new tests, and check for an existing overlay before writing a new one.

Note that the signed-in mock user's One Login subject is fixed (`urn:fdc:gov.uk:2022:UVWXY`), so changing what that
user is requires a seed data change rather than a different login.

### Always-appended scripts

`IntegrationTestHelper` appends the scripts in `ALWAYS_APPENDED_SCRIPTS` after the scripts a test names, so a new seed
script does not need to repeat them. They must be idempotent. `data-test.sql` and `data-integration.sql` are loaded
via `spring.sql.init.platform` instead, so they are not covered and keep their own copies. See
`docs/documentation/IntegrationTestReadMe.md` before adding another.

## Page Objects

### Structure
```kotlin
class ExamplePage(parentLocator: Locator) : BasePage(parentLocator) {

    val heading: Locator
        get() = parentLocator.locator("h1")

    val submitButton = Button(parentLocator.locator("[data-testid='submit']"))

    val form = ExampleForm(parentLocator.locator("form"))
}
```

### Key Principles
- Page objects are **reactive** (use `Locator`, add getters for derived properties)
- Page objects are **scoped** (take `parentLocator` in constructor)
- Prefer **properties** over factory methods
- Prefer **custom classes** over raw `Locator`

### Page Validation
`BasePage.createValidPage` (used by `assertPageIs` and the Navigator) validates the following:
- Checks the URL.
- Runs Axe.
- Checks the page has exactly one `<main>` tag and that it looks like `<main id="main-content">`.
- Checks the page `<title>` is `[Error: ]<h1 text> - <service name> - GOV.UK`.
  - On page objects whose title deliberately differs from the h1, override `expectedTitleHeading` with the expected title heading, and it is checked instead of the h1.
  - Where that heading includes variable data such as a name, override `expectedTitleHeadingPattern` with a `Regex` instead.

## Components

Page objects use reusable components from `integration/pageObjects/components/` (35+ components):

### Atomic Components
`Button`, `Link`, `TextInput`, `TextArea`, `Select`, `Checkboxes`, `Radios`, `FileUpload`

### Composite Components
`Form`, `FormWithSectionHeader`, `Table`, `Tabs`, `Pagination`, `TaskList`, `SearchBar`, `FilterPanel`

### Display Components
`SummaryCard`, `SummaryList`, `NotificationBanner`, `ErrorSummary`, `Warning`, `InsetText`

All components extend `BaseComponent` and take a `Locator` in their constructor.

## Navigator Patterns
```kotlin
// Navigate and return page object
val page = navigator.goToExamplePage()

// Navigate with setup (configures session first)
val page = navigator.skipToCheckAnswers()

// Just navigate (no return)
navigator.navigateToHomePage()
```

## Revisiting Pages

When a test revisits the same page type, use `var` and reassign rather than creating new variables with suffixed names:

```kotlin
// Correct — var + reassignment
var checkJointLandlordPage = assertPageIs(page, CheckJointLandlordsFormPage::class)
checkJointLandlordPage.form.addAnotherButton.clickAndWait()
// ... navigate away and back ...
checkJointLandlordPage = assertPageIs(page, CheckJointLandlordsFormPage::class)
checkJointLandlordPage.form.submit()

// Wrong — new val each time
val firstCheckJointLandlordPage = assertPageIs(page, CheckJointLandlordsFormPage::class)
// ...
val secondCheckJointLandlordPage = assertPageIs(page, CheckJointLandlordsFormPage::class)
```

If a navigator method is called with different arguments pointing to genuinely different pages, those remain as separate `val` declarations.

## Test Structure
```kotlin
@Test
fun `user can submit form successfully`() {
    val page = navigator.goToExamplePage()

    page.form.fillName("Test Name")
    page.submitButton.click()

    val resultPage = ResultPage(page.playwright.page)
    assertThat(resultPage.confirmationBanner.isVisible).isTrue()
}
```

## Test Class Naming

Test classes follow the pattern: `{JourneyName}{SinglePageTests|JourneyTests}`

- `SinglePageTests` — test individual page rendering and validation
- `JourneyTests` — test end-to-end journey flows

## Assertion Scope

- For a normal page-rendering test, it's sufficient to assert on the page **heading** only — don't assert on every
  piece of static content on the page.
- Add assertions on more specific selectors only when the test is checking something **dynamic** (e.g. content that
  varies based on data, conditional fields, or feature flags).

## Feature Flags in Integration Tests
- Flags reset automatically after each test
- Use `FeatureFlagManager` to enable/disable flags
- See `docs/documentation/FeatureFlagsReadMe.md` for complex flag updates

Feature flags are automatically reset after each test via `@AfterEach` in the base `IntegrationTest` class, preventing test pollution.

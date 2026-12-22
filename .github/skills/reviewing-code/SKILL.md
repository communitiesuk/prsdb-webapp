---
name: reviewing-code
description: Use when reviewing code changes in prsdb repositories. Covers project-specific code quality priorities and architectural patterns to check for consistency.
allowed-tools: 'shell(git status) shell(git diff) shell(git log) shell(git show) shell(git branch) shell(git fetch) shell(git rev-parse) shell(gh pr view) shell(gh pr diff)'
---

# Reviewing Code in PRSDB

This skill supplements general code review guidance with project-specific priorities. The overriding principle
is **consistency with the existing codebase**. When reviewing code, look for places where new code diverges from
established patterns rather than evaluating it in isolation.

## Priority: Pattern Consistency

Before raising any issue, check whether the pattern in question is already established in the codebase. If existing
code follows the same approach as the code under review, it is not a review issue — even if a different approach might
be theoretically better. Consistency matters more than local optimality.

If a wider refactor is justified, it may be mentioned but should not block the review.

## Spring Annotations

The project defines custom stereotype annotations that wrap standard Spring annotations with a
`@Conditional(WebServerOnly::class)` guard. These exist so that web components are not loaded when the application
runs in task-runner mode. Review code should use:

- `@PrsdbController` instead of `@Controller`
- `@PrsdbWebService` instead of `@Service`
- `@PrsdbWebComponent` instead of `@Component`
- `@PrsdbWebConfiguration` instead of `@Configuration`

For scheduled task components, the equivalents are `@PrsdbTask` and `@PrsdbScheduledTask`.

Any new controller, service, component, or configuration class that uses a bare Spring stereotype annotation instead
of the project wrapper is a review finding. The exception is implementations of `@PrsdbFlip` interfaces, which must use
`@Service("bean-name")` with `@Conditional(WebServerOnly::class)`, because FF4J only reads bean names from a `@Service`
on the class itself.

## Dependency Injection

All dependencies are injected via constructor parameters. There should be no use of `@Autowired` on fields or setters.
Constructor parameters should be `private val` unless there is a specific reason to expose them.

## Controllers

Controllers follow this structure:

- Annotated with `@PrsdbController` (not `@Controller`)
- Role-based access via `@PreAuthorize("hasAnyRole('LANDLORD')")` or equivalent at the class level
- `@RequestMapping` for the base URL path
- Dependencies injected via constructor

If a new controller or endpoint is added without a `@PreAuthorize` annotation, or uses a bare `@Controller`, flag it.

## Journey Framework

The journey framework is the project's custom multi-step form system. It has a specific component hierarchy:

```
Journey → Section → Task → Step → Page
```

Key patterns to check:

- **StepId enums** implement `StepId` or `GroupedStepId<T>` and define `urlPathSegment` values
- **Step configurations** extend `AbstractRequestableStepConfig` and are annotated with `@JourneyFrameworkComponent`
- **Step classes** extend `RequestableStep` and are annotated with `@JourneyFrameworkComponent`, with a companion
  object defining the `ROUTE_SEGMENT` constant
- **Journey factories** are annotated with `@PrsdbWebService` and use the journey builder DSL
- **Form models** implement `FormModel` and are annotated with `@IsValidPrioritised`

New journey code that does not follow this hierarchy, or that skips the builder DSL in favour of manual wiring,
is a review finding.

## Page Titles

Every page's title should match its h1 (see "Page Titles" in `.github/instructions/frontend.instructions.md`).
Review findings:

- A new template whose title argument is not its h1 expression, e.g. `#{${title}}` with no fallback, or a different
  message key without a reason (the h1 not being unique or descriptive out of context).
- A new page whose h1 isn't suitable as a title, i.e. it isn't unique (another page a user can reach has the same
  title) or doesn't describe the page out of context, and which has no title override.

Long titles are fine. Matching the h1 matters more than length.

## Input Labels

Every single-value input needs a visible label linked to it (see "Input Labels" in
`.github/instructions/frontend.instructions.md`). A new or changed template that passes a `null` label to a
single-value input fragment (not radios or checkboxes) without setting `fieldSetHeadingLabelTo` on the surrounding
`fieldSet` or `minorFieldSet` is a review finding.

## Email Templates

Section headings in the body of email templates (`src/main/resources/emails/*.md`) should use `#`. Notify only supports
`#` and `##` (there is no `###`), so `##` is reserved for sub-headings nested under a `#` section heading. A new or
changed email template that uses `##` for a heading that isn't a sub-heading is a review finding, unless the design or
ticket explicitly specifies `##` or the PR gives a clear reason for it. Existing templates are inconsistent, so don't
treat their use of `##` as an established pattern.

## Validation

The project uses a custom prioritised validation framework rather than standard Bean Validation annotations like
`@NotBlank` or `@Size`. The pattern is:

1. Annotate the form model class with `@IsValidPrioritised`
2. Annotate individual properties with `@ValidatedBy`, specifying one or more `ConstraintDescriptor` entries
3. Each `ConstraintDescriptor` references a `messageKey` (for i18n error messages) and a `validatorType`
   (a `PrioritisedConstraintValidator` implementation)

New form models that use standard Bean Validation annotations instead of `@ValidatedBy` / `@IsValidPrioritised` are
a review finding. Validation error messages should always use message keys from the messages properties file, not
hardcoded strings.

## Form Model Properties

Form model properties are bound from the submitted form data, so a user can set any of them by adding a field to the
request. Only use form model properties for information the user is meant to submit. A form model property that holds
anything else (e.g. a server-side ID, a flag recording that a server-side action succeeded, or a value used only to
drive validation) is a review finding unless one of these applies:

- **The value is held outside the form model instead.** Prefer a `@RequestScope` bean to pass server-side values
  between parts of a request. For example, `UploadedFileIdService` records the ID of an uploaded certificate, and
  `AbstractUploadCertificateStepConfig.afterPrimaryValidation` checks it, rather than storing the ID or an "upload
  succeeded" flag on `UploadCertificateFormModel`.
- **The value is always set explicitly before validation.** If a form model validation needs a value the user doesn't
  submit, the code must always overwrite it server-side, so any malicious user input is discarded. For example,
  `UploadCertificateFormModel.fromUploadedFile` always sets `name`, `contentType` and `contentLength` from the
  uploaded file. Check that every code path sets the value, not just the happy path.

## Entities and Auditing

All JPA entities should extend one of:

- `AuditableEntity` — provides an auto-populated `createdDate`
- `ModifiableAuditableEntity` — extends the above with `lastModifiedDate`

Most entities that are updated after creation should extend `ModifiableAuditableEntity`. New entities that do not
extend either base class, or that define their own timestamp fields, are a review finding.

Entity properties that should not be set externally should use `private set`.

## Services and Transactions

- Services are annotated with `@PrsdbWebService` (not `@Service`)
- Methods that write to the database should be annotated with `@Transactional`
- Service methods should not catch and silently swallow exceptions from repository calls

## Scheduled Tasks

Scheduled tasks (`application/`, `ApplicationRunner` implementations annotated with `@PrsdbScheduledTask` /
`@PrsdbTask`) run as ephemeral ECS tasks, and the infrastructure alarms on a non-zero exit code. Any error during
execution **must** result in a non-zero exit code, otherwise the failure is silent.

Review points:

- A task that catches an exception only to log it, then exits 0, is a review finding — the error must either be
  re-thrown (fail fast) or tracked so the runner sets a non-zero exit code.
- For batch tasks that deliberately continue past per-item failures (e.g. sending many emails), check that the
  failures are counted and surfaced as a non-zero exit code rather than swallowed.
- Prefer returning a failure count over throwing out of a `@Transactional` method — throwing rolls back successful
  work in a partially-completed batch.

## Feature Flags

Feature flags use FF4J. The patterns are:

- **Endpoint-level**: `@AvailableWhenFeatureEnabled("FLAG_NAME")` or `@AvailableWhenFeatureDisabled("FLAG_NAME")`
  on controller methods
- **Bean-level**: `@PrsdbFlip(name = "FLAG_NAME", alterBean = "bean-name")` on interface methods, with separate
  flag-on and flag-off implementation beans
- **Programmatic**: `featureFlagManager.checkFeature("FLAG_NAME")` in service or controller logic

Flag names should be defined as constants, not inline strings. New feature-flagged code should follow whichever
of the above patterns is most appropriate for the scope of the flag.

## Database Migrations

Flyway migrations follow the naming convention `V<MAJOR>_<MINOR>_<PATCH>__<description>.sql` and live in
`src/main/resources/db/migrations/`.

Review points:

- New tables should include `created_date TIMESTAMPTZ(6) DEFAULT current_timestamp NOT NULL` at minimum,
  and `last_modified_date TIMESTAMPTZ(6)` if the entity is modifiable
- Column types should be consistent with existing tables (e.g. `TIMESTAMPTZ(6)` for timestamps, `BIGINT` for IDs
  with `GENERATED BY DEFAULT AS IDENTITY`)
- Foreign key constraints should be explicit
- Migration version numbers should not conflict with existing migrations

## Testing

The project has several test layers:

- **Unit tests**: JUnit 5 with Mockito Kotlin. Use `@MockitoBean` for Spring-managed mocks.
- **Controller tests**: `@WebMvcTest` extending the `ControllerTest` base class, which sets up MockMvc with
  security configuration. New controller tests that do not extend `ControllerTest` may be missing security
  filter setup.
- **Integration tests**: Playwright-based, using TestContainers for PostgreSQL. Base classes
  (`IntegrationTest`, `IntegrationTestWithMutableData`, `IntegrationTestWithImmutableData`) handle DB lifecycle.
  Integration tests that do not extend the appropriate base class are a review finding.

Test method names use backtick-quoted descriptive strings (e.g. `` `postFileUploadStep delegates to the certificate upload helper and redirects` ``).

## Security

Beyond `@PreAuthorize` on controllers, review for:

- CSRF tokens: forms submitted via POST must include CSRF protection (Spring handles this via Thymeleaf, but
  custom AJAX calls or REST endpoints need explicit handling)
- No secrets, API keys, or credentials in source code (detect-secrets should catch this, but review as a backstop)
- New routes: any new URL pattern must be covered by the appropriate security filter chain
  (`LandlordSecurityConfig`, `LocalCouncilSecurityConfig`, or `DefaultSecurityConfig`)

## What Not to Flag

- Style and formatting issues covered by ktlint (indentation, spacing, import ordering)
- Code that follows an established pattern in the codebase, even if the pattern is not ideal
- Minor naming preferences where the chosen name is clear and consistent with surrounding code

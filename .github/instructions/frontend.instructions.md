---
applyTo: "**/templates/**,**/css/**,**/js/**,**/assets/**"
---

# Frontend Instructions

## Technology Stack
- **Templating**: Thymeleaf with GOV.UK Design System
- **CSS**: SASS/SCSS compiled via Rollup
- **JS**: Vanilla JavaScript bundled via Rollup
- **Design System**: GOV.UK Frontend 5.11.0 + Ministry of Justice Frontend 3.3.1

## Thymeleaf Templates

### Layout Structure
Every page uses `fragments/layout :: layout(title, content, hasErrors, backUrl, mainClass)`.
```html
<!DOCTYPE html>
<html th:replace="~{fragments/layout :: layout(#{example.heading}, ~{::main/content()}, false, ${backUrl}, null)}">
<main>
    <h1 class="govuk-heading-l" th:text="#{example.heading}">Example heading</h1>
    <!-- Page content here -->
</main>
</html>
```

### Page Titles
The layout builds the `<title>` as `[Error: ]<title> - <service name> - GOV.UK` (via the `pageTitleFormat` message), so
each page title is unique and descriptive:
- Pass the **same expression as the page's h1** as the `title` argument. Keeping the title the same as the h1 is the
  priority, so a long h1 (e.g. one including an address) is not a reason to use a different title.
- Only use a different title when the h1 is unsuitable as a title on its own. To be a suitable title, the h1 should:
  - be unique. Different pages a user can reach should not share a title, e.g. a shared template used by both the gas
    and electrical safety tasks. Mutually exclusive variants of one step (e.g. occupied/unoccupied versions) can share
    a title, as a user only sees one of them.
  - describe the page without its surrounding content, e.g. a check answers page whose h1 is just the topic
    ("Gas safety certificate") is not descriptive enough.
- If the h1 fails these checks, pass a different message (usually a `pageTitle` key alongside the `heading` key) as
  the `title` argument, but this should be rare and should always be checked first. For shared journey form templates
  where only some steps need a different title, see the `title` step content property in `journeys.instructions.md`.
- The `Error: ` prefix is added automatically when `hasErrors` is true.
- Integration tests check every page object's title against its h1, or against `expectedTitleHeading` where the page
  object overrides it (see `integration-tests.instructions.md`).

### Input Labels
Every single-value input (e.g. text, email, numerical, currency, phone number, password, text area, select, file
upload) must have an accessible name from a visible label linked to it, so screen readers announce the question and
clicking the question focuses the input:
- Pass the question as the input fragment's `label` argument, unless the question is shown as the fieldset heading
  (usually the page h1).
- If the question is shown as the fieldset heading and the input's `label` is `null`, link the heading to the
  input by setting `fieldSetHeadingLabelTo` to the input's id (the field name, since `th:field` uses it as the id).
  `fieldSet` and `minorFieldSet` both support this. Don't leave a `null` label without a linked heading.
  - If the fragment is called with named arguments, pass it as an extra named argument. If it is called positionally,
    wrap the call in `<th:block th:with="fieldSetHeadingLabelTo='fieldName'">`.
  - `fieldSet` renders the linked heading as an `l`-size `h1` by default; set `fieldSetHeadingLabelSize='m'` for an
    `m`-size `h2`. `minorFieldSet` always renders an `m`-size label.
- Put any guidance or details between the question and the input inside the fieldset content, not in a separate
  `question-content` block, otherwise the question can't be linked as the label.
- Radios and checkboxes are labelled by the fieldset legend, so they keep a `null` label without
  `fieldSetHeadingLabelTo`. `dateInput` renders its own fieldset and legend, so it needs no `label` or
  `fieldSetHeadingLabelTo`.
- In integration tests, check the label with `assertThat(page.form.someInput).hasAccessibleName("Question text")` on
  the existing page-object input, using `BaseComponent.Companion.assertThat` (import it alongside Playwright's
  `assertThat`, or call `BaseComponent.assertThat(...)`).

### Using Fragments
```html
<!-- Include a fragment -->
<div th:replace="~{fragments/forms/basicTextInput :: basicTextInput(...)}"></div>

<!-- Include with parameters -->
<div th:replace="~{fragments/buttons/primary :: primaryButton(text='Continue')}"></div>
```

### Form Fragments Location
- `templates/fragments/forms/` - Input components (text, date, checkbox, etc.)
- `templates/fragments/buttons/` - Button variants. All buttons with `data-module="govuk-button"` (submit buttons and
  link-buttons) must include `data-prevent-double-click="true"` to stop accidental double submissions. The only
  exception is client-side toggles such as the password reveal button.
- `templates/fragments/banners/` - Notification and confirmation banners
- `templates/fragments/layouts/` - Page layout variants
- `templates/fragments/pagination/` - Pagination controls
- `templates/fragments/tabs/` - Tab components
- `templates/fragments/tables/` - Table components
- `templates/fragments/header/` - Page header variants
- `templates/fragments/content/` - Content blocks (confirmation pages, guidance)
- `templates/fragments/conditional/` - Conditional input fields (custom property type, rent frequency, bills)
- `templates/fragments/taskList/` - Task list components

### Using Messages
Messages are defined in YAML files under `src/main/resources/messages/` (see `messages.instructions.md` for full
details). Reference them in templates with the `#{...}` syntax:

```html
<h1 th:text="#{registerProperty.heading}">registerProperty.heading</h1>
<p class="govuk-body" th:text="#{betaBannerFeedback.intro}">betaBannerFeedback.intro</p>
```

**Use the message key as the placeholder text.** The static content between the tags should be the same message key
you pass to `th:text`. This is the established convention across the project.

For parameterised messages, use the `#messages` helper:

```html
<h1 th:text="${#messages.msgWithParams(contentHeader, contentHeaderParams)}">contentHeader</h1>
```

### Back links
If there is a back link on the page, pass it into the layout fragment: `layout(#{example.heading}, ~{::main/content()}, false, ${backUrl}, null)}`.

If there is no back link on the page, pass null as the backUrl: `layout(#{example.heading}, ~{::main/content()}, false, null, null)}`.

### Main class
You can apply classes to the <main> element by passing to layout: `layout(#{example.heading}, ~{::main/content()}, false, null, 'govuk-main-wrapper--l')`.

Always confirm with the user before doing this.

## GOV.UK Design System
- Follow [GOV.UK Design System](https://design-system.service.gov.uk/) patterns
- Use standard class names: `govuk-*`
- Use correct typography: `govuk-heading-l`, `govuk-body`, etc.

## Custom SCSS
- Location: `src/main/resources/css/`
- Import in `custom.scss`
- Prefix custom classes to avoid conflicts

```scss
// _example.scss
.prsdb-custom-component {
    // styles
}
```

## JavaScript
- Location: `src/main/resources/js/`
- Entry point: `src/main/js/index.js`
- Use progressive enhancement (JS enhances, doesn't require)

## Static Assets
- Place in `src/main/resources/assets/`
- Copied to `static/assets/` at build time
- Reference as `/assets/filename.ext`

## Build Commands
```powershell
npm run build      # Build frontend assets
npm test           # Run frontend tests
```

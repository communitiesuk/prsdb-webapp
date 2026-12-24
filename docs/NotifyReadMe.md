# Notify
Notify is the government notification service that we use to send emails, letters and SMS messages.
We have a Notify-integration account that sends the emails for the `integration` and `test` environments.
We have a Notify-prod account that sends the emails for the `production` environment.
You should register for Notify-prod using your MHCLG email address.

Note: When running the app locally we stub the calls to notify by default.

## Formatting templates
Follow [Notify's formatting guidance for emails and letters](https://www.notifications.service.gov.uk/using-notify/formatting)
when writing markdown templates. Notify supports a limited set of Markdown features, and support differs between emails and letters:
- Use `# Heading` for headings in both emails and letters. `## Subheading` is supported for emails, not letters.
- Both support bullet points and numbered steps.
- Use `^ Inset text` for the grey sidebar in emails; Inset text is not supported in letters.
- Use `***` on its own line to insert a page break in a letter.
- Bold, italics and underlined text are not supported.

Check the letter PDF preview in Notify after changing formatting, especially page breaks that could split related content.

## Emails
### Creating emails
When creating a new email you should do so in a markdown file in `src/main/resources/emails`.
You will also need to update `emailTemplates.json` with information about the new emails including the `test_id` and `prod_id` from the notify portal.

### Creating templates on notify
For each email we create in the codebase we also need to create a template on our Notify-integration and Notify-prod accounts.
Once you have created the templates on notify, also in markdown, you will be able to copy the `template ids`.
If you have Notify-integration and Notify-prod on the same account you can copy an email template from one to the other.
You should add the template ids to `emailTemplates.json` where:
- Template id from Notify-integration -> `test_id`
- Template id from Notify-prod -> `prod_id`

If an email must never be sent in an environment, set its id for that environment to `DO_NOT_SEND` instead of a template id.
`NotifyEmailDeliveryService` skips emails with this id without calling Notify, and `NotifyTemplateTests` does not look for them in that Notify service.
Do this for developer only emails that can only be sent on pre-prod.
Do not use this to allow for emails to differ between pre-prod and prod.
Right now we guarantee these match, be very wary about breaking this!

Note: If you don't have access to either of the notify accounts someone on the team should be able to invite you.

#### Updating templates
When updating any email templates you should create a new template with an increased version number on notify instead of editing the existing one.
This is to prevent the notify tests failing for all other branches until your changes have been promoted all the way to production.
You can still edit the existing email template in the codebase.
Update `emailTemplates.json` with the new `test_id` and `prod_id`.

##### Removing old templates
To prevent an accumulation of old templates on notify we should remove old templates once the new ones have been promoted to integration and then production.
To do this you should create a ticket and assign it to 2 sprints ahead of the current one, listing the specific templates to be removed from Notify-integration.
We do not yet have a way of tracking when old templates should be removed from Notify-prod, we should create one when we start regularly pushing to production.

### Receiving emails from Notify - Integration
On the `integration` and `test` environments in order to receive any emails each email needs to be registered as a user on the Notify-integration account.
If you are an admin user on notify you can invite others to register.

### Sending emails Locally
In order to send emails when you're running the app locally you need to use the correct profile and api key.

You need to add the `use-notify` profile to the ‘local’ springboot configuration.
You can do this by editing the configuration of ‘local’ and adding `use-notify` to the `Active profiles` field.

In your `.env` file you should add the Notify - Integration API Key instead as the `EMAILNOTIFICATIONS_APIKEY` variable.

Then when you run the app locally the emails will be sent when they are triggered.

### Sending emails asynchronously
`EmailNotificationService.sendEmail` adds emails to an SQS queue instead of sending them straight to Notify.
The notification worker (`notification-worker` profile) then sends the emails on the queue and retries any that fail.
Emails that still can't be sent are moved to a dead letter queue, which raises an alarm.
Once the problem is fixed, you can resend them by redriving the dead letter queue in the AWS console.

Outside production, emails to recipients who aren't on the Notify allowlist are re-sent to the address in the `EMAILNOTIFICATIONS_ALLOWLIST_FALLBACK_ADDRESS` environment variable.
It's set from the `<environment>-prsdb-notify-allowlist-fallback-email-address` parameter in AWS Parameter Store.
If it's not set, those emails are dropped.

Locally, ElasticMQ (started by `docker-compose.local.yml`) is used in place of SQS, and the app processes the queue itself.

### Emails to ADS users
Users with assisted digital support (ADS) don't have an email address.
Until it's decided how they should be notified (PDJB-1952), emails to them are sent to the sentinel address `ADS_USER_SENTINEL_EMAIL_ADDRESS` (`ads-user@prsdb.invalid`) instead of being skipped.
The notification worker doesn't retry these emails and moves them straight to the dead letter queue, so the attempts can be tracked.

If a notification has a letter template, use `EmailOrLetterNotificationService.sendEmailOrLetter` to post it to ADS users instead.
See [Sending letters asynchronously](#sending-letters-asynchronously).

### Sending emails synchronously
Use `EmailNotificationService.sendEmailSynchronously(recipientAddress, email)` when queueing is not appropriate.
This method always calls the existing delivery service directly instead of adding the email to the queue.
There is no queue, automatic retry or allowlist fallback; delivery exceptions propagate to the caller.

Use this method when the user requires realtime feedback on submitting the email to Notify and can take manual action
if a retry is needed.

### Choosing who to email with a notification matrix
A notification matrix determines everyone who should be emailed about an event, such as `PropertyNotificationMatrix` for property updates.
At a high level, the matrix states that for a given updater and potential recipient pair for an event:
- Should it email them?
- How should the updater's name be reported?

This system may be expanded in the future to return more info around the pair.

They live in `models/dataModels/notificationMatrices`. See `PropertyUpdateEmailService` for an example.
[NotificationMatrixReadMe](NotificationMatrixReadMe.md) shows who the property notification matrix emails.

1. **Work out who made the update.**
   For a request being made by a landlord, use `Updater.getUpdaterFromCurrentRegisteredLandlord(actingLandlord, actingOrgLandlordUser, currentUser)`.
   For a letting agent, use `Updater.getUpdaterFromLettingAgentAccess(lettingAgentAccess)`.
2. **Get the recipients.**
   `getRecipients(updater, propertyOwnership, lettingAgentAccess)` returns each recipient, paired with its `RecipientType`.
   Letting agents and organisation editors are left out unless you pass `includeLettingAgentRecipients = true` or `includeOrgEditorRecipients = true`.
   A recipient's name is null when there isn't one, which is used for letting agents.
3. **Send the emails.**
   Use `getDisplayedUpdater(updater, recipientType)` for the name of the person who made the change, as shown to that recipient.
   Then call `EmailNotificationService.sendEmail(recipient.email, email)`.

```kotlin
val updater = PropertyNotificationMatrix.Updater.getUpdaterFromCurrentRegisteredLandlord(actingLandlord, actingOrgLandlordUser, currentUser)
PropertyNotificationMatrix
    .getRecipients(updater, propertyOwnership, lettingAgentAccess)
    .forEach { (recipientType, recipient) ->
        val displayedUpdater = PropertyNotificationMatrix.getDisplayedUpdater(updater, recipientType)
        emailService.sendEmail(recipient.email, buildEmail(recipient.name, displayedUpdater))
    }
```

In cases where you don't have a name for the recipient, you'll need a separate template that drops the recipient line.
This is because personalisation can't be used inside Notify's conditional text, which is a Notify limitation.
Choose the variant based on whether the recipient's name is null, as `PropertyUpdateConfirmation` does.

### Testing

#### Unit tests
We have unit tests for the emails in `EmailTemplateModelsTests`.

#### Testing against notify templates
`NotifyTemplateTests` checks that the email, letter and SMS templates in Notify match the templates in the codebase.
Every template is checked against both Notify-integration and Notify-prod, so a template that has only been updated in one of them is caught before it reaches production.
The tests are built into our pipelines so run whenever a PR is made.

Each notify service needs its own api key:
- Notify-integration -> `EMAILNOTIFICATIONS_APIKEY`
- Notify-prod -> `EMAILNOTIFICATIONS_PRODUCTION_APIKEY`

A service whose key is not set is skipped, and the tests are disabled entirely when neither key is set.
Templates whose id is `DO_NOT_SEND` for a service are also skipped for that service.

If you want to run them locally you need to add the `notify-template-tests.run.xml` to `.run` directory in the codebase. If you don't have a copy someone on the team should be able to help.
This will give you the test configuration to run the tests locally.
If your copy runs `NotifyEmailTemplateTests`, change it to run `uk.gov.communities.prsdb.webapp.notify.NotifyTemplateTests`.

## Letters
Notify can also send letters by post. Letters use the same Notify accounts and api keys as emails.

### Creating letters
Letter templates follow the same process as emails, but live in `src/main/resources/letters`:
- Add the template body as a markdown file and an entry in `letterTemplates.json` with the `test_id` and `prod_id` from Notify.
  For letters, `subject` in `letterTemplates.json` is the letter heading.
- Add a value to the `LetterTemplate` enum and a model implementing `LetterTemplateModel`.
- Add the model to `templateList` in `LetterTemplateModelsTests`.

`LetterTemplateModelsTests` checks each letter model in its `templateList` matches its markdown template and doesn't use personalisation keys reserved for the recipient address (such as `address_line_1` or `postcode`), and `NotifyTemplateTests` checks the letter templates against Notify alongside the email templates.

### Sending letters asynchronously
`LetterNotificationService.sendLetter(recipientAddress, letter)` adds letters to the same SQS queue as emails instead of sending them straight to Notify.
The async worker then sends the letters on the queue and retries any that fail.
Letters that still can't be sent are moved to the dead letter queue.

Outside production, Notify rejects letters sent with a team API key. Instead, the letter's template, recipient address
and personalisation are emailed to the allowlist fallback address using the `LETTER_TEAM_KEY_FALLBACK_EMAIL` template. If no fallback address is set, those letters are dropped.
See [Sending emails asynchronously](#sending-emails-asynchronously) for further description of the fallback email address outside production.

Create `recipientAddress` with `LetterAddressDataModel.fromNameAndAddress(name, address)`, which adds the recipient's name and condenses the address to Notify's 7-line limit.
- An address must follow [Notify's address rules](https://docs.notifications.service.gov.uk/java.html#send-a-letter):
  - The address must have at least 3 lines.
  - Address must be no more than 7 lines.
  - The first 2 lines of the address must include alphanumeric characters.
  - The last line needs to be a real UK postcode or the name of a country outside the UK.
    Notify checks for international addresses and will automatically charge the correct postage.
    A country is only accepted if sending letters to international addresses is turned on in the Notify service's settings;
    otherwise Notify rejects the address with "Must be a real UK postcode".
  - Address lines must not start with any of the following characters: `@ ( ) = [ ] " \ / , < >`
    ([Notify's validation](https://github.com/alphagov/notifications-utils/blob/19fb1303290242bdf1183979e01c0b6c62b6f3c3/notifications_utils/recipient_validation/postal_address.py#L33) also rejects `~`, although its docs do not list it).

  Notify rejects addresses that break these rules, and the letter send fails with a `PersistentLetterSendException`.
- Letter personalisation must not use the address keys (`address_line_1` to `address_line_7` or `postcode`), as these are set from the recipient address.
  Like Notify, this check ignores case, spaces, underscores and hyphens, so keys such as `Post Code` are also rejected.
- A successful send means Notify has accepted the letter, not that it has been delivered.
- A `TransientLetterSendException` is retried with backoff.
  A `PersistentLetterSendException` or an invalid letter is retried every 30 seconds without backoff, so it reaches the dead letter queue within a few minutes.
  `sendLetter` only throws if the letter can't be added to the queue (a `TransientLetterSendException`), so Notify errors aren't reported to the caller.
  A `PersistentLetterSendException` can mean Notify's response was unreadable, so the letter may already have been posted.
  Check the Notify dashboard for each letter and delete any that were sent before redriving, or they'll be posted again.

To email a recipient if they have an email address and post them a letter otherwise, use `EmailOrLetterNotificationService.sendEmailOrLetter(recipientName, emailAddress, postalAddress, buildEmail, buildLetter)`.
It only builds the email or letter that it sends, and throws a `PrsdbWebException` if the recipient has neither an email address nor a postal address.

To notify a landlord, use `EmailOrLetterNotificationService.sendEmailOrLetterToLandlord(landlord, buildEmail, buildLetter)` instead.
Organisational landlords always have an email address and are never posted letters.
They're emailed in the same way as `EmailNotificationService.sendEmailToLandlord`, which sends the email to each of the organisation's admin users.
Only individual landlords without an email address are posted a letter, to their landlord address.
Don't pass a landlord's details to `sendEmailOrLetter` (for example with `landlord.getDisplayEmail()`), as an organisational landlord would only be emailed at its shared email address, or posted a letter if it doesn't have one.
PDJB-2533 will improve how letters are sent to different kinds of recipient.

### Sending letters locally
Letters are stubbed locally in the same way as emails, and are printed to the console instead.
Letters whose last address line matches a postcode in `local.letters` in `application-local.yml` always fail, so error handling can be tested.
Letters to `TE99 9TF` fail with a transient error and are retried, and letters to `PE99 9PF` fail with a persistent error and are moved to `prsdb-notification-dead-letter-queue` in ElasticMQ.

The `use-notify` profile switches both emails and letters to real Notify calls.
To inspect letter output without calling Notify, keep `local` active, remove `use-notify`, and restart the app.
Trigger a letter-sending action in the app, then look for `STUB LETTER SENT` in the console to see the recipient, template and personalisation.
Emails are also stubbed in this configuration; real emails and stub letters cannot be enabled separately.

Real letters must never be sent locally.
To send test letters through Notify locally, use the `use-notify` profile as described in [Sending emails Locally](#sending-emails-locally) with a test api key.
Letters use the same `EMAILNOTIFICATIONS_APIKEY` as emails, so check the key's
[api key type](https://docs.notifications.service.gov.uk/java.html#api-keys) first:
- **Test** - Notify simulates sending the letter, but it does not appear in the dashboard and is never printed or posted. This is the only type to use locally.
- **Team and guest list** - Notify rejects the letter, as letters cannot be restricted to team members. If your key is this type, you need a test key to send test letters.
- **Live** - Notify prints and posts the letter. Never use a live key locally.

You can check a key's type on the API keys page of the Notify service.

## SMS messages
SMS messages use the same Notify accounts, API keys and default sender configured in Notify.

### Creating SMS messages
SMS templates follow the same process as emails and letters, but live in `src/main/resources/sms`:
- Add a value to the `SmsTemplate` enum and a model implementing `SmsTemplateModel`.
- Add the template body in `src/main/resources/sms` and an entry in `smsTemplates.json` with its `enumName`,
  `bodyLocation`, `test_id` and `prod_id`. SMS templates have no subject.
- Create the matching templates in both Notify services. `NotifyTemplateTests` checks these against the source-controlled copies.

### Sending SMS messages
Use `SmsNotificationService.sendSms(phoneNumber, sms)`. Sending is synchronous and does not use SQS.
A successful return means Notify accepted the message, not that it has been delivered.
Failures are mapped to `PersistentSmsSendException` or `TransientSmsSendException`, with the original error retained as the cause.
There are no automatic retries; check Notify before retrying a failure whose outcome is unknown.

### Sending SMS messages locally
SMS messages are printed to the console instead of sent, using the same profile rules as the email and letter stubs.
The numbers in `local.sms` in `application-local.yml` simulate persistent and transient failures.
Use the `use-notify` profile to send through Notify; the API key type and service settings determine whether real messages
are sent and which recipients are allowed.

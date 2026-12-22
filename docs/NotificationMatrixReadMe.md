# Property notification matrix

These tables describe `PropertyNotificationMatrix`, which decides who is emailed when a property is updated.
They only apply to property notifications.
See [NotifyReadMe](NotifyReadMe.md#choosing-who-to-email-with-a-notification-matrix) for how to use the matrix in code.

## Who we email

Rows are the updater (who made the change) and columns are the `RecipientType`s.

| Updater \ Recipient         | `YOURSELF` | `ORG_LANDLORD_ADMIN_IN_YOUR_ORG` | `ORG_LANDLORD_EDITOR_IN_YOUR_ORG` | `YOUR_WHOLE_ORG_EMAIL` | `INDIVIDUAL_OTHER_LANDLORD` | `ORG_ADMIN_OTHER_LANDLORD` | `ORG_EDITOR_OTHER_LANDLORD` | `WHOLE_ORG_EMAIL_OTHER_LANDLORD` | `LETTING_AGENT_NOT_YOU` |
|-----------------------------|:----------:|:--------------------------------:|:---------------------------------:|:----------------------:|:---------------------------:|:--------------------------:|:---------------------------:|:--------------------------------:|:-----------------------:|
| `IndividualLandlordUpdater` |     X      |                                  |                                   |                        |              X              |             X              |              e              |                X                 |            l            |
| `OrgLandlordAdminUpdater`   |     X      |                X                 |                 e                 |           X            |              X              |             X              |              e              |                X                 |            l            |
| `OrgLandlordEditorUpdater`  |     X      |                X                 |                 e                 |           X            |              X              |             X              |              e              |                X                 |            l            |
| `LettingAgentUpdater`       |     X      |                                  |                                   |                        |              X              |             X              |              e              |                X                 |                         |

When calling `getRecipients()` you can include the following potential recipient types by including the following methods in the recipient builder call.

X = included by `defaultRecipients()`
l = included if `andLettingAgents()` is added
e = included if `andOrgEditors()` is added

- `..._IN_YOUR_ORG` and `YOUR_WHOLE_ORG_EMAIL` are the updater's own organisation. The `..._IN_YOUR_ORG` refers to other org members than the updater.
- `..._OTHER_LANDLORD` are the property's other landlords. For a letting agent updater, that's every landlord on the property.
- `LETTING_AGENT_NOT_YOU` is the property's letting agent, if it has one. This is unless the updater is the letting agent, which would be counted as `YOURSELF`.
- `getRecipients` uses `defaultRecipients()` if no recipient type builder is passed.
- Note that we will not email a recipient type if they do not exist, for instance including `INDIVIDUAL_OTHER_LANDLORD` won't email an individual joint landlord if the property doesn't have any.
Instead, you are defining that if the property does have a joint landlord, do email them.
- If one email address is in more than one included recipient type (ignoring case), `getRecipients` only keeps it once, for the earliest recipient type in the `RecipientType` enum.

## What we show as the updater

When sending an email, we often need to show somebody's name for who made the change.
This is the "displayed updater". It's the same as the updater's name except:
- If the email goes to yourself we show "You" as the updater rather than your name to make the email read more naturally
- If the email goes to a joint landlord and you are in an organisation we show your organisation name rather than your name
  This is done so we don't leak names of members of an organisation to other organisations.
- If the updater is letting agent we don't know their name, so we show "Your letting agent"

`getDisplayedUpdater` is the method that does this work and returns the updater's name to be shown to each recipient type.
It throws if the updater can't send to that recipient type (the blank cells below).

| Updater \ Recipient         | `YOURSELF` | `..._IN_YOUR_ORG` (admin, editor) | `YOUR_WHOLE_ORG_EMAIL` | `..._OTHER_LANDLORD` (all)    | `LETTING_AGENT_NOT_YOU`       |
|-----------------------------|------------|-----------------------------------|------------------------|-------------------------------|-------------------------------|
| `IndividualLandlordUpdater` | "You"      |                                   |                        | Updater's name                | Updater's name                |
| `OrgLandlordAdminUpdater`   | "You"      | Updater's name                    | Updater's name         | Updater's organisation's name | Updater's organisation's name |
| `OrgLandlordEditorUpdater`  | "You"      | Updater's name                    | Updater's name         | Updater's organisation's name | Updater's organisation's name |
| `LettingAgentUpdater`       | "You"      |                                   |                        | "Your letting agent"          |                               |

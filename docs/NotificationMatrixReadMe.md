# Property notification matrix

These tables describe `PropertyNotificationMatrix`, which decides who is emailed when a property is updated.
They only apply to property notifications.
See [NotifyReadMe](NotifyReadMe.md#choosing-who-to-email-with-a-notification-matrix) for how to use the matrix in code.

## Who we email

Rows are the updater (who made the change) and columns are the `RecipientType`s.
An X means that recipient type is emailed.

| Updater \ Recipient         | `YOURSELF` | `ORG_LANDLORD_ADMIN_IN_YOUR_ORG` | `ORG_LANDLORD_EDITOR_IN_YOUR_ORG` | `YOUR_WHOLE_ORG_EMAIL` | `INDIVIDUAL_OTHER_LANDLORD` | `ORG_ADMIN_OTHER_LANDLORD` | `ORG_EDITOR_OTHER_LANDLORD` | `WHOLE_ORG_EMAIL_OTHER_LANDLORD` | `OTHER_LETTING_AGENT` |
|-----------------------------|:----------:|:--------------------------------:|:---------------------------------:|:-------------------------------:|:---------------------------:|:--------------------------:|:---------------------------:|:---------------------------------:|:---------------------:|
| `IndividualLandlordUpdater` |     X      |                                  |                                   |                                 |              X              |             X              |              e              |                 X                 |           l           |
| `OrgLandlordAdminUpdater`   |     X      |                X                 |                 e                 |                X                |              X              |             X              |              e              |                 X                 |           l           |
| `OrgLandlordEditorUpdater`  |     X      |                X                 |                 e                 |                X                |              X              |             X              |              e              |                 X                 |           l           |
| `LettingAgentUpdater`       |     X      |                                  |                                   |                                 |              X              |             X              |              e              |                 X                 |                       |

X = always included
l = included if includeLettingAgentRecipients is true
e = included if includeOrgEditorRecipients is true

- `..._IN_YOUR_ORG` and `YOUR_WHOLE_ORG_EMAIL` are the updater's own organisation. The `..._IN_YOUR_ORG` refers to other org members than the updater.
- `..._OTHER_LANDLORD` are the property's other landlords. For a letting agent updater, that's every landlord on the property.
- `OTHER_LETTING_AGENT` is the property's letting agent, if it has one.
- `getRecipients` leaves out `OTHER_LETTING_AGENT` unless `includeLettingAgentRecipients` is true.
- `getRecipients` leaves out `ORG_LANDLORD_EDITOR_IN_YOUR_ORG` and `ORG_EDITOR_OTHER_LANDLORD` unless `includeOrgEditorRecipients` is true.
- If an email address is found for more than one recipient type, `getRecipients` only keeps it once, for the earliest recipient type in the `RecipientType` enum.

## What we show as the updater

When sending an email, we often need to show somebody's name for who made the change.
This is the "displayed updater'. It's often the same as the updater's name except:
- If the email goes to yourself we want to show "you" as the updater rather than your name
- If the email goes to a joint landlord and you are in an organisation we show your organisation name rather than your name.
-
`getDisplayUpdater` gives the updater's name as shown to each recipient type.
It throws if the updater can't send to that recipient type (the blank cells below).
This is done so, for example, we don't leak names of members of an organisation to other organisations.

| Updater \ Recipient         | `YOURSELF` | `..._IN_YOUR_ORG` (admin, editor) | `YOUR_WHOLE_ORG_EMAIL` | `..._OTHER_LANDLORD` (all)    | `OTHER_LETTING_AGENT`         |
|-----------------------------|------------|-----------------------------------|---------------------------------|-------------------------------|-------------------------------|
| `IndividualLandlordUpdater` | "You"      |                                   |                                 | Updater's landlord's name     | Updater's landlord's name     |
| `OrgLandlordAdminUpdater`   | "You"      | Updater's user's name             | Updater's user's name           | Updater's Organisation's name | Updater's Organisation's name |
| `OrgLandlordEditorUpdater`  | "You"      | Updater's user's name             | Updater's user's name           | Updater's Organisation's name | Updater's Organisation's name |
| `LettingAgentUpdater`       | "You"      |                                   |                                 | "Your letting agent"          |                               |

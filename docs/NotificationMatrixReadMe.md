# Property notification matrix

These tables describe `PropertyNotificationMatrix`, which decides who is emailed when a property is updated.
They only apply to property notifications.
See [NotifyReadMe](NotifyReadMe.md#choosing-who-to-email-with-a-notification-matrix) for how to use the matrix in code.

## Who we email

Rows are the updater (who made the change) and columns are the `RecipientType`s.
An X means that recipient type is emailed.
Some types will never be emailed, this is since they don't exist.

| Updater \ Recipient         | `YOURSELF` | `ORG_LANDLORD_ADMIN_IN_YOUR_ORG` | `ORG_LANDLORD_EDITOR_IN_YOUR_ORG` | `YOUR_ORG_SHARED_EMAIL_ADDRESS` | `INDIVIDUAL_OTHER_LANDLORD` | `ORG_ADMIN_OTHER_LANDLORD` | `ORG_EDITOR_OTHER_LANDLORD` | `ORG_SHARED_EMAIL_OTHER_LANDLORD` | `OTHER_LETTING_AGENT` |
|-----------------------------|:----------:|:--------------------------------:|:---------------------------------:|:-------------------------------:|:---------------------------:|:--------------------------:|:---------------------------:|:---------------------------------:|:---------------------:|
| `IndividualLandlordUpdater` |     X      |                                  |                                   |                                 |              X              |             X              |              X              |                 X                 |           X           |
| `OrgLandlordAdminUpdater`   |     X      |                X                 |                 X                 |                X                |              X              |             X              |              X              |                 X                 |           X           |
| `OrgLandlordEditorUpdater`  |     X      |                X                 |                 X                 |                X                |              X              |             X              |              X              |                 X                 |           X           |
| `LettingAgentUpdater`       |     X      |                                  |                                   |                                 |              X              |             X              |              X              |                 X                 |                       |

- `..._IN_YOUR_ORG` and `YOUR_ORG_SHARED_EMAIL_ADDRESS` are the updater's own organisation, never including the updater themselves.
- `..._OTHER_LANDLORD` are the property's other landlords. For a letting agent updater, that's every landlord on the property.
- `OTHER_LETTING_AGENT` is the property's letting agent, if it has one.
- `getRecipients` leaves out `OTHER_LETTING_AGENT` unless `includeLettingAgentRecipients` is true.
- `getRecipients` leaves out `ORG_LANDLORD_EDITOR_IN_YOUR_ORG` and `ORG_EDITOR_OTHER_LANDLORD` unless `includeOrgEditorRecipients` is true.
- If an email address is found for more than one recipient type, `getRecipients` only keeps it once, for the earliest recipient type in the `RecipientType` enum.

## What we show as the updater

`getDisplayUpdater` gives the updater's name as shown to each recipient type.
The first letter is capitalised by default; pass `capitaliseFirst = false` to keep it lowercase.
It throws if the updater can't send to that recipient type (the blank cells below).
This is done so, for example, we don't leak names of members of an organisations to other organisations.

| Updater \ Recipient         | `YOURSELF` | `..._IN_YOUR_ORG` (admin, editor) | `YOUR_ORG_SHARED_EMAIL_ADDRESS` | `..._OTHER_LANDLORD` (all) | `OTHER_LETTING_AGENT`      |
|-----------------------------|------------|-----------------------------------|---------------------------------|----------------------------|----------------------------|
| `IndividualLandlordUpdater` | You        |                                   |                                 | Individual landlord's name | Individual landlord's name |
| `OrgLandlordAdminUpdater`   | You        | Admin user's name                 | Admin user's name               | Organisation's name        | Organisation's name        |
| `OrgLandlordEditorUpdater`  | You        | Editor user's name                | Editor user's name              | Organisation's name        | Organisation's name        |
| `LettingAgentUpdater`       | You        |                                   |                                 | Your letting agent         |                            |

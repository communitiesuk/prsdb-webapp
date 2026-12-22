# Deleting mistaken registrations

`scripts/database/delete-mistaken-registration.sql` permanently deletes one property, individual landlord or
organisational landlord that was registered by mistake, together with its audit history (the `*_aud` tables) and page
view audits. Use it only when a registration should never have existed. For anything else, use the deregistration and
deactivation features in the app.

## Before running

- Write access to the environment's database via the bastion host, and `psql` 10 or later.
- The registration number to delete, e.g. `P-ABCD-EFGH` or `L-ABCD-EFGH`.

## Running

Always do a dry run first. It reports everything the script would do, then rolls back:

```
psql "<connection>" -v reg_num=P-ABCD-EFGH -f scripts/database/delete-mistaken-registration.sql
```

Check the output, then delete:

```
psql "<connection>" -v reg_num=P-ABCD-EFGH -v confirm=yes -f scripts/database/delete-mistaken-registration.sql
```

The script runs in a single transaction. Any error stops it with nothing changed.

## What it refuses

| Case                                      | What to do                                                                                          |
|-------------------------------------------|-----------------------------------------------------------------------------------------------------|
| A property with more than one landlord    | Remove the other landlords in the app, then re-run                                                  |
| A landlord with any properties            | Delete each property with its own `P-` run (or remove the landlord from it in the app), then re-run |
| An organisation with more than one user   | Remove the other users in the app, then re-run                                                      |
| Letting agent (`A-`) registration numbers | Not supported                                                                                       |

## What it deletes and keeps

- Deletes the record, its child rows (compliance, certificate uploads, licences, property manager, freeholders,
  superior landlords, joint landlord and organisation invitations, letting agent access, governing body members,
  organisation user), its full audit history, its page view audits, and its current manually entered addresses.
- For a landlord, also deletes the user account and their saved journeys, unless they are also a local council user or
  system operator.
- Keeps payments (detached from the deleted record), the registration number row (so the number is never reissued),
  NGD addresses, other records' audit history, and audit revisions left with no audit rows. Subject identifiers in
  these, and in page views of other records, are left as they are.
- Leaves the remaining landlord of a deleted property unchanged.
- Sends no emails.

## After deleting

- Delete the certificate uploads listed under "Certificate uploads to delete manually from S3" from the environment's
  uploads bucket (or quarantine bucket for `QUARANTINED` files). Skip any with status `DELETED`.
- Raise refunds in GOV.UK Pay for any `SUCCEEDED` payments listed, if appropriate.
- Record the registration number, environment, date and who ran it in the ticket. The script leaves no trace in the
  database.

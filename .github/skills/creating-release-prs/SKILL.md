---
name: creating-release-prs
description: Use when asked to create release PRs, prepare releases, or deploy to test or nft environments for prsdb repositories.
allowed-tools: 'shell(git status) shell(git diff) shell(git log) shell(git show) shell(git branch) shell(git fetch) shell(git rev-parse) shell(git merge-tree) shell(git switch) shell(git merge) shell(git add) shell(git commit) shell(git push) shell(gh pr list) shell(gh pr view) shell(gh pr create) shell(gh pr edit) shell(gh pr close)'
---

# Creating Release PRs

Create release PRs for main -> test and main -> nft branches in **both repositories**:
- `communitiesuk/prsdb-infra`
- `communitiesuk/prsdb-webapp`

## Process

1. **Fetch latest changes** from origin for both repositories.
2. **Check commits** between branches using `git log origin/{target}..origin/main --oneline`.
3. **Find existing and previous release PRs.** Reuse an existing release's number, notes and release branch;
   otherwise determine the next release number and follow the existing format.
4. **Create a release branch** from the **destination**, named `release/main-to-{target}-{N}`
   (e.g. `release/main-to-test-{N}` from `origin/test`), or reuse the existing release branch for this release.
   Never raise a release PR directly from `main`.
5. **Merge the source into the release branch** (`git merge origin/main`) with a normal merge commit. If it
   conflicts, follow the conflict-resolution procedure below.
6. **Check the release branch merges cleanly** into the destination using
   `git merge-tree --write-tree origin/{target} release/main-to-{target}-{N}`.
   Inspect its exit status before running another command (`$LASTEXITCODE` in PowerShell or `$?` in Bash):
   - `0`: push the release branch and create or update the PR.
   - `1`: the destination has advanced; merge its latest revision into the release branch and resolve as below.
   - Any other status: stop and investigate the failed check; do not treat it as a clean merge.
7. **Create or update the PR** from the release branch into the destination, with release notes summarising the
   changes. Recheck if either branch advances during preparation; an unknown GitHub mergeability result is not
   confirmation that the PR is conflict-free.
8. **Keep normal merges into environment branches.** Do not squash a code release or change the merge queue/squash
   policy for development and feature-config PRs into `main`.

## When the code release conflicts

- Resolve conflicts on the release branch while merging the intended source revision and any newer destination
  changes into it, completing the normal merge commits.
- Review flag conflicts by flag/release name rather than blindly accepting either side's whole config file: feature
  releases cherry-picked to the destination can make its flag config conflict with the source's, and the source may
  add or retire flags with its code changes.
- Recheck using the release branch as the source, for example
  `git merge-tree --write-tree origin/test release/main-to-test-{N}`, and review its diff against the destination.
  Do not repeatedly check the original conflicting source/destination pair after resolving on the release branch.
- Preserve the release number, notes and any special instructions on the PR. If replacing an older direct
  `main -> {target}` PR, link its replacement, update the release tracking ticket and close the superseded PR.
- Do not resolve conflicts on `main` or merge the release branch back into the source. Normal-merging the
  release branch into the destination preserves ancestry for the next promotion.

For `test -> production`, the same procedure uses `production` as the destination and `test` as the source.

If the destination advances before the release merges, merge its latest revision into the release branch and
repeat the conflict check and diff review. If more source changes are included, refresh the release notes and checks.

## Release Notes Format

- Group commits by ticket number (PDJB-\*)
- Order tickets by the position of their first commit in the git log (oldest first)
- Combine related commits under a single ticket entry
- Group PDJB-NONE items together at the end
- Use format: `TICKET: Brief description`

Example:
```
## Release notes

PDJB-119: Send joint landlord invitations
PDJB-273: Join a registered property as a joint landlord
PDJB-467: Gas safety task, EICR task, EPC task
PDJB-NONE: Fixes bug on windows, Updates test seed data
```

## PR Title Format

- main -> test: `Release main to test #N` (increment from last release)
- main -> nft: `Release main to nft #N` (increment from last release)

## Commands

```bash
# Check commits to release (fetch and log in same command)
git fetch origin && git log origin/test..origin/main --oneline
git fetch origin && git log origin/nft..origin/main --oneline

# Find previous release PR numbers
gh pr list --repo communitiesuk/prsdb-webapp --state all --search "Release main to test" --limit 5
gh pr list --repo communitiesuk/prsdb-webapp --state all --search "Release main to nft" --limit 5

# Create the release branch from the destination and merge main into it
git switch -c release/main-to-test-N origin/test
git merge origin/main

# Check the release branch merges cleanly; inspect the exit status immediately
git merge-tree --write-tree origin/test release/main-to-test-N

# Push the release branch and create the PR (only when no draft exists)
git push -u origin release/main-to-test-N
gh pr create --base test --head release/main-to-test-N --title "Release main to test #N" --body "## Release notes

..."
```

## Notes

- If no commits exist between branches, no PR is needed.
- Stop if fetching fails. Run the merge check separately for each repository and target; a clean test merge does not
  establish that NFT is conflict-free.
- Manual tasks needed during a release (e.g. populating a new secret in AWS) are tracked on the Jira release ticket,
  where developers add them when they merge the PR that needs them. Most releases have none.
- Leave the PR's `## Special release instructions` section empty unless a task has to happen at a specific point while
  merging the PR, and then just point to the Jira release ticket.
- When updating a draft PR, preserve any existing special release instructions.
- Repeat the process for both `prsdb-infra` and `prsdb-webapp` repositories.
- All release PRs made at the same time should use the same release number for consistency. This may lead to infra skipping a release. This is fine.

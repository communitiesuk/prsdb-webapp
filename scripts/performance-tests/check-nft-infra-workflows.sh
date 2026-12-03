#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${GH_TOKEN:-}" ]]; then
  echo "GH_TOKEN is required to verify NFT infrastructure workflow status; refusing performance run." >&2
  exit 1
fi

for workflow in apply-nft.yml deploy-nft.yml; do
  for status in queued in_progress waiting requested pending; do
    if ! response="$(curl -q --fail --silent --show-error --proto '=https' --connect-timeout 10 --max-time 30 \
      --header "Authorization: Bearer ${GH_TOKEN}" \
      "https://api.github.com/repos/communitiesuk/prsdb-infra/actions/workflows/${workflow}/runs?status=${status}&per_page=1")"; then
      echo "Unable to verify NFT infrastructure workflow status; refusing performance run." >&2
      exit 1
    fi
    if ! jq -s -e 'length == 1 and (.[0] | type == "object" and .total_count == 0 and (.workflow_runs | type == "array" and length == 0))' <<<"$response" >/dev/null 2>&1; then
      echo "NFT infrastructure workflow is active or its status is invalid; refusing performance run." >&2
      exit 1
    fi
  done
done

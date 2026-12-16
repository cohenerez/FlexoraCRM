#!/usr/bin/env bash
# Pushes a lead into the running system the way a real source would, so the
# whole path - signature, normalisation, matching, the review queue - can be
# exercised without a Google form or a Facebook app.
#
#   ./scripts/send-test-lead.sh form               a complete lead, as a form sends it
#   ./scripts/send-test-lead.sh form --dup         the same phone again, to see a match
#   ./scripts/send-test-lead.sh form --clash       same phone, different details
#   ./scripts/send-test-lead.sh form --bad-phone   a number that cannot be read
#   ./scripts/send-test-lead.sh meta               a signed Meta webhook
#   ./scripts/send-test-lead.sh meta --bad-sig     the same with a wrong signature
#
# Secrets come from the environment, the same ones the server reads:
#   INTAKE_FORM_SECRET, META_APP_SECRET
# Override the target with BASE_URL (default http://localhost:8080).

set -euo pipefail
BASE_URL=${BASE_URL:-http://localhost:8080}
MODE=${1:-}
VARIANT=${2:-}

die() { echo "$1" >&2; exit 1; }

case "$MODE" in
  form)
    [[ -n "${INTAKE_FORM_SECRET:-}" ]] || die "INTAKE_FORM_SECRET is not set. Set the same value the server has."

    phone="052-7654321"
    first="נועה"; last="בר-אל"; email="noa.barel@example.com"; city="גבעתיים"
    case "$VARIANT" in
      --dup)       ;;                                   # same person, same details
      --clash)     last="ברק"; email="noa.other@example.com"; city="חולון" ;;
      --bad-phone) phone="12345" ;;
      "")          ;;
      *)           die "unknown variant: $VARIANT" ;;
    esac

    body=$(cat <<JSON
{"responseId":"test-$(date +%s)-${VARIANT#--}",
 "firstName":"$first","lastName":"$last",
 "phone":"$phone","email":"$email",
 "gender":"נקבה","city":"$city","marketingConsent":true}
JSON
)
    echo "POST $BASE_URL/api/webhooks/form"
    echo "$body"
    echo
    curl -sS -i -X POST "$BASE_URL/api/webhooks/form" \
      -H 'Content-Type: application/json' \
      -H "X-Intake-Secret: $INTAKE_FORM_SECRET" \
      --data-binary "$body" | head -1
    ;;

  meta)
    [[ -n "${META_APP_SECRET:-}" ]] || die "META_APP_SECRET is not set. Set the same value the server has."

    # Shaped exactly like Meta's: identifiers only, no answers. The server
    # reads the answers back from the Graph API, which needs a Page token -
    # so without one this proves the signature path and stops there.
    body=$(cat <<JSON
{"object":"page","entry":[{"id":"100000000000000","time":$(date +%s),
 "changes":[{"field":"leadgen","value":{
   "leadgen_id":"test-$(date +%s)","form_id":"900000000000000",
   "page_id":"100000000000000","created_time":$(date +%s)}}]}]}
JSON
)
    sig=$(printf '%s' "$body" | openssl dgst -sha256 -hmac "$META_APP_SECRET" | awk '{print $NF}')
    [[ "$VARIANT" == "--bad-sig" ]] && sig="${sig:0:63}0"

    echo "POST $BASE_URL/api/webhooks/meta"
    echo "X-Hub-Signature-256: sha256=$sig"
    echo
    curl -sS -i -X POST "$BASE_URL/api/webhooks/meta" \
      -H 'Content-Type: application/json' \
      -H "X-Hub-Signature-256: sha256=$sig" \
      --data-binary "$body" | head -1
    echo
    echo "200 means the signature was accepted. Whether the lead itself arrived"
    echo "depends on META_PAGE_TOKEN; check the log either way:"
    echo "  docker compose logs backend | grep -i 'meta lead'"
    ;;

  *)
    sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'
    exit 2
    ;;
esac

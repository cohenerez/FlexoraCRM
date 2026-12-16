#!/usr/bin/env bash
# Fills a running FlexoraCRM with one plausible month of work, through the
# real API, so every screen has something true to show.
#
# Nothing is inserted into the database directly: leads come in through the
# form webhook, participants are created through the intake queue or the
# participants endpoint, invitations through the events endpoint. If a screen
# looks right afterwards, the path behind it works.
#
# Usage:
#   APP_ADMIN_PASSWORD='...' ./scripts/demo-walkthrough.sh
#
# Optional:
#   BASE_URL             default http://localhost:8080
#   APP_ADMIN_USERNAME   default admin
#   INTAKE_FORM_SECRET   if set, four leads arrive through the webhook too
#
# Every phone number it creates starts 050-55, so the demo rows are easy to
# find and delete later.

set -euo pipefail

BASE_URL=${BASE_URL:-http://localhost:8080}
USERNAME=${APP_ADMIN_USERNAME:-admin}
PASSWORD=${APP_ADMIN_PASSWORD:-}
JAR=$(mktemp -t flexora-cookies.XXXXXX)
# The status goes in a file, not a variable: every call below is made inside
# a command substitution, which runs in a subshell, and a variable set there
# never reaches the caller. A file is shared; a variable is not.
CODE=$(mktemp -t flexora-code.XXXXXX)
trap 'rm -f "$JAR" "$CODE"' EXIT

[[ -n "$PASSWORD" ]] || {
  echo "APP_ADMIN_PASSWORD is not set." >&2
  echo "It is in the log of the run that seeded the users:" >&2
  echo "  docker compose logs backend | grep 'generated password'" >&2
  exit 1
}

if command -v python3 > /dev/null; then
  json() { python3 -c 'import json,sys; d=json.load(sys.stdin); print(d[sys.argv[1]] if isinstance(d,dict) else d[0][sys.argv[1]])' "$1"; }
elif command -v jq > /dev/null; then
  json() { jq -r ".$1 // .[0].$1"; }
else
  echo "Neither python3 nor jq is available; one is needed to read ids back." >&2
  exit 1
fi

say()  { printf '\n\033[1m%s\033[0m\n' "$1"; }
step() { printf '  %s\n' "$1"; }

# --- sign in ---------------------------------------------------------------
curl -sS -c "$JAR" "$BASE_URL/api/auth/csrf" > /dev/null || {
  echo "Cannot reach $BASE_URL - is the backend running?" >&2; exit 1; }

xsrf() { awk '$6 == "XSRF-TOKEN" {print $7}' "$JAR" | tail -1; }

code=$(curl -sS -b "$JAR" -c "$JAR" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/api/auth/login" \
  -H "X-XSRF-TOKEN: $(xsrf)" \
  --data-urlencode "username=$USERNAME" --data-urlencode "password=$PASSWORD")
[[ "$code" == "204" ]] || { echo "Login failed (HTTP $code). Check the password." >&2; exit 1; }

# Signing in rotates the session id, and with it the CSRF token. The one read
# a moment ago belongs to the session that no longer exists, and every write
# with it comes back 403. The app's own client re-primes here for the same
# reason; this does the same.
curl -sS -b "$JAR" -c "$JAR" "$BASE_URL/api/auth/csrf" > /dev/null
say "Signed in as $USERNAME"

# Captures the status as well as the body. Parsing a response without
# checking it first is how a failed call turns into a stack trace about a
# missing key three lines later, which says nothing about what went wrong.
api() {  # api METHOD PATH [BODY]
  local method=$1 path=$2 body=${3:-} out
  out=$(mktemp)
  if [[ -n "$body" ]]; then
    curl -sS -b "$JAR" -c "$JAR" -o "$out" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
      -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $(xsrf)" --data-binary "$body" > "$CODE"
  else
    curl -sS -b "$JAR" -c "$JAR" -o "$out" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
      -H "X-XSRF-TOKEN: $(xsrf)" > "$CODE"
  fi
  # One retry on 403. A rotated token is the common cause and re-priming
  # fixes it; anything else fails the same way twice and is reported.
  if [[ "$(cat "$CODE")" == "403" && "$method" != "GET" ]]; then
    curl -sS -b "$JAR" -c "$JAR" "$BASE_URL/api/auth/csrf" > /dev/null
    if [[ -n "$body" ]]; then
      curl -sS -b "$JAR" -c "$JAR" -o "$out" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
        -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $(xsrf)" --data-binary "$body" > "$CODE"
    else
      curl -sS -b "$JAR" -c "$JAR" -o "$out" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
        -H "X-XSRF-TOKEN: $(xsrf)" > "$CODE"
    fi
  fi

  cat "$out"; rm -f "$out"
}

code() { cat "$CODE" 2>/dev/null || echo 0; }

# For calls whose failure should stop everything.
apiOrDie() {
  local out
  out=$(api "$@")
  if [[ "$(code)" -ge 400 ]]; then
    echo >&2
    echo "  $1 $2 answered HTTP $(code)" >&2
    echo "  $out" >&2
    exit 1
  fi
  echo "$out"
}

# Re-runnable on purpose: a phone that is already in the book means this
# person was created by an earlier run, so the existing one is reused rather
# than the whole walkthrough stopping on a duplicate.
person() {  # person FIRST LAST PHONE GENDER BIRTH CITY STATUS SOURCE
  local out
  out=$(api POST /api/participants "$(cat <<JSON
{"firstName":"$1","lastName":"$2","phone":"$3","gender":"$4","birthDate":"$5",
 "city":"$6","status":"$7","source":"$8","marketingConsent":true,
 "email":"demo$(echo "$3" | tr -d '-')@example.com"}
JSON
)")
  if [[ "$(code)" -lt 400 ]]; then
    echo "$out" | json id
    return
  fi
  if [[ "$(code)" == "409" ]]; then
    api GET "/api/participants?q=$3" | python3 -c \
      'import json,sys; d=json.load(sys.stdin); print(d[0]["id"]) if d else sys.exit("no match for an existing phone")'
    return
  fi
  echo >&2
  echo "  creating $1 $2 answered HTTP $(code)" >&2
  echo "  $out" >&2
  exit 1
}

# --- a pool, with the imbalance a matchmaker actually faces ----------------
say "Building the pool"
declare -a W M
i=0
for row in \
  "מיכל:אדרי:0505500001:1996-02-11:תל אביב" \
  "נועה:לוי:0505500002:1994-07-23:רמת גן" \
  "שירה:כהן:0505500003:1993-11-02:גבעתיים" \
  "טל:מזרחי:0505500004:1992-04-18:תל אביב" \
  "רותם:פרץ:0505500005:1991-09-30:הרצליה" \
  "אדר:ביטון:0505500006:1990-01-15:פתח תקווה" \
  "הילה:שמש:0505500007:1989-06-08:רעננה" \
  "יעל:ברק:0505500008:1988-12-21:תל אביב"; do
  IFS=: read -r f l p b c <<< "$row"
  id=$(person "$f" "$l" "$p" FEMALE "$b" "$c" ACTIVE MANUAL); W+=("$id"); i=$((i+1))
done
step "${#W[@]} women"

for row in \
  "איתי:בן דוד:0505500011:1993-03-05:מודיעין" \
  "רון:אלפסי:0505500012:1991-08-14:הרצליה" \
  "עומר:קליין:0505500013:1989-05-27:רעננה" \
  "גיא:רוזנברג:0505500014:1987-10-03:תל אביב"; do
  IFS=: read -r f l p b c <<< "$row"
  id=$(person "$f" "$l" "$p" MALE "$b" "$c" ACTIVE REFERRAL); M+=("$id")
done
step "${#M[@]} men - the gap is the point; it shows up on the reports screen"

# --- leads arriving on their own -------------------------------------------
if [[ -n "${INTAKE_FORM_SECRET:-}" ]]; then
  say "Leads arriving through the form webhook"
  lead() {  # lead RESPONSE_ID FIRST LAST PHONE GENDER CITY
    curl -sS -o /dev/null -w "    %{http_code}  $2 $3\n" -X POST "$BASE_URL/api/webhooks/form" \
      -H 'Content-Type: application/json' -H "X-Intake-Secret: $INTAKE_FORM_SECRET" \
      --data-binary "{\"responseId\":\"$1\",\"firstName\":\"$2\",\"lastName\":\"$3\",
        \"phone\":\"$4\",\"email\":\"$2@example.com\",\"gender\":\"$5\",
        \"city\":\"$6\",\"marketingConsent\":true}"
  }
  lead demo-1 "אורית" "שגב"  "0505500021" "נקבה" "חולון"
  lead demo-2 "דקל"  "אבני"  "0505500022" "זכר"  "כפר סבא"
  # same number as מיכל above, different surname: a conflict, not a duplicate
  lead demo-3 "מיכל" "אדרי-כהן" "050-550-0001" "נקבה" "רמת השרון"
  # unreadable number: nothing to match on
  lead demo-4 "יובל" "נחום" "12345" "זכר" "אשדוד"
  step "two clean, one conflicting, one unreadable - see the קליטה screen"
else
  say "Skipping the webhook leads (INTAKE_FORM_SECRET is not set)"
fi

# --- an event, and a guest list --------------------------------------------
say "An event with a guest list"
when=$(python3 -c "import datetime;print((datetime.date.today()+datetime.timedelta(days=11)).isoformat())" 2>/dev/null || date -v+11d +%Y-%m-%d)
event=$(apiOrDie POST /api/events "$(cat <<JSON
{"title":"ערב היכרות בתל אביב","startsAt":"${when}T20:00:00",
 "location":"רוטשילד 12, תל אביב","capacity":24,"price":120,
 "targetAgeMin":28,"targetAgeMax":42,"status":"PLANNED"}
JSON
)" | json id)
step "event #$event on $when"

ids=$(printf '%s,' "${W[@]}" "${M[@]}"); ids="[${ids%,}]"
api POST "/api/events/$event/invitations" "{\"participantIds\":$ids,\"channel\":\"WHATSAPP\"}" > /dev/null
step "$(( ${#W[@]} + ${#M[@]} )) invited"

n=0
for inv in $(api GET "/api/events/$event/invitations" | python3 -c 'import json,sys;[print(r["id"]) for r in json.load(sys.stdin)]'); do
  n=$((n+1))
  [[ $n -le 9 ]] && api PATCH "/api/invitations/$inv" '{"status":"CONFIRMED"}' > /dev/null
done
step "9 confirmed, the rest still invited"

# --- the pipeline ----------------------------------------------------------
say "Matches at every stage"
pair() { api POST /api/pairings "{\"participantAId\":$1,\"participantBId\":$2,\"status\":\"$3\",\"origin\":\"$4\"}" > /dev/null; }
pair "${W[0]}" "${M[0]}" SUGGESTED      MATCHMAKER
pair "${W[1]}" "${M[1]}" SUGGESTED      EVENT
pair "${W[2]}" "${M[2]}" DETAILS_SHARED MATCHMAKER
pair "${W[3]}" "${M[3]}" MET            EVENT
pair "${W[4]}" "${M[0]}" CONTINUING     MATCHMAKER
pair "${W[5]}" "${M[1]}" CLOSED         MATCHMAKER
step "six, one in each column of the board"

say "Tasks"
task() { api POST /api/tasks "{\"title\":\"$1\",\"dueAt\":\"$2\",\"priority\":\"$3\",\"status\":\"OPEN\"}" > /dev/null; }
today=$(date +%Y-%m-%d)
past=$(python3 -c "import datetime;print((datetime.date.today()-datetime.timedelta(days=3)).isoformat())" 2>/dev/null || date -v-3d +%Y-%m-%d)
task "להתקשר למיכל לפני המפגש"      "${today}T17:00:00" HIGH
task "לאשר את המקום ברוטשילד"        "${today}T19:00:00" NORMAL
task "להעביר פרטים לשירה ולעומר"     "${past}T12:00:00"  HIGH
step "two due today, one overdue"

# --- what to show ----------------------------------------------------------
cat <<'EOF'

Ready. A walkthrough that follows the work rather than the menu:

  1. בית          what today looks like: two tasks due, one overdue in amber,
                  the next event and how many have confirmed
  2. קליטה        a lead that arrived by itself, one that contradicts someone
                  already in the book, and one with a number that cannot be
                  read. Approve the clean one and watch it become a participant
  3. משתתפים      the pool the approvals feed
  4. מפגשים       open the event: 12 invited, 9 confirmed, 24 seats
  5. שידוכים      the board. Drag a card from הוצע to פרטים הועברו and the
                  share dialog opens instead of a silent status change
  6. דוחות        the age pyramid. Eight women, four men, and the gap sits in
                  the band where most of the matching happens
  7. משימות       the same tasks as on the home screen, with the overdue one

Everything above arrived through the same endpoints the screens use.
Demo rows all have phone numbers starting 050-55.
EOF

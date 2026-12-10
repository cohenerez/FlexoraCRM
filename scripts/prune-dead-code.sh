#!/usr/bin/env bash
# Removes code that no request can reach.
#
# The lists below came from a reachability analysis: start at the controllers
# this project actually serves, at SecurityConfig and at BackendApplication,
# then follow imports, inheritance and interface implementations. Spring wires
# by type rather than by import, so implementations of a reachable interface
# count as reachable. Everything left over is in here.
#
# It was then checked the other way round: no surviving file imports anything
# on these lists. That check is repeated at run time, so an edit made since
# cannot be silently deleted out from under you.
#
# Dry run by default. Nothing is removed without --apply.
#
#   ./scripts/prune-dead-code.sh                  what would go, every stage
#   ./scripts/prune-dead-code.sh frontend         one stage, still a dry run
#   ./scripts/prune-dead-code.sh --apply backend  actually remove it
#
# Order: backend, then legacy-auth, then frontend. Running legacy-auth first
# is refused by the reference check, which is the point of it.
#
# The two backend groups cannot be separated. The wp-ahmed Google module
# imports entity.Lead, entity.File and service.lead, and those same classes
# import back into google.model and google.service. They arrived as one copy
# and they leave as one. The frontend group is independent of both.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APPLY=false
VERIFY=true
STAGE=""

for arg in "$@"; do
  case "$arg" in
    --apply)     APPLY=true ;;
    --no-verify) VERIFY=false ;;
    backend|legacy-auth|frontend|all) STAGE="$arg" ;;
    google|legacy)
      echo "The google and legacy groups import each other and cannot be removed" >&2
      echo "separately. Use the 'backend' stage, which covers both." >&2
      exit 2 ;;
    *) echo "unknown argument: $arg" >&2; exit 2 ;;
  esac
done
[[ -z "$STAGE" ]] && STAGE=all

# --- what each stage removes -------------------------------------------------

# The whole wp-ahmed Google module. The Google integration this project uses
# lives in integration/google and is untouched by this list.
GOOGLE=(
  "backend/src/main/java/com/flexora/backend/google/config/GoogleApiConfig.java"
  "backend/src/main/java/com/flexora/backend/google/config/GoogleApiProperties.java"
  "backend/src/main/java/com/flexora/backend/google/config/GoogleAuthorizationCodeFlowWrapper.java"
  "backend/src/main/java/com/flexora/backend/google/controller/GoogleCalendarController.java"
  "backend/src/main/java/com/flexora/backend/google/controller/GoogleDriveController.java"
  "backend/src/main/java/com/flexora/backend/google/controller/GoogleGmailController.java"
  "backend/src/main/java/com/flexora/backend/google/dao/EventDateTime.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/AppointmentSlot.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/Event.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/EventAttendee.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/EventDateTime.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/EventDisplay.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/EventDisplayList.java"
  "backend/src/main/java/com/flexora/backend/google/model/calendar/EventList.java"
  "backend/src/main/java/com/flexora/backend/google/model/drive/GoogleDriveFile.java"
  "backend/src/main/java/com/flexora/backend/google/model/drive/GoogleDriveFolder.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/Attachment.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/Body.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/CustomHeader.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/EmailPage.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/GmailApiMessage.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/GmailEmailInfo.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/GoogleGmailEmail.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/Part.java"
  "backend/src/main/java/com/flexora/backend/google/model/gmail/Payload.java"
  "backend/src/main/java/com/flexora/backend/google/service/GoogleCalendarApiService.java"
  "backend/src/main/java/com/flexora/backend/google/service/GoogleCalendarApiServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/service/acess/GoogleAccessService.java"
  "backend/src/main/java/com/flexora/backend/google/service/acess/GoogleAccessServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/service/calendar/GoogleCalendarApiService.java"
  "backend/src/main/java/com/flexora/backend/google/service/calendar/GoogleCalendarApiServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/service/drive/GoogleDriveApiService.java"
  "backend/src/main/java/com/flexora/backend/google/service/drive/GoogleDriveApiServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/service/gmail/GmailEmailService.java"
  "backend/src/main/java/com/flexora/backend/google/service/gmail/GoogleGmailApiService.java"
  "backend/src/main/java/com/flexora/backend/google/service/gmail/GoogleGmailApiServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/service/gmail/GoogleGmailLabelService.java"
  "backend/src/main/java/com/flexora/backend/google/service/gmail/GoogleGmailLabelServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/google/util/GoogleApiHelper.java"
  "backend/src/main/java/com/flexora/backend/google/util/GsonUtil.java"
  "backend/src/main/java/com/flexora/backend/google/util/PageTokenManager.java"
  "backend/src/main/java/com/flexora/backend/google/util/StringSetWrapper.java"
  "backend/src/main/java/com/flexora/backend/google/util/TimeDateUtil.java"
  "backend/src/main/java/com/flexora/backend/google/util/TimeZoneLabel.java"
)

# The wp-ahmed CRM: contracts, leads, tickets, email templates, their
# repositories and services, and the second user/role/login system that came
# with them.
LEGACY=(
  "backend/src/main/java/com/flexora/backend/controller/EmailSettingsController.java"
  "backend/src/main/java/com/flexora/backend/controller/EmailTemplatesController.java"
  "backend/src/main/java/com/flexora/backend/controller/GoogleSettingsController.java"
  "backend/src/main/java/com/flexora/backend/customValidations/EndTimeAfterStartTime.java"
  "backend/src/main/java/com/flexora/backend/customValidations/EndTimeAfterStartTimeValidator.java"
  "backend/src/main/java/com/flexora/backend/customValidations/FutureDate.java"
  "backend/src/main/java/com/flexora/backend/customValidations/FutureDateValidator.java"
  "backend/src/main/java/com/flexora/backend/customValidations/SameDay.java"
  "backend/src/main/java/com/flexora/backend/customValidations/SameDayValidator.java"
  "backend/src/main/java/com/flexora/backend/customValidations/contract/StartDateBeforeEndDate.java"
  "backend/src/main/java/com/flexora/backend/customValidations/contract/StartDateBeforeEndDateValidator.java"
  "backend/src/main/java/com/flexora/backend/entity/Contract.java"
  "backend/src/main/java/com/flexora/backend/entity/EmailTemplate.java"
  "backend/src/main/java/com/flexora/backend/entity/File.java"
  "backend/src/main/java/com/flexora/backend/entity/GoogleDriveFile.java"
  "backend/src/main/java/com/flexora/backend/entity/Lead.java"
  "backend/src/main/java/com/flexora/backend/entity/LeadAction.java"
  "backend/src/main/java/com/flexora/backend/entity/settings/ContractEmailSettings.java"
  "backend/src/main/java/com/flexora/backend/entity/settings/EmailSettings.java"
  "backend/src/main/java/com/flexora/backend/entity/settings/LeadEmailSettings.java"
  "backend/src/main/java/com/flexora/backend/entity/settings/TicketEmailSettings.java"
  "backend/src/main/java/com/flexora/backend/repository/ContractRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/EmailTemplateRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/FileRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/GoogleDriveFileRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/LeadActionRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/LeadRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/settings/ContractEmailSettingsRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/settings/LeadEmailSettingsRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/settings/TicketEmailSettingsRepository.java"
  "backend/src/main/java/com/flexora/backend/service/acess/GoogleAccessService.java"
  "backend/src/main/java/com/flexora/backend/service/acess/GoogleAccessServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/contract/ContractService.java"
  "backend/src/main/java/com/flexora/backend/service/contract/ContractServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/customer/CustomerLoginInfoService.java"
  "backend/src/main/java/com/flexora/backend/service/customer/CustomerLoginInfoServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/drive/GoogleDriveFileService.java"
  "backend/src/main/java/com/flexora/backend/service/drive/GoogleDriveFileServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/email/EmailTemplateService.java"
  "backend/src/main/java/com/flexora/backend/service/email/EmailTemplateServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/file/FileService.java"
  "backend/src/main/java/com/flexora/backend/service/file/FileServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/lead/LeadService.java"
  "backend/src/main/java/com/flexora/backend/service/lead/LeadServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/settings/ContractEmailSettingsService.java"
  "backend/src/main/java/com/flexora/backend/service/settings/LeadEmailSettingsService.java"
  "backend/src/main/java/com/flexora/backend/service/settings/TicketEmailSettingsService.java"
  "backend/src/main/java/com/flexora/backend/service/ticket/TicketService.java"
  "backend/src/main/java/com/flexora/backend/service/ticket/TicketServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/user/OAuthUserService.java"
  "backend/src/main/java/com/flexora/backend/service/user/OAuthUserServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/util/AuthenticationUtils.java"
  "backend/src/main/java/com/flexora/backend/util/AuthorizationUtil.java"
  "backend/src/main/java/com/flexora/backend/util/DatabaseUtil.java"
  "backend/src/main/java/com/flexora/backend/util/EmailTokenUtils.java"
  "backend/src/main/java/com/flexora/backend/util/FileUtil.java"
  "backend/src/main/java/com/flexora/backend/util/JsonUtil.java"
  "backend/src/main/java/com/flexora/backend/util/SessionUtils.java"
  "backend/src/main/java/com/flexora/backend/util/StringUtils.java"
)

# A second, parallel user/role/login system that came with the copied CRM:
# entity.User, entity.Role, CustomerLoginInfo, OAuthUser and the repositories
# and validators around them. This project authenticates through AppUser and
# SecurityConfig and never touches any of it.
#
# Only reachable once the backend stage is gone: until then the dead code
# above still imports into it. Run it second.
AUTH=(
  "backend/src/main/java/com/flexora/backend/customValidations/customer/UniqueEmail.java"
  "backend/src/main/java/com/flexora/backend/customValidations/customer/UniqueEmailValidator.java"
  "backend/src/main/java/com/flexora/backend/customValidations/user/UniqueEmail.java"
  "backend/src/main/java/com/flexora/backend/customValidations/user/UniqueEmailValidator.java"
  "backend/src/main/java/com/flexora/backend/customValidations/user/UniqueUsername.java"
  "backend/src/main/java/com/flexora/backend/customValidations/user/UniqueUsernameValidator.java"
  "backend/src/main/java/com/flexora/backend/entity/Customer.java"
  "backend/src/main/java/com/flexora/backend/entity/CustomerLoginInfo.java"
  "backend/src/main/java/com/flexora/backend/entity/OAuthUser.java"
  "backend/src/main/java/com/flexora/backend/entity/Role.java"
  "backend/src/main/java/com/flexora/backend/entity/Ticket.java"
  "backend/src/main/java/com/flexora/backend/entity/User.java"
  "backend/src/main/java/com/flexora/backend/entity/UserProfile.java"
  "backend/src/main/java/com/flexora/backend/repository/CustomerLoginInfoRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/CustomerRepositoryGoogleService.java"
  "backend/src/main/java/com/flexora/backend/repository/OAuthUserRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/RoleRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/TicketRepository.java"
  "backend/src/main/java/com/flexora/backend/repository/UserRepository.java"
  "backend/src/main/java/com/flexora/backend/service/customer/CustomerService.java"
  "backend/src/main/java/com/flexora/backend/service/customer/CustomerServiceImpl.java"
  "backend/src/main/java/com/flexora/backend/service/user/UserService.java"
  "backend/src/main/java/com/flexora/backend/service/user/UserServiceImpl.java"
)

# SimpleCRM's customer and interaction-log screens. No route reaches them and
# resources.js never calls their endpoints.
FRONTEND=(
  "frontend/src/components/ActionsHeader.js"
  "frontend/src/components/AnswerModal.js"
  "frontend/src/components/CreateLogModal.js"
  "frontend/src/components/CustomerView.js"
  "frontend/src/components/DeleteInteractionLogModal.js"
  "frontend/src/components/Detail.js"
  "frontend/src/components/EditCustomerModal.js"
  "frontend/src/components/Master.js"
  "frontend/src/components/ViewLogModal.js"
  "frontend/src/hooks/useCustomerApi.js"
)

# --- helpers -----------------------------------------------------------------

stage_files() {
  case "$1" in
    backend)    printf '%s\n' "${GOOGLE[@]}" "${LEGACY[@]}" ;;
    legacy-auth) printf '%s\n' "${AUTH[@]}" ;;
    frontend)   printf '%s\n' "${FRONTEND[@]}" ;;
    all)        printf '%s\n' "${GOOGLE[@]}" "${LEGACY[@]}" "${AUTH[@]}" "${FRONTEND[@]}" ;;
  esac
}

# Guards against a list that has gone stale: if something still standing
# imports a class on the way out, the deletion would not compile.
check_references() {
  local files offenders=0
  files=("$@")
  for f in "${files[@]}"; do
    [[ "$f" == *.java ]] || continue
    local fqcn="${f#backend/src/main/java/}"
    fqcn="${fqcn%.java}"
    fqcn="${fqcn//\//.}"
    local simple="${fqcn##*.}"
    local dir
    dir="$(dirname "$f")"

    # Explicit imports from anywhere.
    local hits
    hits=$(grep -rl --include='*.java' -E "^import +(static +)?${fqcn} *;" backend/src/main/java 2>/dev/null || true)
    while IFS= read -r hit; do
      [[ -z "$hit" ]] && continue
      printf '%s\n' "${files[@]}" | grep -qxF "$hit" && continue
      echo "  STILL USED: $hit imports $fqcn"
      offenders=$((offenders + 1))
    done <<< "$hits"

    # Same-package use needs no import, so the grep above cannot see it. This
    # is how three @Constraint(validatedBy = ...) annotations slipped through
    # once: the annotation and its validator sat side by side.
    local sibling
    for sibling in "$dir"/*.java; do
      [[ -e "$sibling" ]] || continue
      [[ "$sibling" == "$f" ]] && continue
      printf '%s\n' "${files[@]}" | grep -qxF "$sibling" && continue
      if grep -qE "\\b${simple}\\b" "$sibling"; then
        echo "  STILL USED: $sibling refers to $simple in the same package"
        offenders=$((offenders + 1))
      fi
    done
  done
  return $offenders
}

verify() {
  local stage="$1"
  $VERIFY || { echo "skipping verification (--no-verify)"; return 0; }

  if [[ "$stage" == "frontend" ]]; then
    echo "building the frontend..."
    ( cd frontend && CI=true npx react-scripts build >/tmp/prune-frontend.log 2>&1 ) \
      && echo "  frontend builds" \
      || { echo "  FRONTEND BUILD FAILED - see /tmp/prune-frontend.log"; return 1; }
    return 0
  fi

  echo "compiling the backend..."
  local mvn="mvn"
  [[ -x "./mvnw" && -f ".mvn/wrapper/maven-wrapper.properties" ]] && mvn="./mvnw"
  $mvn -pl backend -q clean compile >/tmp/prune-backend.log 2>&1 \
    && echo "  backend compiles" \
    || { echo "  BACKEND COMPILE FAILED - see /tmp/prune-backend.log"; return 1; }

  if [[ "$stage" == "all" ]]; then
    echo "building the frontend..."
    ( cd frontend && CI=true npx react-scripts build >/tmp/prune-frontend.log 2>&1 ) \
      && echo "  frontend builds" \
      || { echo "  FRONTEND BUILD FAILED - see /tmp/prune-frontend.log"; return 1; }
  fi
}

# --- run ---------------------------------------------------------------------

# Read without mapfile: macOS ships bash 3.2, where that builtin does not exist.
FILES=()
while IFS= read -r line; do
  [[ -n "$line" ]] && FILES+=("$line")
done < <(stage_files "$STAGE")

present=()
missing=0
for f in "${FILES[@]:-}"; do
  [[ -z "$f" ]] && continue
  if [[ -e "$f" ]]; then present+=("$f"); else missing=$((missing + 1)); fi
done

echo "stage: $STAGE"
echo "listed: ${#FILES[@]}   present: ${#present[@]}   already gone: $missing"
echo

if [[ ${#present[@]} -eq 0 ]]; then
  echo "nothing to do."
  exit 0
fi

echo "checking that nothing still standing uses these..."
if ! check_references "${present[@]}"; then
  echo
  echo "Refusing to delete: the list is out of date for this working tree."
  exit 1
fi
echo "  clear"
echo

if ! $APPLY; then
  printf '%s\n' "${present[@]}"
  echo
  echo "Dry run. Re-run with --apply to remove these ${#present[@]} files."
  exit 0
fi

IN_GIT=false
BRANCH=""
START_BRANCH=""

if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  IN_GIT=true
  if ! git diff --quiet || ! git diff --cached --quiet; then
    echo "Working tree has uncommitted changes. Commit or stash them first," >&2
    echo "so that this stage can be undone on its own." >&2
    exit 1
  fi
  BRANCH="$(git rev-parse --abbrev-ref HEAD)"
  # Each stage commits itself, so running them one after another does not trip
  # the clean-tree check above. All stages share one branch.
  if [[ "$BRANCH" != prune/* ]]; then
    START_BRANCH="$BRANCH"
    BRANCH="prune/dead-code-$(date +%Y%m%d-%H%M%S)"
    git switch -c "$BRANCH" >/dev/null
    echo "branched off $START_BRANCH onto $BRANCH"
  else
    echo "continuing on $BRANCH"
  fi
else
  echo "NOTE: not a git repository - there is no undo. Ctrl-C now if that matters."
  sleep 5
fi

rm -f "${present[@]}"
echo "removed ${#present[@]} files"

# Clean up directories the deletion emptied.
find backend/src/main/java frontend/src -type d -empty -delete 2>/dev/null || true

echo
if verify "$STAGE"; then
  if $IN_GIT; then
    git add -A
    git commit -qm "prune: remove unreachable $STAGE code (${#present[@]} files)"
    echo
    echo "Stage '$STAGE' is done, still builds, and is committed on $BRANCH."
    echo "Inspect with: git show --stat HEAD"
    echo "Undo this stage: git reset --hard HEAD~1"
    if [[ -n "$START_BRANCH" ]]; then
      echo "Undo everything: git switch $START_BRANCH && git branch -D $BRANCH"
    else
      echo "Undo everything: switch back to the branch you started from, then"
      echo "                 git branch -D $BRANCH"
    fi
  else
    echo
    echo "Stage '$STAGE' is done and still builds."
  fi
else
  echo
  if $IN_GIT; then
    echo "Nothing was committed. Undo with: git checkout ."
  fi
  exit 1
fi

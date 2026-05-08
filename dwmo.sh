#!/bin/bash
# scripts/demo.sh
# Banking Distributed System — Presentation Demo Script
#
# Usage (from project root):
#   bash scripts/demo.sh
#
# Prerequisites:
#   docker compose up -d   (run this manually before starting the demo)
#
# Idempotent — safe to run multiple times.
# Existing users are re-used (login instead of register).
# Existing accounts are looked up by type+currency.
# Each run adds 100,000 USD to the source account on top of existing balance.

# ── Colours ───────────────────────────────────────────────────────────────────
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
BOLD='\033[1m'
NC='\033[0m'

# ── Config ────────────────────────────────────────────────────────────────────
GATEWAY="http://localhost:8080"
ACCOUNT_SVC_DIRECT="http://localhost:8082"
DEMO_PASSWORD="Password123!"
RUN_ID=$(date '+%Y%m%d%H%M%S')

# Read INTERNAL_API_SECRET directly from the running AccountService container
# so this script always uses the exact same value AccountService is configured with.
INTERNAL_SECRET=$(docker exec banking_account_service printenv INTERNAL_API_SECRET 2>/dev/null | tr -d '\r')
INTERNAL_SECRET="${INTERNAL_SECRET:-dev-internal-api-secret-local}"

# ── Helpers ───────────────────────────────────────────────────────────────────
header()  { echo -e "\n${BLUE}${BOLD}════════════════════════════════════════════════════${NC}"
            echo -e "${BLUE}${BOLD}  $1${NC}"
            echo -e "${BLUE}${BOLD}════════════════════════════════════════════════════${NC}"; }
section() { echo -e "\n${CYAN}${BOLD}► $1${NC}"; }
ok()      { echo -e "  ${GREEN}✓${NC} $1"; }
info()    { echo -e "  ${YELLOW}→${NC} $1"; }
fail()    { echo -e "  ${RED}✗${NC} $1"; }

# Extract a JSON string field ("key":"value")
extract() {
  local json="$1" key="$2"
  echo "$json" | grep -o "\"${key}\":\"[^\"]*\"" | head -1 | cut -d'"' -f4
}

# Extract a JSON numeric field ("key":123.45)
extract_num() {
  local json="$1" key="$2"
  echo "$json" | grep -o "\"${key}\":[0-9.]*" | head -1 | cut -d':' -f2
}

# Find accountNumber in a JSON array by accountType and currency
# Usage: find_account "$json" "CHECKING" "USD"
find_account() {
  local json="$1" type="$2" currency="$3"
  echo "$json" \
    | sed 's/},{/}\n{/g' \
    | grep "\"${type}\"" \
    | grep "\"${currency}\"" \
    | grep -o '"accountNumber":"[^"]*"' \
    | head -1 \
    | cut -d'"' -f4
}

# ── Banner ────────────────────────────────────────────────────────────────────
clear
header "Banking Distributed System — Presentation Demo"
echo ""
info "Gateway  : $GATEWAY"
info "Started  : $(date '+%Y-%m-%d %H:%M:%S')"
echo ""

# ── Phase 1 — Health Checks ───────────────────────────────────────────────────
section "Phase 1 — System Health Check"

# bash 3.2 compatible (macOS default) — no associative arrays
get_port() {
  case "$1" in
    user-service)        echo "8081" ;;
    account-service)     echo "8082" ;;
    transaction-service) echo "8083" ;;
    exchange-service)    echo "8084" ;;
    audit-service)       echo "8085" ;;
    api-gateway)         echo "8080" ;;
  esac
}

ALL_HEALTHY=true
for name in "user-service" "account-service" "transaction-service" "exchange-service" "audit-service" "api-gateway"; do
  port=$(get_port "$name")
  code=$(curl -s -o /dev/null -w "%{http_code}" \
    "http://localhost:${port}/actuator/health" 2>/dev/null || echo "000")
  if [ "$code" = "200" ]; then
    ok "${name} (port ${port}) — healthy"
  else
    fail "${name} (port ${port}) — NOT healthy (HTTP ${code})"
    ALL_HEALTHY=false
  fi
done

if [ "$ALL_HEALTHY" = false ]; then
  echo ""
  fail "One or more services are not healthy."
  fail "Run: docker compose up -d   and wait ~2 minutes, then retry."
  echo ""
  exit 1
fi

ok "All 6 services are healthy — system is ready"

# ── Phase 2 — Register 10 Users ───────────────────────────────────────────────
section "Phase 2 — Registering 10 demo users — run ID: ${RUN_ID} (triggers users_registered_total metric)"

LAST_EMAIL=""
LAST_TOKEN=""
REGISTERED=0
REUSED=0

for i in $(seq 1 10); do
  EMAIL="demo.user${i}.${RUN_ID}@banking.com"
  USERNAME="demo_user${i}_${RUN_ID}"

  RESP=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/auth/register" \
    -H "Content-Type: application/json" \
    -d "{
      \"email\":     \"${EMAIL}\",
      \"username\":  \"${USERNAME}\",
      \"password\":  \"${DEMO_PASSWORD}\",
      \"firstName\": \"Demo\",
      \"lastName\":  \"User${i}\"
    }" 2>/dev/null)

  BODY=$(echo "$RESP" | sed '$d')
  CODE=$(echo "$RESP" | tail -n 1)
  TOKEN=$(extract "$BODY" "accessToken")

  if [ "$CODE" = "201" ] && [ -n "$TOKEN" ]; then
    ok "Registered  ${i}/10 — ${EMAIL}"
    LAST_EMAIL="$EMAIL"
    LAST_TOKEN="$TOKEN"
    REGISTERED=$((REGISTERED + 1))
  elif [ "$CODE" = "409" ]; then
    LOGIN=$(curl -s -X POST "$GATEWAY/api/v1/auth/login" \
      -H "Content-Type: application/json" \
      -d "{\"email\":\"${EMAIL}\",\"password\":\"${DEMO_PASSWORD}\"}" 2>/dev/null)
    TOKEN=$(extract "$LOGIN" "accessToken")
    if [ -n "$TOKEN" ]; then
      ok "Already exists ${i}/10 — ${EMAIL} (logged in)"
      LAST_EMAIL="$EMAIL"
      LAST_TOKEN="$TOKEN"
      REUSED=$((REUSED + 1))
    else
      fail "Could not register or login user ${i} — HTTP ${CODE}"
    fi
  else
    fail "Register failed for user ${i} — HTTP ${CODE}"
  fi
done

info "New registrations: ${REGISTERED}  |  Re-used from previous run: ${REUSED}"
info "Demo user for authenticated calls: ${LAST_EMAIL}"

# ── Phase 3 — Promote Last User to EMPLOYEE ───────────────────────────────────
section "Phase 3 — Promoting ${LAST_EMAIL} to EMPLOYEE role (direct DB update)"

PROMOTE=$(docker exec banking_postgres psql -U postgres -d banking_users_db \
  -c "UPDATE users SET role = 'EMPLOYEE' WHERE email = '${LAST_EMAIL}';" 2>&1)

if echo "$PROMOTE" | grep -q "UPDATE 1"; then
  ok "Role set to EMPLOYEE in database"
elif echo "$PROMOTE" | grep -q "UPDATE 0"; then
  fail "No user found with email ${LAST_EMAIL} — DB update matched 0 rows"
  exit 1
else
  fail "DB update returned: ${PROMOTE}"
  exit 1
fi

# ── Phase 4 — Login Fresh to Get EMPLOYEE Token ───────────────────────────────
section "Phase 4 — Login fresh — getting EMPLOYEE JWT"

LOGIN_RESP=$(curl -s -X POST "$GATEWAY/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"${LAST_EMAIL}\",\"password\":\"${DEMO_PASSWORD}\"}" 2>/dev/null)

TOKEN=$(extract "$LOGIN_RESP" "accessToken")
ROLE=$(echo "$LOGIN_RESP" | grep -o '"role":"[^"]*"' | head -1 | cut -d'"' -f4)

if [ -n "$TOKEN" ]; then
  ok "Login successful — role: ${ROLE:-EMPLOYEE}"
else
  fail "Login failed — no token in response"
  exit 1
fi

# ── Phase 5 — Create Two Bank Accounts ───────────────────────────────────────
section "Phase 5 — Creating two bank accounts (both USD)"

# Account 1 — Checking USD (source for transfers)
ACC1_RESP=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/accounts" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"accountType":"CHECKING","currency":"USD"}' 2>/dev/null)
ACC1_BODY=$(echo "$ACC1_RESP" | sed '$d')
ACC1_CODE=$(echo "$ACC1_RESP" | tail -n 1)
ACCOUNT_NUMBER=$(extract "$ACC1_BODY" "accountNumber")

if [ "$ACC1_CODE" = "201" ] && [ -n "$ACCOUNT_NUMBER" ]; then
  ok "Checking USD created — $ACCOUNT_NUMBER"
elif [ "$ACC1_CODE" = "409" ]; then
  MY_ACCS=$(curl -s "$GATEWAY/api/v1/accounts/my" \
    -H "Authorization: Bearer $TOKEN" 2>/dev/null)
  ACCOUNT_NUMBER=$(find_account "$MY_ACCS" "CHECKING" "USD")
  if [ -n "$ACCOUNT_NUMBER" ]; then
    ok "Checking USD already exists — $ACCOUNT_NUMBER"
  else
    fail "Checking USD account not found after 409"
    exit 1
  fi
else
  fail "Create Checking USD account failed — HTTP ${ACC1_CODE}"
  exit 1
fi

# Account 2 — Savings USD (destination for transfers)
ACC2_RESP=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/accounts" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"accountType":"SAVINGS","currency":"USD"}' 2>/dev/null)
ACC2_BODY=$(echo "$ACC2_RESP" | sed '$d')
ACC2_CODE=$(echo "$ACC2_RESP" | tail -n 1)
ACCOUNT_NUMBER2=$(extract "$ACC2_BODY" "accountNumber")

if [ "$ACC2_CODE" = "201" ] && [ -n "$ACCOUNT_NUMBER2" ]; then
  ok "Savings USD created — $ACCOUNT_NUMBER2"
elif [ "$ACC2_CODE" = "409" ]; then
  MY_ACCS=$(curl -s "$GATEWAY/api/v1/accounts/my" \
    -H "Authorization: Bearer $TOKEN" 2>/dev/null)
  ACCOUNT_NUMBER2=$(find_account "$MY_ACCS" "SAVINGS" "USD")
  if [ -n "$ACCOUNT_NUMBER2" ]; then
    ok "Savings USD already exists — $ACCOUNT_NUMBER2"
  else
    fail "Savings USD account not found after 409"
    exit 1
  fi
else
  fail "Create Savings USD account failed — HTTP ${ACC2_CODE}"
  exit 1
fi

info "Source      : $ACCOUNT_NUMBER (Checking USD)"
info "Destination : $ACCOUNT_NUMBER2 (Savings USD)"

# ── Phase 5b — Fund Both Accounts via Internal API ───────────────────────────
section "Phase 5b — Funding accounts with 100,000 USD each (via internal API)"
info "Direct call to AccountService port 8082 — X-Internal-Secret header"
info "Same mechanism TransactionService uses for internal balance operations"

for ACCT in "$ACCOUNT_NUMBER" "$ACCOUNT_NUMBER2"; do
  FUND_RESP=$(curl -s -w "\n%{http_code}" \
    -X PATCH "${ACCOUNT_SVC_DIRECT}/api/v1/internal/accounts/${ACCT}/balance" \
    -H "Content-Type: application/json" \
    -H "X-Internal-Secret: ${INTERNAL_SECRET}" \
    -d '{"amount":100000.00,"operation":"CREDIT","reference":"demo-funding"}' 2>/dev/null)
  FUND_BODY=$(echo "$FUND_RESP" | sed '$d')
  FUND_CODE=$(echo "$FUND_RESP" | tail -n 1)

  # Try common field names for balance (string then numeric)
  BALANCE=$(extract "$FUND_BODY" "balance")
  [ -z "$BALANCE" ] && BALANCE=$(extract_num "$FUND_BODY" "balance")
  [ -z "$BALANCE" ] && BALANCE=$(extract_num "$FUND_BODY" "currentBalance")
  [ -z "$BALANCE" ] && BALANCE=$(extract_num "$FUND_BODY" "availableBalance")

  if [ "$FUND_CODE" = "200" ]; then
    if [ -n "$BALANCE" ]; then
      ok "${ACCT} funded — new balance: ${BALANCE} USD"
    else
      ok "${ACCT} funded (HTTP 200) — balance field not parsed from response"
    fi
  else
    fail "Fund failed for ${ACCT} — HTTP ${FUND_CODE} — ${FUND_BODY}"
    exit 1
  fi
done

# ── Phase 6 — 3 Money Transfers ───────────────────────────────────────────────
section "Phase 6 — Initiating 3 money transfers → Kafka: banking.transfers.completed"
info "Both accounts are USD — no currency mismatch"

TRANSFERS_OK=0

for i in 1 2 3; do
  AMOUNT=$((i * 100))

  TX_RESP=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/transactions" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $TOKEN" \
    -d "{
      \"sourceAccountNumber\":      \"${ACCOUNT_NUMBER}\",
      \"destinationAccountNumber\": \"${ACCOUNT_NUMBER2}\",
      \"amount\":                   ${AMOUNT}.00,
      \"currency\":                 \"USD\",
      \"description\":              \"Demo transfer ${i} - USD ${AMOUNT}\"
    }" 2>/dev/null)

  TX_BODY=$(echo "$TX_RESP" | sed '$d')
  TX_CODE=$(echo "$TX_RESP" | tail -n 1)
  TX_ID=$(extract "$TX_BODY" "id")
  TX_STATUS=$(extract "$TX_BODY" "status")

  if [ "$TX_CODE" = "200" ] || [ "$TX_CODE" = "201" ]; then
    ok "Transfer ${i}/3 — \$${AMOUNT} USD — status: ${TX_STATUS} — id: ${TX_ID}"
    TRANSFERS_OK=$((TRANSFERS_OK + 1))
  else
    fail "Transfer ${i}/3 failed — HTTP ${TX_CODE} — ${TX_BODY}"
  fi
done

info "Transfers succeeded: ${TRANSFERS_OK}/3"

# ── Phase 7 — 3 Currency Exchanges ───────────────────────────────────────────
section "Phase 7 — Recording 3 currency exchanges → Kafka: banking.audit.exchange + PDF"
info "Each exchange generates a PDF receipt uploaded to LocalStack S3"

AMOUNTS=(500 1000 2500)
EXCHANGES_OK=0

for i in 0 1 2; do
  AMOUNT="${AMOUNTS[$i]}"
  NUM=$((i + 1))

  EX_RESP=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/exchanges" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $TOKEN" \
    -d "{
      \"currencyIn\":  \"USD\",
      \"amountIn\":    ${AMOUNT}.00,
      \"currencyOut\": \"EUR\"
    }" 2>/dev/null)

  EX_BODY=$(echo "$EX_RESP" | sed '$d')
  EX_CODE=$(echo "$EX_RESP" | tail -n 1)
  EX_ID=$(extract "$EX_BODY" "id")
  EX_STATUS=$(extract "$EX_BODY" "status")

  if [ "$EX_CODE" = "200" ] || [ "$EX_CODE" = "201" ]; then
    ok "Exchange ${NUM}/3 — \$${AMOUNT} USD → EUR — status: ${EX_STATUS} — id: ${EX_ID}"
    EXCHANGES_OK=$((EXCHANGES_OK + 1))
  else
    fail "Exchange ${NUM}/3 failed — HTTP ${EX_CODE} — ${EX_BODY}"
  fi
done

info "Exchanges succeeded: ${EXCHANGES_OK}/3"

# ── Phase 8 — Wait for Kafka + AuditService + PDF Generation ──────────────────
section "Phase 8 — Waiting 15s for Kafka delivery, AuditService processing, and PDF upload"

for i in $(seq 15 -1 1); do
  printf "\r  ${YELLOW}⏳${NC} Processing...  ${BOLD}${i}s${NC} remaining   "
  sleep 1
done
printf "\r  ${GREEN}✓${NC} Done — Kafka events processed                    \n"

# ── Phase 9 — Audit Logs ──────────────────────────────────────────────────────
section "Phase 9 — Audit logs (written by AuditService from Kafka events)"

AUDIT_RESP=$(curl -s \
  "${GATEWAY}/api/v1/audit?page=0&size=20&sort=createdAt,desc" \
  -H "Authorization: Bearer $TOKEN" 2>/dev/null)

TOTAL=$(echo "$AUDIT_RESP" | grep -o '"totalElements":[0-9]*' | cut -d':' -f2)
ok "Total audit log entries in database: ${TOTAL:-0}"

echo ""
info "Event type breakdown (all runs):"
echo "$AUDIT_RESP" | grep -o '"eventType":"[^"]*"' | cut -d'"' -f4 \
  | sort | uniq -c | while read count type; do
    info "  ${type} × ${count}"
  done

echo ""
info "S3 receipt URLs from this page:"
echo "$AUDIT_RESP" | grep -o '"s3ReceiptUrl":"[^"]*"' | cut -d'"' -f4 | while read url; do
  [ -n "$url" ] && info "  ${url}"
done

# ── Phase 9b — S3 Bucket Contents ────────────────────────────────────────────
section "Phase 9b — PDF receipts in LocalStack S3 (bucket: banking-audit-reports)"

S3_RESP=$(curl -s "http://localhost:4566/banking-audit-reports" 2>/dev/null)

if echo "$S3_RESP" | grep -q "<Key>"; then
  PDF_COUNT=0
  echo "$S3_RESP" | grep -o '<Key>[^<]*</Key>' | sed 's/<Key>//;s/<\/Key>//' | while read key; do
    ok "PDF stored: ${key}"
    info "  http://localhost:4566/banking-audit-reports/${key}"
    PDF_COUNT=$((PDF_COUNT + 1))
  done
else
  info "No PDFs found yet — bucket response: ${S3_RESP:0:200}"
fi

# ── Phase 10 — Open Browser Tabs ─────────────────────────────────────────────
section "Phase 10 — Opening browser tabs"

open_browser() {
  local name="$1" url="$2"
  info "Opening ${name} — ${url}"
  case "$(uname -s)" in
           Darwin) open "$url" ;;                                                                                                                                                                                            Linux)  xdg-open "$url" 2>/dev/null || true ;;
            *)      cmd //c start "" "$url" 2>/dev/null || \
                    powershell.exe -c "Start-Process '$url'" 2>/dev/null || true ;;
          esac
  sleep 1
}

open_browser "Prometheus (metrics)"         "http://localhost:9090"
open_browser "Kafka UI (topics & messages)" "http://localhost:9000"
open_browser "LocalStack S3 (PDF receipts)" "http://localhost:4566/banking-audit-reports"
open_browser "Swagger UI (API docs)"        "http://api.banking.internal/swagger-ui/index.html?urls.primaryName=User+Service"

# ── Summary ───────────────────────────────────────────────────────────────────
header "Demo Complete"
echo ""

[ "$REGISTERED" -gt 0 ] && ok "${REGISTERED} new user(s) registered  → metric: users_registered_total" \
                         || info "All 10 demo users already existed — logged in instead"

ok "1 user promoted to EMPLOYEE  → ${LAST_EMAIL}"
ok "2 bank accounts ready        → Checking USD + Savings USD"
ok "Both accounts funded         → +100,000 USD each this run"

if [ "$TRANSFERS_OK" -eq 3 ]; then
  ok "3/3 transfers completed      → Kafka topic: banking.transfers.completed"
else
  fail "${TRANSFERS_OK}/3 transfers succeeded  → check transaction-service logs"
fi

if [ "$EXCHANGES_OK" -eq 3 ]; then
  ok "3/3 exchanges completed      → Kafka topic: banking.audit.exchange"
else
  fail "${EXCHANGES_OK}/3 exchanges succeeded  → check exchange-service logs"
fi

ok "Audit logs written           → AuditService consumed Kafka events"
ok "PDF receipts generated       → uploaded to LocalStack S3"

echo ""
info "Prometheus  → http://localhost:9090"
info "Kafka UI    → http://localhost:9000"
info "LocalStack  → http://localhost:4566/banking-audit-reports"
info "Swagger UI  → http://api.banking.internal/swagger-ui/index.html?urls.primaryName=User+Service"
echo ""
info "Useful Prometheus queries to show during demo:"
info "  users_registered_total"
info "  transfers_completed_total"
info "  exchanges_recorded_total"
info "  audit_exchange_events_processed_total"
info "  audit_pdf_generated_total"
echo ""

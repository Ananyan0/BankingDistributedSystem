#!/bin/bash
# chmod +x scripts/smoke-test.sh
set -euo pipefail

GATEWAY="http://localhost:8080"
USER_SVC="http://localhost:8081"
ACCOUNT_SVC="http://localhost:8082"
TRANSACTION_SVC="http://localhost:8083"
EXCHANGE_SVC="http://localhost:8084"
AUDIT_SVC="http://localhost:8085"

PASS=0
FAIL=0

check() {
  local name=$1
  local url=$2
  local expected_code=${3:-200}
  local actual
  actual=$(curl -s -o /dev/null -w "%{http_code}" "$url" 2>/dev/null)
  if [ "$actual" = "$expected_code" ]; then
    echo "  ✓ PASS  $name ($actual)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ FAIL  $name (expected $expected_code, got $actual)"
    FAIL=$((FAIL + 1))
  fi
}

echo ""
echo "══════════════════════════════════════════"
echo "  BankDistributedSystem — Smoke Test"
echo "══════════════════════════════════════════"

# ── Health checks ──────────────────────────────────────────────────────────────
echo ""
echo "► Health checks"
check "user-service        /actuator/health"  "$USER_SVC/actuator/health"
check "account-service     /actuator/health"  "$ACCOUNT_SVC/actuator/health"
check "transaction-service /actuator/health"  "$TRANSACTION_SVC/actuator/health"
check "exchange-service    /actuator/health"  "$EXCHANGE_SVC/actuator/health"
check "audit-service       /actuator/health"  "$AUDIT_SVC/actuator/health"
check "api-gateway         /actuator/health"  "$GATEWAY/actuator/health"

# ── Swagger UI checks ──────────────────────────────────────────────────────────
echo ""
echo "► Swagger UI checks (dev profile required)"
check "user-service        /swagger-ui/index.html"  "$USER_SVC/swagger-ui/index.html"
check "account-service     /swagger-ui/index.html"  "$ACCOUNT_SVC/swagger-ui/index.html"
check "transaction-service /swagger-ui/index.html"  "$TRANSACTION_SVC/swagger-ui/index.html"
check "exchange-service    /swagger-ui/index.html"  "$EXCHANGE_SVC/swagger-ui/index.html"
check "audit-service       /swagger-ui/index.html"  "$AUDIT_SVC/swagger-ui/index.html"

# ── API flow via gateway ───────────────────────────────────────────────────────
echo ""
echo "► API flow via gateway"

# Step 1 — Register a test user
echo "  Registering test user..."
REGISTER_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "email":"smoketest@banking.com",
    "username":"smoketest",
    "password":"SmokeTest123!",
    "firstName":"Smoke",
    "lastName":"Test"
  }' 2>/dev/null)

REGISTER_BODY=$(echo "$REGISTER_RESPONSE" | sed '$d')
REGISTER_CODE=$(echo "$REGISTER_RESPONSE" | sed '$d')

# Фикс: добавляем || true, чтобы grep не убивал скрипт при ошибке 409
TOKEN=$(echo "$REGISTER_BODY" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4 || true)

if [ "$REGISTER_CODE" = "201" ] && [ -n "$TOKEN" ]; then
  echo "  ✓ PASS  POST /api/v1/auth/register → 201 (token received)"
  PASS=$((PASS + 1))
elif [ "$REGISTER_CODE" = "409" ]; then
  echo "  ~ INFO  POST /api/v1/auth/register → 409 (user exists, logging in...)"
  LOGIN_RESPONSE=$(curl -s -X POST "$GATEWAY/api/v1/auth/login" \
    -H "Content-Type: application/json" \
    -d '{"email":"smoketest@banking.com","password":"SmokeTest123!"}' 2>/dev/null)
  TOKEN=$(echo "$LOGIN_RESPONSE" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4 || true)
  if [ -n "$TOKEN" ]; then
    echo "  ✓ PASS  POST /api/v1/auth/login (token received)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ FAIL  POST /api/v1/auth/login (no token in response)"
    FAIL=$((FAIL + 1))
  fi
else
  echo "  ✗ FAIL  POST /api/v1/auth/register (expected 201 or 409, got $REGISTER_CODE)"
  FAIL=$((FAIL + 1))
  TOKEN=""
fi

# Step 2 — Get own profile
if [ -n "$TOKEN" ]; then
  ME_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
    -H "Authorization: Bearer $TOKEN" \
    "$GATEWAY/api/v1/users/me" 2>/dev/null)
  if [ "$ME_CODE" = "200" ]; then
    echo "  ✓ PASS  GET /api/v1/users/me with JWT ($ME_CODE)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ FAIL  GET /api/v1/users/me with JWT (got $ME_CODE)"
    FAIL=$((FAIL + 1))
  fi
fi

# Step 3 — Create an account
if [ -n "$TOKEN" ]; then
  ACCOUNT_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$GATEWAY/api/v1/accounts" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $TOKEN" \
    -d '{"accountType":"CHECKING","currency":"USD"}' 2>/dev/null)
  ACCOUNT_BODY=$(echo "$ACCOUNT_RESPONSE" | head -n -1)
  ACCOUNT_CODE=$(echo "$ACCOUNT_RESPONSE" | tail -n 1)
  ACCOUNT_NUMBER=$(echo "$ACCOUNT_BODY" | grep -o '"accountNumber":"[^"]*"' | cut -d'"' -f4 || true)

  if [ "$ACCOUNT_CODE" = "201" ] && [ -n "$ACCOUNT_NUMBER" ]; then
    echo "  ✓ PASS  POST /api/v1/accounts → 201 (accountNumber: $ACCOUNT_NUMBER)"
    PASS=$((PASS + 1))
  elif [ "$ACCOUNT_CODE" = "409" ]; then
    echo "  ~ INFO  POST /api/v1/accounts → 409 (Account already exists, skipping...)"
    PASS=$((PASS + 1)) # Считаем за успех для продолжения теста
  else
    echo "  ✗ FAIL  POST /api/v1/accounts (expected 201, got $ACCOUNT_CODE)"
    echo "          Response: $ACCOUNT_BODY"
    FAIL=$((FAIL + 1))
    ACCOUNT_NUMBER=""
  fi
fi

# Step 4 — Fetch own accounts list
if [ -n "$TOKEN" ]; then
  MY_ACCOUNTS_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
    -H "Authorization: Bearer $TOKEN" \
    "$GATEWAY/api/v1/accounts/my" 2>/dev/null)
  if [ "$MY_ACCOUNTS_CODE" = "200" ]; then
    echo "  ✓ PASS  GET /api/v1/accounts/my ($MY_ACCOUNTS_CODE)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ FAIL  GET /api/v1/accounts/my (got $MY_ACCOUNTS_CODE)"
    FAIL=$((FAIL + 1))
  fi
fi

# Step 5 — FX quote (with auth required)
if [ -n "$TOKEN" ]; then
  QUOTE_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
    -H "Authorization: Bearer $TOKEN" \
    "$GATEWAY/api/v1/exchanges/quote?from=USD&to=EUR&amount=100" 2>/dev/null)
  if [ "$QUOTE_CODE" = "200" ]; then
    echo "  ✓ PASS  GET /api/v1/exchanges/quote ($QUOTE_CODE)"
    PASS=$((PASS + 1))
  else
    echo "  ✗ FAIL  GET /api/v1/exchanges/quote (got $QUOTE_CODE)"
    FAIL=$((FAIL + 1))
  fi
fi

# Step 6 — Unauthenticated rejection
UNAUTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
  "$GATEWAY/api/v1/accounts/my" 2>/dev/null)
if [ "$UNAUTH_CODE" = "401" ]; then
  echo "  ✓ PASS  GET /api/v1/accounts/my (no token) → 401 as expected"
  PASS=$((PASS + 1))
else
  echo "  ✗ FAIL  GET /api/v1/accounts/my (no token) → expected 401, got $UNAUTH_CODE"
  FAIL=$((FAIL + 1))
fi

echo ""
echo "══════════════════════════════════════════"
printf "  Results: %s passed, %s failed\n" "$PASS" "$FAIL"
[ "$FAIL" -eq 0 ] && echo "  Status : ALL PASSED ✓" || echo "  Status : SOME FAILED ✗"
echo "══════════════════════════════════════════"
echo ""

exit "$FAIL"
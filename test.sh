#!/bin/bash
set -e

echo "=== Step 1: Compile ==="
mvn clean compile -q 2>&1
echo "✅ Compilation successful"

echo ""
echo "=== Step 2: Start App in background ==="
mvn spring-boot:run -q &
APP_PID=$!
echo "App PID: $APP_PID"

echo "Waiting 15 seconds for startup..."
sleep 15

echo ""
echo "=== Step 3: Test POST /auth/register ==="
echo "--- Request ---"
echo '{"name":"John Doe","email":"john@test.com","password":"Pass1234!"}'
echo "--- Response ---"
curl -s -w "\nHTTP_STATUS: %{http_code}\n" -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"John Doe","email":"john@test.com","password":"Pass1234!"}' 2>&1

echo ""
echo "=== Step 4: Test POST /auth/login ==="
echo "--- Response ---"
LOGIN_RESPONSE=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"john@test.com","password":"Pass1234!"}' 2>&1)
echo "$LOGIN_RESPONSE"
echo "HTTP_STATUS: $(curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"john@test.com","password":"Pass1234!"}')"

echo ""
echo "=== Step 5: Test GET /api/profile (no token - expect 401) ==="
curl -s -w "\nHTTP_STATUS: %{http_code}\n" http://localhost:8080/api/profile 2>&1

echo ""
echo "=== Stopping app ==="
kill $APP_PID 2>/dev/null || true
wait $APP_PID 2>/dev/null || true
echo "✅ Done"

#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
BACKEND_LOG="${RUNNER_TEMP:-/tmp}/lms-postgresql-smoke.log"
backend_pid=""

cleanup() {
  if [[ -n "$backend_pid" ]] && kill -0 "$backend_pid" 2>/dev/null; then
    kill "$backend_pid"
    wait "$backend_pid" 2>/dev/null || true
  fi
}
trap cleanup EXIT

start_backend() {
  java -jar target/lms-api-1.0.0.jar >"$BACKEND_LOG" 2>&1 &
  backend_pid=$!

  for _ in $(seq 1 60); do
    if health_response=$(curl --silent --show-error --fail "$BASE_URL/api/health/database" 2>/dev/null); then
      if jq -e '.database == "UP" and .jdbcCheck == true and .schemaVersion == "4"' \
        >/dev/null <<<"$health_response"; then
        echo "Database health is UP at Flyway schema version 4."
        return
      fi
    fi

    if ! kill -0 "$backend_pid" 2>/dev/null; then
      cat "$BACKEND_LOG" >&2
      echo "Spring Boot exited before becoming healthy." >&2
      return 1
    fi
    sleep 2
  done

  cat "$BACKEND_LOG" >&2
  echo "Timed out waiting for the PostgreSQL-backed API." >&2
  return 1
}

stop_backend() {
  if [[ -n "$backend_pid" ]] && kill -0 "$backend_pid" 2>/dev/null; then
    kill "$backend_pid"
    wait "$backend_pid" 2>/dev/null || true
  fi
  backend_pid=""
}

start_backend

migration_versions="$(psql --no-psqlrc -v ON_ERROR_STOP=1 -At \
  -c 'SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank;')"
if [[ "$migration_versions" != $'1\n2\n3\n4' ]]; then
  printf 'Expected successful Flyway versions 1, 2, 3, 4; found:\n%s\n' \
    "$migration_versions" >&2
  exit 1
fi
echo "Flyway successful migrations: $(paste -sd, <<<"$migration_versions")"

admin_login="$(jq -n \
  --arg email "$LMS_BOOTSTRAP_ADMIN_EMAIL" \
  --arg password "$LMS_BOOTSTRAP_ADMIN_PASSWORD" \
  '{email: $email, password: $password}')"
admin_login_response="$(curl --silent --show-error --fail-with-body \
  -H 'Content-Type: application/json' \
  -d "$admin_login" \
  "$BASE_URL/api/auth/login")"
admin_token="$(jq -er '.token' <<<"$admin_login_response")"

instructor_body="$(jq -n \
  --arg email "$LMS_CI_INSTRUCTOR_EMAIL" \
  --arg password "$LMS_CI_INSTRUCTOR_PASSWORD" \
  '{name: "CI Instructor", email: $email, password: $password, role: "INSTRUCTOR"}')"
instructor_response="$(curl --silent --show-error --fail-with-body \
  -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $admin_token" \
  -d "$instructor_body" \
  "$BASE_URL/api/users")"
jq -e '.id != null and .role == "INSTRUCTOR"' >/dev/null <<<"$instructor_response"

instructor_login="$(jq -n \
  --arg email "$LMS_CI_INSTRUCTOR_EMAIL" \
  --arg password "$LMS_CI_INSTRUCTOR_PASSWORD" \
  '{email: $email, password: $password}')"
instructor_login_response="$(curl --silent --show-error --fail-with-body \
  -H 'Content-Type: application/json' \
  -d "$instructor_login" \
  "$BASE_URL/api/auth/login")"
instructor_token="$(jq -er '.token' <<<"$instructor_login_response")"

course_title="PostgreSQL CI persistence check"
course_body="$(jq -n --arg title "$course_title" \
  '{title: $title, description: "Created by the PostgreSQL CI smoke test"}')"
course_response="$(curl --silent --show-error --fail-with-body \
  -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $instructor_token" \
  -d "$course_body" \
  "$BASE_URL/api/courses")"
course_id="$(jq -er '.id' <<<"$course_response")"
jq -e --arg title "$course_title" '.title == $title' >/dev/null <<<"$course_response"

verify_course() {
  local response
  response="$(curl --silent --show-error --fail-with-body \
    -H "Authorization: Bearer $instructor_token" \
    "$BASE_URL/api/courses/$course_id")"
  jq -e --arg title "$course_title" --argjson id "$course_id" \
    '.id == $id and .title == $title' >/dev/null <<<"$response"
}

verify_course
echo "Authenticated course creation and retrieval succeeded."

stop_backend
start_backend

instructor_login_response="$(curl --silent --show-error --fail-with-body \
  -H 'Content-Type: application/json' \
  -d "$instructor_login" \
  "$BASE_URL/api/auth/login")"
instructor_token="$(jq -er '.token' <<<"$instructor_login_response")"
verify_course
echo "Course and instructor credentials remain available after backend restart."

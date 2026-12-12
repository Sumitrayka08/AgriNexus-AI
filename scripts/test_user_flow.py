import json
import os
import sys
import urllib.error
import urllib.request

BASE_URL = os.environ.get("BASE_URL", "http://localhost:8080")


def require_env(var_name: str) -> str:
    value = os.environ.get(var_name, "").strip()
    if not value:
        print(f"ERROR: Missing required environment variable: {var_name}", file=sys.stderr)
        sys.exit(1)
    return value


def post_json(url, data, headers=None):
    req_headers = dict(headers or {})
    req_headers["Content-Type"] = "application/json"
    req = urllib.request.Request(
        url, data=json.dumps(data).encode("utf-8"), headers=req_headers, method="POST"
    )
    try:
        with urllib.request.urlopen(req) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8"))


def get_json(url, headers=None):
    req_headers = dict(headers or {})
    req = urllib.request.Request(url, headers=req_headers, method="GET")
    try:
        with urllib.request.urlopen(req) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8"))


def main():
    test_email = os.environ.get("TEST_USER_EMAIL", "frontendtest2026@gmail.com")
    test_password = require_env("TEST_USER_PASSWORD")

    print(f"--- TESTING USER FLOW FOR {test_email} ---")

    # 1. Register or Login test user
    status, resp = post_json(
        f"{BASE_URL}/api/auth/login",
        {"email": test_email, "password": test_password},
    )
    if status != 200:
        print("User not found via login, attempting registration...")
        status, resp = post_json(
            f"{BASE_URL}/api/auth/register",
            {
                "name": "Frontend Test",
                "email": test_email,
                "password": test_password,
                "role": "FARMER",
            },
        )

    assert status == 200, f"Registration/Login failed: {resp}"
    headers = {"Authorization": f"Bearer {resp['token']}"}
    print(f"[SUCCESS] User authenticated cleanly! Role: {resp['user']['role']}")

    # 2. Test GET /api/expert/queries/my
    status, data = get_json(f"{BASE_URL}/api/expert/queries/my", headers)
    items = data.get("content", []) if isinstance(data, dict) else data
    print(
        f"[TEST 1] GET /api/expert/queries/my -> Status: {status}, Count: {len(items) if isinstance(items, list) else 0}"
    )
    assert status == 200, f"Expected 200 OK, got {status}: {data}"

    # 3. Test POST /api/expert/queries
    status, data = post_json(
        f"{BASE_URL}/api/expert/queries",
        {"question": "Can I spray neem oil during crop flowering stage?"},
        headers,
    )
    print(f"[TEST 2] POST /api/expert/queries -> Status: {status}, Query ID: {data.get('id')}")
    assert status == 200, f"Expected 200 OK, got {status}: {data}"

    # 4. Verify GET /api/expert/queries/my now contains the newly created query
    status, data = get_json(f"{BASE_URL}/api/expert/queries/my", headers)
    items = data.get("content", []) if isinstance(data, dict) else data
    print(f"[TEST 3] GET /api/expert/queries/my -> Status: {status}, Count: {len(items)}")
    assert status == 200 and len(items) >= 1, f"Expected at least 1 query, got {data}"

    # 5. Verify security blocking for FARMER on expert-only endpoint
    status, _ = get_json(f"{BASE_URL}/api/expert/queries/available", headers)
    print(f"[TEST 4] GET /api/expert/queries/available (Expert-only) -> Status: {status}")
    assert status == 403, f"Expected 403 Forbidden for farmer on expert endpoint, got {status}"

    print(f"\n--- ALL TESTS PASSED SUCCESSFULLY FOR {test_email}! ---")


if __name__ == "__main__":
    main()

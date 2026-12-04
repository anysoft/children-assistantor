"""Exercise the packaged skill through its CLI against an isolated HTTP server."""
import io
import json
import os
from email import policy
from email.parser import BytesParser
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
import runpy
import subprocess
import sys
import tempfile
from threading import Thread
import unittest
from unittest.mock import patch
from urllib.parse import urlsplit


ROOT = Path(__file__).resolve().parents[3]
SCRIPT = ROOT / "skills/children-care-agent/scripts/care.py"
CATALOG = ROOT / "src/main/resources/agent-operations.tsv"
AGENT = "/api/v1/agent"
BUSINESS = AGENT + "/business"
KEY = "isolated-skill-test-key"
CHILD = "9007199254740993"
DAILY = f"PATCH {AGENT}/children/{{childId}}/daily-records/{{date}}"


def send(handler, code, body, content_type="application/json", **headers):
    raw = body if isinstance(body, bytes) else json.dumps(body).encode()
    handler.send_response(code)
    handler.send_header("Content-Type", content_type)
    for name, value in headers.items():
        handler.send_header(name, value)
    handler.end_headers()
    handler.wfile.write(raw)


class Handler(BaseHTTPRequestHandler):
    def handle_api(self):
        srv = self.server
        path = urlsplit(self.path).path
        body = self.rfile.read(int(self.headers.get("Content-Length", 0)))
        srv.requests.append((self.command, self.path, self.headers, body))
        if path == "/v3/api-docs":
            send(self, 200, srv.spec)
        elif self.headers.get("X-API-Key") != KEY or srv.revoked:
            send(self, 401, {"code": 40100, "message": "密钥无效"})
        elif path == AGENT + "/me":
            send(self, 200, {"code": 0, "data": srv.identity})
        elif path == AGENT + "/capabilities" and srv.redirect:
            send(self, 302, {}, Location=srv.redirect)
        elif path == AGENT + "/capabilities":
            send(self, 200, {"code": 0, "data": srv.caps})
        elif path.endswith("/pdf"):
            send(self, 200, b"%PDF-1.7\n", "application/pdf", **{"Content-Disposition": "attachment"})
        elif srv.denied:
            send(self, 403, {"code": 40301, "message": "当前成员权限不足"})
        else:
            send(self, 200, {"code": 0, "message": "success", "data": "ok"})

    do_GET = do_POST = do_PATCH = handle_api

    def log_message(self, *args):
        pass


class SkillTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.server = srv = HTTPServer(("127.0.0.1", 0), Handler)
        srv.identity = dict(apiKeyId="9", name="test", accountWide=False, childIds=[CHILD], scopes=["DAILY_WRITE"])
        srv.revoked = srv.denied = False
        srv.redirect = None
        srv.requests, srv.caps, srv.spec = [], [], {}
        thread = Thread(target=srv.serve_forever, kwargs={"poll_interval": 0.01}, daemon=True)
        thread.start()
        self.addCleanup(srv.server_close)
        self.addCleanup(thread.join)
        self.addCleanup(srv.shutdown)
        self.url = f"http://127.0.0.1:{srv.server_port}"
        self.env = dict(os.environ, CHILDREN_API_BASE_URL=self.url, CHILDREN_API_KEY=KEY,
                        XDG_CONFIG_HOME=tmp.name)

    def cli(self, *args, ok=True, stdin=None):
        proc = subprocess.run([sys.executable, str(SCRIPT), *map(str, args)], input=stdin,
                              capture_output=True, text=True, env=self.env, timeout=10)
        self.assertNotIn(KEY, proc.stderr + proc.stdout)
        if ok:
            self.assertEqual(proc.returncode, 0, proc.stderr)
            return json.loads(proc.stdout)
        self.assertNotEqual(proc.returncode, 0)
        return proc.stderr

    def grant(self, method, relative, account_only=False):
        scope = f"{method}:{relative}"
        path = BUSINESS + relative
        self.server.identity["scopes"].append(scope)
        self.server.caps.append(dict(method=method, path=path, code=scope, label="test", category="测试",
                                     accountOnly=account_only, effect="READ" if method == "GET" else "WRITE"))
        return method + " " + path

    def test_discovery_and_catalog_for_full_account(self):
        srv = self.server
        srv.identity["scopes"] = ["CHILD_READ", "DAILY_READ", "DAILY_WRITE", "GROWTH_READ", "GROWTH_WRITE",
                                  "TASK_READ", "TASK_WRITE", "ALERT_READ", "ALERT_WRITE", "COURSE_READ"]
        srv.identity["accountWide"] = True
        for line in CATALOG.read_text().splitlines():
            if not line or line.startswith("#"):
                continue
            _, method, path, _, _, child_var, _ = line.split("\t")
            self.grant(method, path, child_var == "-")
        result = self.cli("discover", "--all")
        self.assertEqual(result["selectedScopes"], sorted(srv.identity["scopes"]))
        self.assertEqual(result["operationCount"], len(srv.caps) + 17)
        self.assertEqual(len(result["operations"]), result["operationCount"])
        self.assertEqual(result["childIds"], [CHILD])
        self.assertEqual(len(self.cli("discover", "--category", "基础关爱接口")["operations"]), 17)
        self.assertEqual(len(self.cli("discover", "--search", "DAILY_WRITE")["operations"]), 2)

    def test_write_revocation_and_live_child_scope(self):
        args = ["call", DAILY, "--path", f"childId={CHILD}", "--path", "date=2026-12-05",
                "--query", "tag=水 & 盐", "--json-file", "-"]
        self.cli(*args, stdin='{"waterMl":800}')
        method, target, headers, data = self.server.requests[-1]
        self.assertEqual(method, "PATCH")
        self.assertEqual(target, f"{AGENT}/children/{CHILD}/daily-records/2026-12-05?tag=%E6%B0%B4+%26+%E7%9B%90")
        self.assertEqual(headers["X-API-Key"], KEY)
        self.assertEqual(json.loads(data), {"waterMl": 800})
        self.server.denied = True
        self.assertIn("403", self.cli(*args, ok=False, stdin="{}"))
        self.server.identity["childIds"] = []
        self.assertIn("儿童", self.cli(*args, ok=False))
        self.server.identity["scopes"] = []
        self.assertIn("授权", self.cli(*args, ok=False))
        self.assertEqual(sum(r[0] == "PATCH" for r in self.server.requests), 2)
        self.server.revoked = True
        self.assertIn("401", self.cli("discover", ok=False))

    def test_discovery_intersection_and_no_redirect(self):
        op = self.grant("POST", "/children/{childId}/temperatures")
        self.server.caps = []
        result = self.cli("discover", "--all")
        self.assertIn("POST:/children/{childId}/temperatures", result["selectedScopes"])
        self.assertNotIn(op, [r["operation"] for r in result["operations"]])
        self.assertIn("授权", self.cli("call", op, ok=False))
        self.server.redirect = self.url + "/unexpected"
        self.assertIn("302", self.cli("call", DAILY, ok=False))
        self.assertTrue(all(p.startswith(AGENT + "/") for _, p, _, _ in self.server.requests))

    def test_describe_granted_operation_resolves_schema_without_credentials(self):
        op = self.grant("POST", "/children/{childId}/temperatures")
        ref = "#/components/schemas/Temp"
        schema = {"type": "object", "properties": {"value": {"type": "number"}, "related": {"$ref": ref}}}
        self.server.spec = {"paths": {op.split()[1]: {"post": {"requestBody": {"content": {
            "application/json": {"schema": {"$ref": ref}}}}}}},
            "components": {"schemas": {"Temp": schema, "Irrelevant": {}}}}
        desc = self.cli("describe", op)
        self.assertEqual(desc["references"], {ref: schema})
        self.assertEqual(self.server.requests[-1][1], "/v3/api-docs")
        self.assertIsNone(self.server.requests[-1][2].get("X-API-Key"))
        self.assertIn("授权", self.cli("describe", "PUT /api/v1/auth/me/password", ok=False))
        self.assertEqual(sum(p == "/v3/api-docs" for _, p, _, _ in self.server.requests), 1)

    def test_attachment_upload_and_report_download(self):
        op = self.grant("POST", "/children/{childId}/health-attachments")
        source = self.root / "就诊.pdf"
        source.write_bytes(b"%PDF\x00\xff")
        self.cli("call", op, "--path", f"childId={CHILD}", "--query", "ownerType=MEDICAL_VISIT",
                 "--query", "ownerId=34", "--upload", f"file={source}")
        _, target, headers, body = self.server.requests[-1]
        self.assertTrue(target.endswith("health-attachments?ownerType=MEDICAL_VISIT&ownerId=34"))
        message = BytesParser(policy=policy.default).parse(
            io.BytesIO(f"Content-Type: {headers['Content-Type']}\r\n\r\n".encode() + body))
        part, = message.iter_parts()
        self.assertEqual(part.get_filename(), source.name)
        self.assertEqual(part.get_payload(decode=True), source.read_bytes())
        self.server.identity["accountWide"] = True
        export = self.grant("GET", "/reports/{id}/{format:pdf|json|html}", account_only=True)
        dest = self.root / "report.pdf"
        args = ["call", export, "--path", "id=34", "--path", "format=pdf", "--output", dest]
        self.cli(*args)
        self.assertEqual(dest.read_bytes(), b"%PDF-1.7\n")
        self.assertEqual(dest.stat().st_mode & 0o777, 0o600)
        self.assertIn("已存在", self.cli(*args, ok=False))
        self.assertIn("无效", self.cli("call", export, "--path", "id=..", "--path", "format=pdf", ok=False))

    def test_saved_connection_and_env_pairing(self):
        path = self.root / "children-care-agent/connection.json"
        path.parent.mkdir()
        path.write_text(json.dumps({"baseUrl": self.url, "apiKey": KEY}))
        path.chmod(0o600)
        del self.env["CHILDREN_API_KEY"]
        self.assertIn("同时配置", self.cli("discover", ok=False))
        del self.env["CHILDREN_API_BASE_URL"]
        self.assertEqual(self.cli("discover")["name"], "test")
        path.chmod(0o644)
        self.assertIn("600", self.cli("discover", ok=False))
        self.env.update(CHILDREN_API_BASE_URL="http://care.example.org", CHILDREN_API_KEY=KEY)
        self.assertIn("HTTPS", self.cli("discover", ok=False))

    def test_configure_verifies_before_replacing_connection(self):
        configure = runpy.run_path(str(SCRIPT))["configure"]
        with patch.dict(os.environ, {"XDG_CONFIG_HOME": str(self.root)}), \
                patch("sys.stdin.isatty", return_value=True), patch("builtins.input", return_value=self.url), \
                patch.dict(configure.__globals__, {"getpass": lambda _: KEY}):
            result = configure()
            path = Path(result["config"])
            self.assertEqual(result["selectedScopeCount"], 1)
            self.assertEqual(path.stat().st_mode & 0o777, 0o600)
            saved = path.read_bytes()
            self.server.revoked = True
            with self.assertRaisesRegex(configure.__globals__["CareError"], "401"):
                configure()
            self.assertEqual(path.read_bytes(), saved)
        self.server.revoked = False
        self.env.pop("CHILDREN_API_KEY")
        self.env.pop("CHILDREN_API_BASE_URL")
        self.assertEqual(self.cli("discover")["name"], "test")


if __name__ == "__main__":
    unittest.main()

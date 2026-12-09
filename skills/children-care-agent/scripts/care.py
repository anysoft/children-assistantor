#!/usr/bin/env python3
"""Discover and call operations delegated by a children-assistantor API key."""

import argparse
from collections import Counter
from getpass import getpass
from http.client import HTTPException
import ipaddress
import json
import mimetypes
import os
from pathlib import Path
import re
import secrets
import sys
import tempfile
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode, urlsplit
from urllib.request import HTTPRedirectHandler, ProxyHandler, Request, build_opener


AGENT = "/api/v1/agent"
BUSINESS = AGENT + "/business"
SPEC = "/v3/api-docs"
VARIABLE = re.compile(r"\{(\w+)(?::([a-zA-Z0-9_-]+(?:\|[a-zA-Z0-9_-]+)*))?\}")
METHODS = {"GET", "POST", "PUT", "PATCH", "DELETE"}
# The original ten grants expose multiple routes per scope. Extended routes come
# exclusively from the deployment's capability list.
BASIC = {
    "CHILD_READ": [
        ("GET", "/children", "列出儿童"),
        ("GET", "/children/{childId}", "读取儿童档案"),
    ],
    "DAILY_READ": [
        ("GET", "/children/{childId}/daily-records", "分页读取每日记录"),
        ("GET", "/children/{childId}/daily-records/today", "读取今日记录"),
        ("GET", "/children/{childId}/daily-records/{date}", "读取指定日期记录"),
    ],
    "DAILY_WRITE": [
        ("PUT", "/children/{childId}/daily-records/{date}", "保存每日记录"),
        ("PATCH", "/children/{childId}/daily-records/{date}", "更新每日记录字段"),
    ],
    "GROWTH_READ": [("GET", "/children/{childId}/growth-records", "查询成长测量")],
    "GROWTH_WRITE": [("POST", "/children/{childId}/growth-records", "新增成长测量")],
    "TASK_READ": [("GET", "/children/{childId}/daily-tasks", "查询每日任务")],
    "TASK_WRITE": [("PATCH", "/children/{childId}/daily-tasks/{taskId}", "更新每日任务")],
    "ALERT_READ": [("GET", "/children/{childId}/alerts", "查询告警")],
    "ALERT_WRITE": [("POST", "/children/{childId}/alerts/{alertId}/ack", "确认告警")],
    "COURSE_READ": [
        ("GET", "/children/{childId}/courses", "查询课程"),
        ("GET", "/children/{childId}/course-schedules", "查询课程表"),
        ("GET", "/children/{childId}/course-schedules/today", "查询今日课表"),
        ("GET", "/children/{childId}/course-schedules/week", "查询每周课表"),
    ],
}


class CareError(Exception):
    pass


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def config_file():
    root = os.environ.get("XDG_CONFIG_HOME") or Path.home() / ".config"
    return Path(root) / "children-care-agent" / "connection.json"


def connection():
    base, key = os.environ.get("CHILDREN_API_BASE_URL"), os.environ.get("CHILDREN_API_KEY")
    if base is not None or key is not None:
        if not base or not key:
            raise CareError("请同时配置 CHILDREN_API_BASE_URL 和 CHILDREN_API_KEY。")
        return Client(base, key)
    path = config_file()
    if not path.is_file():
        raise CareError("请先在本地终端运行 configure，或配置两个连接环境变量。")
    if os.name == "posix" and path.stat().st_mode & 0o077:
        raise CareError(f"请先将连接文件权限设为 600：{path}")
    with path.open(encoding="utf-8") as src:
        config = json.load(src)
    if not isinstance(config, dict):
        raise CareError("连接文件格式错误，请重新运行 configure。")
    return Client(config.get("baseUrl"), config.get("apiKey"))


class Client:
    def __init__(self, base, key):
        if not isinstance(base, str) or not isinstance(key, str) or not re.fullmatch(r"[!-~]+", key):
            raise CareError("请配置系统地址和有效的 API Key。")
        url = urlsplit(base.strip().rstrip("/"))
        if (not url.hostname or url.username is not None or url.password is not None
                or url.path or url.query or url.fragment or "\\" in url.netloc):
            raise CareError("系统地址应仅包含协议、主机和可选端口。")
        host = url.hostname
        try:
            loopback = ipaddress.ip_address(host).is_loopback
        except ValueError:
            loopback = host == "localhost"
        if url.scheme != "https" and not (url.scheme == "http" and loopback):
            raise CareError("远程系统请使用 HTTPS，本机回环地址可用 HTTP。")
        self.base = url.geturl()
        self.key = key
        self.http = build_opener(NoRedirect(), ProxyHandler({})) if loopback else build_opener(NoRedirect())

    def request(self, method, path, body=None, content_type=None, idempotency_key=None):
        headers = {"Accept": "*/*"}
        if path.startswith(AGENT + "/"):
            headers["X-API-Key"] = self.key
        elif path != SPEC or method != "GET":
            raise CareError("只允许访问 Agent 接口及同站 OpenAPI 描述。")
        if idempotency_key:
            headers["Idempotency-Key"] = idempotency_key
        if content_type:
            headers["Content-Type"] = content_type
        req = Request(self.base + path, data=body, headers=headers, method=method)
        try:
            with self.http.open(req, timeout=45) as res:
                return res.headers, res.read()
        except HTTPError as err:
            with err:
                try:
                    message = json.loads(err.read(8192)).get("message")
                except (ValueError, AttributeError):
                    message = None
            if not isinstance(message, str):
                message = {
                    401: "密钥无效、过期或已撤销。",
                    403: "当前密钥或成员权限不足。",
                }.get(err.code, "系统拒绝请求，请检查地址与接口。")
            raise CareError(f"HTTP {err.code} · {message.replace(self.key, '[隐藏]')}") from None
        except (OSError, URLError, HTTPException):
            raise CareError("连接中断或超时。若已提交写入，请先核实执行结果。") from None

    def discover(self):
        identity = envelope(self.request("GET", AGENT + "/me")[1])
        caps = envelope(self.request("GET", AGENT + "/capabilities")[1])
        if (not isinstance(identity, dict) or not isinstance(caps, list)
                or not isinstance(identity.get("accountWide"), bool)
                or not isinstance(identity.get("childIds"), list)
                or not isinstance(identity.get("scopes"), list)
                or not all(isinstance(s, str) for s in identity["scopes"])):
            raise CareError("系统返回的授权信息格式不完整。")
        scopes = set(identity["scopes"])
        ops = {}
        for scope in sorted(scopes.intersection(BASIC)):
            for method, suffix, label in BASIC[scope]:
                op = f"{method} {AGENT}{suffix}"
                ops[op] = dict(operation=op, scope=scope, category="基础关爱接口",
                               label=label, effect="WRITE" if scope.endswith("_WRITE") else "READ",
                               accountOnly=False)
        for cap in caps:
            if not isinstance(cap, dict):
                raise CareError("系统返回的业务接口格式错误。")
            method, path, code = cap.get("method"), cap.get("path"), cap.get("code")
            if (method not in METHODS or not isinstance(path, str) or not path.startswith(BUSINESS + "/")
                    or code != method + ":" + path[len(BUSINESS):]
                    or not all(VARIABLE.fullmatch(s) or re.fullmatch(r"[a-zA-Z0-9_-]+", s)
                               for s in path.split("/")[1:])):
                raise CareError("系统返回了无效的业务接口路径。")
            if code not in scopes or (cap.get("accountOnly", True) and not identity["accountWide"]):
                continue
            op = method + " " + path
            ops[op] = dict(operation=op, scope=code, category=cap["category"],
                           label=cap["label"], effect=cap["effect"], accountOnly=cap["accountOnly"])
        info = {k: identity.get(k) for k in ("apiKeyId", "name", "accountWide", "childIds")}
        info["selectedScopes"] = sorted(scopes)
        return info, ops


def envelope(raw):
    try:
        value = json.loads(raw)
    except ValueError:
        raise CareError("预期系统返回 JSON，请检查系统地址和反向代理。") from None
    if not isinstance(value, dict) or value.get("code") != 0:
        raise CareError("系统未返回成功的 API 响应。")
    return value.get("data")


def summary(info, ops):
    result = dict(info)
    result["selectedScopeCount"] = len(result.pop("selectedScopes"))
    result["operationCount"] = len(ops)
    result["categories"] = dict(sorted(Counter(op["category"] for op in ops.values()).items()))
    return result


def configure():
    if not sys.stdin.isatty():
        raise CareError("请在个人终端交互配置，自动化环境可使用连接环境变量。")
    client = Client(input("系统地址：").strip(), getpass("API Key（输入隐藏）：").strip())
    info, ops = client.discover()
    path = config_file()
    path.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile("w", encoding="utf-8", dir=path.parent, delete=False) as tmp:
        try:
            json.dump({"baseUrl": client.base, "apiKey": client.key}, tmp)
            tmp.close()
            os.replace(tmp.name, path)
        finally:
            Path(tmp.name).unlink(missing_ok=True)
    return dict(config=str(path), **summary(info, ops))


def describe(client, operation):
    method, template = operation.split(" ", 1)
    raw = client.request("GET", SPEC)[1]
    try:
        doc = json.loads(raw)
        paths = doc["paths"]
    except (ValueError, TypeError, KeyError):
        raise CareError("此地址未提供 OpenAPI JSON，请检查 /v3/api-docs 的代理配置。") from None
    simple = VARIABLE.sub(lambda m: "{" + m[1] + "}", template)
    for path in (template, simple):
        item = paths.get(path, {})
        if method.lower() in item:
            break
    else:
        raise CareError("当前部署的 OpenAPI 缺少该授权接口，无法确认参数。")
    spec = dict(item[method.lower()])
    spec["parameters"] = item.get("parameters", []) + spec.get("parameters", [])
    # Return only components reachable from this operation. Keep references
    # intact so recursive schemas and repeated references stay compact.
    refs = {}
    def collect(node):
        if isinstance(node, list):
            for value in node:
                collect(value)
        elif isinstance(node, dict):
            ref = node.get("$ref")
            if isinstance(ref, str) and ref.startswith("#/") and ref not in refs:
                target = doc
                for part in ref[2:].split("/"):
                    target = target[part.replace("~1", "/").replace("~0", "~")]
                refs[ref] = target
                collect(target)
            for value in node.values():
                collect(value)
    collect(spec)
    return dict(operation=operation, specification=spec, references=refs)


def assignment(value):
    name, sep, val = value.partition("=")
    if not sep or not name:
        raise argparse.ArgumentTypeError("请使用 名称=值。")
    return name, val


def bind_path(template, bindings, info):
    values = dict(bindings)
    expected = {m[1] for m in VARIABLE.finditer(template)}
    if set(values) != expected or len(values) != len(bindings):
        raise CareError("请逐项提供路径参数：" + (", ".join(sorted(expected)) or "无"))
    child = re.search(r"/children/\{(childId|child|id)\}(?:/|$)", template)
    if child and not info["accountWide"] and values[child[1]] not in {str(i) for i in info["childIds"]}:
        raise CareError("该儿童不在密钥当前授权范围内。")

    def replace(match):
        value = values[match[1]]
        if (not value or value in (".", "..") or re.search(r"[/\\%?#;\x00-\x1f\x7f]", value)
                or (match[2] and value not in match[2].split("|"))):
            raise CareError(f"路径参数 {match[1]} 的取值无效。")
        return quote(value, safe="")
    return VARIABLE.sub(replace, template)


def request_body(args):
    if args.upload:
        field, source = args.upload
        path = Path(source)
        if not re.fullmatch(r"[\w-]+", field) or re.search(r'["\\\x00-\x1f\x7f]', path.name):
            raise CareError("上传字段或文件名包含无效字符。")
        boundary = secrets.token_hex(24)
        mime = mimetypes.guess_type(path.name)[0] or "application/octet-stream"
        head = (f'--{boundary}\r\nContent-Disposition: form-data; name="{field}"; '
                f'filename="{path.name}"\r\nContent-Type: {mime}\r\n\r\n')
        with path.open("rb") as stream:
            content = stream.read(10 * 1024 * 1024 + 1)
        if len(content) > 10 * 1024 * 1024:
            raise CareError("健康附件不能超过 10 MiB。")
        return head.encode() + content + f"\r\n--{boundary}--\r\n".encode(), f"multipart/form-data; boundary={boundary}"
    raw = args.json
    if args.json_file:
        raw = sys.stdin.read() if args.json_file == "-" else Path(args.json_file).read_text(encoding="utf-8")
    if raw is None:
        return None, None
    json.loads(raw)
    return raw.encode(), "application/json"


def call(client, args, info):
    method, template = args.operation.split(" ", 1)
    path = bind_path(template, args.path, info)
    if args.query:
        path += "?" + urlencode(args.query)
    if args.output and os.path.lexists(args.output):
        raise CareError("输出文件已存在，请选择新路径。")
    body, content_type = request_body(args)
    headers, raw = client.request(method, path, body, content_type, args.idempotency_key)
    attached = headers.get_content_disposition() == "attachment"
    is_json = headers.get_content_type() == "application/json"
    if is_json and not attached:
        envelope(raw)
    if args.output:
        with os.fdopen(os.open(args.output, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "wb") as dest:
            dest.write(raw)
        return dict(file=str(args.output), bytes=len(raw))
    if not raw:
        return None
    if attached or not is_json:
        raise CareError("接口返回文件，请使用 --output 指定新文件名。")
    return json.loads(raw)


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    commands = cli.add_subparsers(dest="command", required=True)
    commands.add_parser("configure", help="验证并保存系统地址与密钥")
    find = commands.add_parser("discover", help="刷新当前可用操作和儿童范围")
    find.add_argument("--all", action="store_true", help="列出每个可用操作")
    find.add_argument("--category", help="精确匹配授权分类")
    find.add_argument("--search", help="搜索操作、授权代码、分类或名称")
    desc = commands.add_parser("describe", help="查看已授权操作的参数及数据模型")
    desc.add_argument("operation", help="从 discover 复制完整 operation")
    run = commands.add_parser("call", help="执行当前已授权操作")
    run.add_argument("operation", help="从 discover 复制完整 operation")
    run.add_argument("--path", action="append", type=assignment, default=[], metavar="NAME=VALUE")
    run.add_argument("--query", action="append", type=assignment, default=[], metavar="NAME=VALUE")
    body = run.add_mutually_exclusive_group()
    body.add_argument("--json")
    body.add_argument("--json-file", help="UTF-8 JSON 文件，- 表示标准输入")
    body.add_argument("--upload", type=assignment, metavar="FIELD=FILE")
    run.add_argument("--idempotency-key", help="对支持幂等的操作使用稳定的重试键")
    run.add_argument("--output", type=Path, help="保存原始响应到新文件")
    args = cli.parse_args()
    if args.command == "configure":
        return configure()
    client = connection()
    info, ops = client.discover()
    if args.command == "discover":
        result = summary(info, ops)
        if args.all:
            result["selectedScopes"] = info["selectedScopes"]
        if args.all or args.category or args.search:
            term = (args.search or "").casefold()
            result["operations"] = [
                op for op in ops.values()
                if (not args.category or op["category"] == args.category)
                and any(term in op[k].casefold() for k in ("scope", "category", "label", "operation"))
            ]
        return result
    if args.operation not in ops:
        raise CareError("此操作不在当前授权清单中，请用 discover 确认。")
    if args.command == "describe":
        return describe(client, args.operation)
    return call(client, args, info)


if __name__ == "__main__":
    try:
        print(json.dumps(main(), ensure_ascii=False, indent=2))
    except (CareError, OSError, ValueError, EOFError) as exc:
        sys.exit(f"错误：{exc}")

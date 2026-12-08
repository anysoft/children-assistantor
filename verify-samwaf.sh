#!/usr/bin/env bash
set -Eeuo pipefail


die() { printf '%s\n' "$*" >&2; exit 1; }
usage() { echo "用法：bash verify-samwaf.sh [--logs Web访问日志 后端访问日志] [公网HTTPS地址 局域网HTTP地址]"; }
if [[ ${1:-} == --help ]]; then usage; exit 0; fi
web_log=''
backend_log=''
if [[ ${1:-} == --logs ]]; then
  (( $# >= 3 )) || { usage >&2; exit 2; }
  web_log=$2
  backend_log=$3
  for file in "$web_log" "$backend_log"; do
    [[ -f $file && -r $file ]] || die "无法读取访问日志：$file"
  done
  shift 3
fi
case $# in
  0) read -rp '公网域名或 HTTPS 地址：' public
     read -rp '局域网地址（例如 10.144.0.220:3000）：' lan ;;
  2) public=$1; lan=$2 ;;
  *) usage >&2; exit 2 ;;
esac

origin() {
  local value=${1%/} scheme=$2 authority
  [[ $value == *://* ]] || value="$scheme://$value"
  authority=${value#*://}
  local pattern='^(\[[0-9A-Fa-f:]+\]|[A-Za-z0-9.-]+)(:[0-9]{1,5})?$'
  [[ $value == "$scheme://"* && $authority =~ $pattern ]] || die "请输入 $scheme 站点地址，可含端口，不含路径、查询参数或账号密码。"
  if [[ $scheme == https ]]; then authority=${authority%:443}; else authority=${authority%:80}; fi
  printf '%s://%s' "$scheme" "$authority"
}
public=$(origin "$public" https)
lan=$(origin "$lan" http)
command -v curl >/dev/null || die '缺少 curl'
backend_logging=true
if [[ -z $web_log ]]; then
  cd "$(dirname "$0")"
  docker compose version >/dev/null || die '需要 Docker Compose；主机部署请使用 --logs'
  services=$(docker compose ps --services --status running)
  for service in web backend; do
    grep -Fxq "$service" <<< "$services" || die "服务未运行：$service"
  done
  backend_logging=$(docker compose exec -T backend printenv SERVER_TOMCAT_ACCESSLOG_ENABLED || true)
  if [[ $backend_logging != true ]]; then
    echo '后端访问日志未启用或无法确认。可设置 BACKEND_ACCESS_LOG_ENABLED=true，重建 backend 后再验证。' >&2
  fi
fi

read_web_log() {
  if [[ -n $web_log ]]; then tail -n 5000 -- "$web_log"
  else docker compose logs --since=3m --no-log-prefix --no-color web
  fi
}
backend_match() {
  if [[ -n $backend_log ]]; then
    tail -n 5000 -- "$backend_log" | awk -v marker=" GET $1 " 'index($0,marker) {line=$0} END{print line}'
  else
    docker compose exec -T backend sh -c 'for f in /tmp/access-logs/*; do
      [ -f "$f" ] && grep -F " GET $1 " "$f"
    done; exit 0' sh "$1" | tail -n 1
  fi
}

# Tomcat %U excludes the query string; use a unique path to correlate both logs.
token="$(date +%s)-$$-$RANDOM"
curl_flags=(--disable --silent --show-error --noproxy '*' --connect-timeout 5 --max-time 15 --output /dev/null --write-out '%{http_code}')
failed=0
public_peer=''
for base in "$public" "$lan"; do
  scheme=${base%%:*}
  host=${base#*://}
  path="/api/v1/connection-check/$token-$scheme"
  printf '\n检查 %s\n' "$base"
  if ! status=$(curl "${curl_flags[@]}" -- "$base$path"); then
    echo '连接失败，请检查 DNS、路由、端口及 TLS 证书。' >&2
    failed=1
    continue
  fi
  echo "关联探测 HTTP ${status}（此路径用于标记日志）"
  peer='' line=''
  for attempt in {1..6}; do
    if [[ -z $peer ]]; then
      peer=$(read_web_log |
        awk -v marker="\"GET $path HTTP/" 'index($0,marker) && $1 ~ /^[[:xdigit:].:]+$/ {ip=$1} END{print ip}')
    fi
    if [[ -z $line && $backend_logging == true ]]; then
      line=$(backend_match "$path")
    fi
    if [[ -n $peer && ( -n $line || $backend_logging != true ) ]]; then break; fi
    if (( attempt < 6 )); then sleep 1; fi
  done
  if [[ -n $peer ]]; then
    echo "Web Nginx 看到的回源 IP：$peer"
    if [[ $scheme == https ]]; then
      public_peer=$peer
      mask=32; [[ $peer != *:* ]] || mask=128
      echo "若公网经可信代理回源到项目 Web，该地址对应 TRUSTED_PROXY=$peer/$mask"
    elif [[ $peer == "$public_peer" ]]; then
      echo '两次请求的来源 IP 相同。宿主机回环/NAT 可能造成此现象，请从另一台局域网设备复核来源后再配置信任。' >&2
    fi
  else
    echo 'Web 访问日志中未找到本次请求，无法确认来源 IP。' >&2
    failed=1
  fi
  if [[ -z $line ]]; then
    echo '未找到对应的 backend 访问日志，无法确认域名和协议。' >&2
    failed=1
  elif [[ " $line " == *" host=$host proto=$scheme GET $path "* ]]; then
    echo "后端已确认：host=$host proto=$scheme"
  else
    printf '后端收到的值与预期不符：%s\n' "$line" >&2
    failed=1
  fi
  if status=$(curl "${curl_flags[@]}" -X OPTIONS -H "Origin: $base" \
      -H 'Access-Control-Request-Method: POST' -H 'Access-Control-Request-Headers: content-type' \
      -- "$base/api/v1/auth/login") && [[ $status == 2?? ]]; then
    echo "登录预检通过：HTTP $status"
  else
    echo "登录预检失败：HTTP ${status:-000}" >&2
    failed=1
  fi
done
if (( failed )); then die '部分检查未通过或缺少日志证据。'; fi
echo '公网 HTTPS 与服务器发起的局域网 HTTP 探测均通过。'

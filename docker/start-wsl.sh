#!/usr/bin/env bash
# Start Docker Desktop if needed and bring up the OpenMetadata quickstart stack from WSL.
# Usage: bash docker/start-wsl.sh

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$REPO_ROOT/docker/docker-compose-quickstart/docker-compose.yml"
DOCKER_DESKTOP="/mnt/c/Program Files/Docker/Docker/Docker Desktop.exe"

docker_ready() {
  docker info >/dev/null 2>&1
}

if ! command -v docker >/dev/null 2>&1; then
  echo "WSL 里找不到 docker。请先安装 Docker Desktop 并打开 Settings -> Resources -> WSL Integration。"
  exit 1
fi

if ! docker_ready; then
  if [[ -x "$DOCKER_DESKTOP" ]] || [[ -f "$DOCKER_DESKTOP" ]]; then
    echo "正在启动 Docker Desktop..."
    "$DOCKER_DESKTOP" >/dev/null 2>&1 || true
  else
    echo "Docker 引擎未就绪，且未找到 Docker Desktop：$DOCKER_DESKTOP"
    exit 1
  fi
  echo "等待 Docker 引擎就绪（最多 4 分钟）..."
  for _ in $(seq 1 48); do
    if docker_ready; then
      break
    fi
    sleep 5
  done
  if ! docker_ready; then
    echo "Docker Desktop 已尝试启动，但引擎在 4 分钟内未就绪。"
    exit 1
  fi
fi

echo "Docker 引擎已就绪，开始拉起 OpenMetadata Quickstart..."
docker compose -f "$COMPOSE_FILE" up -d

echo "等待 OpenMetadata API 就绪（最多 8 分钟）..."
ok=0
for _ in $(seq 1 48); do
  if curl -fsS --max-time 5 "http://localhost:8585/api/v1/system/version" >/dev/null 2>&1; then
    curl -fsS --max-time 5 "http://localhost:8585/api/v1/system/version" || true
    echo
    ok=1
    break
  fi
  echo "服务尚未就绪，继续等待..."
  sleep 10
done

docker compose -f "$COMPOSE_FILE" ps

if [[ "$ok" -ne 1 ]]; then
  echo "容器已启动，但 API 尚未在 8 分钟内返回 200。请查看：docker compose -f $COMPOSE_FILE logs"
  exit 2
fi

echo
echo "OpenMetadata 已就绪。"
echo "  UI:      http://localhost:8585"
echo "  账号:    admin / admin"
echo "  Airflow: http://localhost:8080  (admin / admin)"
echo "  ES:      http://localhost:9200"
echo "  MySQL:   localhost:3306"

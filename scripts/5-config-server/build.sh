#!/bin/sh

set -e
echo "Started rebuilding plus-smart-home-tech."

mvn clean package -pl :avro-schemas,:proto-schemas,:collector,:aggregator,:analyzer,:config-server
set -- "collector-service" "aggregator-service" "analyzer-service" "config-server"

for service in "$@"; do
    docker stop "$service" > /dev/null 2>&1 || true
    code=$?
    if [ $code -eq 0 ]; then
        echo "Container stopped."
        docker rm "$service" > /dev/null 2>&1 || true
        echo "Container removed."
    else
        echo "Container not found."
    fi

    docker rmi "$service" > /dev/null 2>&1 || true
    code=$?
    if [ $code -eq 0 ]; then
        echo "Image removed."
    else
        echo "Image not found."
    fi

    echo "Finished removing $service."
done

docker build -t collector-service -f ./telemetry/collector/Dockerfile ./telemetry/collector
docker build -t aggregator-service -f ./telemetry/aggregator/Dockerfile ./telemetry/aggregator
docker build -t analyzer-service -f ./telemetry/analyzer/Dockerfile ./telemetry/analyzer
docker build -t config-server -f ./infra/config-server/Dockerfile ./infra/config-server

docker compose -f ./docker/5-config-server/docker-compose.yml up -d

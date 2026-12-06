#!/bin/sh

set -e
echo "Started rebuilding analyzer-service."

mvn clean package -pl :avro-schemas,:proto-schemas,:analyzer

docker stop analyzer-service > /dev/null 2>&1 || true
code=$?
if [ $code -eq 0 ]; then
    echo "Container stopped."
    docker rm analyzer-service > /dev/null 2>&1 || true
    echo "Container removed."
else
    echo "Container not found."
fi

docker rmi analyzer-service > /dev/null 2>&1 || true
code=$?
if [ $code -eq 0 ]; then
    echo "Image removed."
else
    echo "Image not found."
fi

docker build -t analyzer-service -f ./telemetry/analyzer/Dockerfile ./telemetry/analyzer
docker compose -f ./docker/4-analyzer/docker-compose.yml up -d

echo "Finished rebuilding analyzer-service."
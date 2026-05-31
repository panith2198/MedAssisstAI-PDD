# Makefile for MedAssist AI Backend and Services Orchestration

.PHONY: install run migrate test docker-build docker-up docker-down clean help

help:
	@echo "Available commands:"
	@echo "  make install       - Install/upgrade dependencies using pip"
	@echo "  make run           - Launch both FastAPI and Celery workers concurrently"
	@echo "  make migrate       - Apply all database migrations using Alembic"
	@echo "  make test          - Run backend tests"
	@echo "  make docker-build  - Build the Docker containers for production"
	@echo "  make docker-up     - Run the application stack in Docker"
	@echo "  make docker-down   - Stop and tear down the Docker container stack"
	@echo "  make clean         - Clean cache and temporary files"

install:
	pip install --upgrade pip
	pip install -r requirements.txt

run:
	python start.py

migrate:
	alembic upgrade head

test:
	pytest tests/

docker-build:
	docker compose -f ../docker-compose.yml build

docker-up:
	docker compose -f ../docker-compose.yml up -d

docker-down:
	docker compose -f ../docker-compose.yml down

clean:
	rm -rf .pytest_cache
	rm -rf .venv
	find . -type d -name "__pycache__" -exec rm -r {} +
	find . -type f -name "*.pyc" -delete

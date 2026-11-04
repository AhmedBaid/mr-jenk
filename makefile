
.PHONY: up password

# Build and start Jenkins
up:
	cd jenkins && \
	export DOCKER_SOCKET="$$(docker context inspect --format '{{ .Endpoints.docker.Host }}' | sed 's|^unix://||')" && \
	export DOCKER_GID="$$(stat -c '%g' "$$DOCKER_SOCKET")" && \
	export JENKINS_CONTAINER_USER="$$(if [ "$$(stat -c '%u' "$$DOCKER_SOCKET")" = "$$(id -u)" ] && [ "$$(id -u)" -ne 0 ]; then printf 0; else printf jenkins; fi)" && \
	docker compose up -d --build --force-recreate

# Display Jenkins initial admin password
password:
	docker exec -it jenkins bash -c 'cat /var/jenkins_home/secrets/initialAdminPassword'

# Stop and remove Jenkins containers
down:
	cd jenkins && docker compose down

# run the application 
up-app:
	docker compose up -d --build --wait

# Stop and remove the application containers
down-app:
	docker compose down

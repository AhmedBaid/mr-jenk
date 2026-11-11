
.PHONY: up password clean-c down up-app down-app ngrok test test-frontend test-backend

# Build and start Jenkins
up:
	cd jenkins && docker compose up -d --build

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

# Remove all stopped containers
clean-c:
	docker rm -f $$(docker ps -aq)

# install ngrok
ngrok:
	./ngrok.sh

# testing 
test-all: test-backend test-frontend

test-backend:
	@set -e; \
	for service in discovery-service user-service product-service media-service api-gateway; do \
	    echo "Testing $$service"; \
	    case "$$service" in \
	        api-gateway|user-service) \
	            (cd "backend/$$service" && chmod +x mvnw && ./mvnw clean verify) ;; \
	        *) \
	            (cd "backend/$$service" && chmod +x gradlew && ./gradlew --no-daemon test) ;; \
	    esac; \
	done

test-frontend:
	cd frontend && npm ci && npm run test -- --watch=false
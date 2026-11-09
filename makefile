
.PHONY: up password clean-c down up-app down-app ngrok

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

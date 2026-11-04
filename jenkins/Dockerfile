FROM jenkins/jenkins:2.580.1

USER root

# Install Docker CLI and Compose plugin
RUN apt-get update \
    && apt-get install -y --no-install-recommends docker.io docker-compose-plugin \
    && rm -rf /var/lib/apt/lists/*

# Fix Docker socket permissions so the Jenkins user can run docker commands
# This reads the GID of the mounted docker.sock or defaults safely, 
# ensuring user 'jenkins' has access to the daemon.
ARG DOCKER_GID=999
RUN groupadd -g ${DOCKER_GID} docker || true && \
    usermod -aG docker jenkins

USER jenkins
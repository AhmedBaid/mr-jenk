FROM jenkins/jenkins:2.580.1

USER root

# The Jenkins controller uses the host Docker daemon through the mounted socket.
RUN apt-get update \
    && apt-get install -y --no-install-recommends docker.io docker-cli docker-compose \
    && rm -rf /var/lib/apt/lists/*

USER jenkins

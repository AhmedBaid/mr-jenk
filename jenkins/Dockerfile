FROM jenkins/jenkins:2.580.1

USER root

# Install the Docker CLI and Compose v2 plugin.  Trixie packages these as
# `docker-cli` and `docker-compose`; neither requires a daemon in this image.
RUN apt-get update \
    && apt-get install -y --no-install-recommends docker-cli docker-compose \
    && rm -rf /var/lib/apt/lists/*

USER jenkins

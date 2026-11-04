FROM jenkins/jenkins:2.580.1

USER root

RUN apt-get update \
    && apt-get install -y --no-install-recommends docker-cli docker-compose \
    && rm -rf /var/lib/apt/lists/*

USER jenkins
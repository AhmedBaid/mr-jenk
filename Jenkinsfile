def rollbackToLastHealthyRelease() {
    def rollbackAvailable = sh(
        returnStatus: true,
        script: 'docker image inspect buy01/api-gateway:last-successful > /dev/null 2>&1'
    ) == 0

    if (rollbackAvailable) {
        echo 'Deployment did not become healthy; restoring the last healthy release.'
        def rollbackStatus = sh(returnStatus: true, script: '''#!/bin/sh
            set -eu
            IMAGE_TAG=last-successful docker compose up -d --remove-orphans
        ''')
        if (rollbackStatus != 0) {
            echo 'Rollback command failed; the failure notification will still be sent.'
        }
    } else {
        echo 'No last healthy release exists yet, so no rollback can be performed.'
    }
}

pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
    }

    triggers {
        // Configure this repository's GitHub webhook to call
        // https://<jenkins-host>/github-webhook/ for immediate builds.
        githubPush()
        // Fallback when a webhook cannot reach Jenkins.
        pollSCM('H/5 * * * *')
    }

    environment {
        EMAIL_RECIPIENT = 'baidahmed2005@gmail.com'
        DEPLOYMENT_STARTED = 'false'
    }

    stages {
        stage('Build') {
            steps {
                checkout scm
                sh '''#!/bin/sh
                    set -eu
                    IMAGE_TAG=ci-${BUILD_NUMBER} docker compose build
                '''
            }
        }

        stage('Tests') {
            steps {
                sh '''#!/bin/sh
                    set -eu
                    docker run --rm -v "$PWD/frontend:/app" -w /app node:24-alpine sh -c 'npm ci && npm run test -- --watch=false'
                    docker run --rm -v "$PWD/backend/discovery-service:/app" -w /app eclipse-temurin:21-jdk sh -c 'chmod +x gradlew && ./gradlew --no-daemon test'
                    docker run --rm -v "$PWD/backend/product-service:/app" -w /app eclipse-temurin:21-jdk sh -c 'chmod +x gradlew && ./gradlew --no-daemon test'
                    docker run --rm -v "$PWD/backend/media-service:/app" -w /app eclipse-temurin:21-jdk sh -c 'chmod +x gradlew && ./gradlew --no-daemon test'
                    docker run --rm -v "$PWD/backend/user-service:/app" -w /app eclipse-temurin:21-jdk sh -c 'chmod +x mvnw && ./mvnw -B test'
                    docker run --rm -v "$PWD/backend/api-gateway:/app" -w /app eclipse-temurin:21-jdk sh -c 'chmod +x mvnw && ./mvnw -B test'
                '''
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/**/build/test-results/test/*.xml,backend/**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Deploy') {
            steps {
                script {
                    env.DEPLOYMENT_STARTED = 'true'
                }
                sh '''#!/bin/sh
                    set -eu
                    test -f .env
                    IMAGE_TAG=ci-${BUILD_NUMBER} docker compose up -d --remove-orphans
                '''
            }
        }

        stage('Health check') {
            steps {
                sh '''#!/bin/sh
                    set -eu
                    for service in discovery-service user-service product-service media-service api-gateway; do
                        attempt=1
                        status=''
                        while [ "$attempt" -le 24 ]; do
                        status=$(docker inspect --format='{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$service" 2>/dev/null || true)
                        [ "$status" = 'healthy' ] && break
                        echo "$service is $status (attempt $attempt/24)"
                        attempt=$((attempt + 1))
                        sleep 5
                        done
                        [ "$status" = 'healthy' ] || { echo "$service did not become healthy"; exit 1; }
                    done
                    docker compose exec -T api-gateway curl --fail --silent --show-error http://localhost:8080/actuator/health
                '''
            }
        }
    }

    post {
        success {
            sh '''#!/bin/sh
                set -eu
                for service in discovery-service user-service product-service media-service api-gateway; do
                    docker image tag "buy01/${service}:ci-${BUILD_NUMBER}" "buy01/${service}:last-successful"
                done
            '''
            mail to: "${EMAIL_RECIPIENT}",
                subject: "SUCCESS: ${JOB_NAME} #${BUILD_NUMBER}",
                body: "Build ${BUILD_URL} completed successfully. Deployment passed all health checks."
        }
        failure {
            script {
                if (env.DEPLOYMENT_STARTED == 'true') {
                    rollbackToLastHealthyRelease()
                }
            }
            mail to: "${EMAIL_RECIPIENT}",
                subject: "FAILED: ${JOB_NAME} #${BUILD_NUMBER}",
                body: "Build ${BUILD_URL} failed. Check the Jenkins console log for details."
        }
    }
}

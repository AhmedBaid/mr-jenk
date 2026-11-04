
def rollbackToLastHealthyRelease() {
    def rollbackAvailable = sh(
        returnStatus: true,
        script: 'docker image inspect buy01/api-gateway:last-successful >/dev/null 2>&1'
    ) == 0

    if (!rollbackAvailable) {
        echo 'No last healthy release exists. Rollback is not possible.'
        return
    }

    echo 'Deployment failed. Restoring the last successful release.'

    def rollbackStatus = sh(
        returnStatus: true,
        script: '''#!/bin/sh
            set -eu
            IMAGE_TAG=last-successful docker compose up \
                -d --no-build --remove-orphans --wait --wait-timeout 180
        '''
    )

    if (rollbackStatus != 0) {
        echo 'Rollback failed. Manual intervention is required.'
    } else {
        echo 'Previous release restored successfully.'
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
        githubPush()
        pollSCM('H/5 * * * *')
    }

    environment {
        EMAIL_RECIPIENT = 'baidahmed2005@gmail.com'

        BACKEND_SERVICES = 'discovery-service user-service product-service media-service api-gateway'
        FRONTEND_SERVICE = 'frontend'

        DEPLOYMENT_STARTED = 'false'
    }

    stages {
        // 1. Get the source code
        stage('Checkout') {
            steps {
                checkout scm

                sh '''
                    echo "Current commit:"
                    git log -1 --oneline
                '''
            }
        }

        // 2. Retrieve .env securely from Jenkins Credentials
        stage('Prepare Secrets') {
            steps {
                withCredentials([
                    file(
                        credentialsId: 'buy01-env-file',
                        variable: 'ENV_FILE'
                    )
                ]) {
                    sh '''#!/bin/sh
                        set -eu

                        cp "$ENV_FILE" .env

                        echo ".env file prepared successfully."
                    '''
                }
            }
        }

        // 3. Build every backend service and the frontend
        stage('Build') {
            steps {
                sh '''#!/bin/sh
                    set -eu

                    echo "Building backend services ...."

                    for service in $BACKEND_SERVICES; do
                        echo "Building $service"

                        IMAGE_TAG=ci-${BUILD_NUMBER} \
                            docker compose build "$service"
                    done

                    echo "Building frontend..."

                    IMAGE_TAG=ci-${BUILD_NUMBER} \
                        docker compose build "$FRONTEND_SERVICE"
                '''
            }
        }

        // 4. Test every backend service and the frontend
        stage('Tests') {
            steps {
                sh '''#!/bin/sh
                set -eu

                for service in $BACKEND_SERVICES; do
                    service_dir="$PWD/backend/$service"

                    echo "Testing $service"

                    case "$service" in
                        api-gateway|api_gateway|user-service)
                            echo "Using Maven..."

                            if [ ! -f "$service_dir/mvnw" ]; then
                                echo "Maven wrapper not found!"
                                exit 1
                            fi

                            docker run --rm \
                                -v "$service_dir:/app" \
                                -w /app \
                                eclipse-temurin:21-jdk \
                                sh -c 'chmod +x mvnw && ./mvnw -B clean verify'
                            ;;

                        *)
                            echo "Using Gradle..."

                            if [ ! -f "$service_dir/gradlew" ]; then
                                echo "Gradle wrapper not found!"
                                exit 1
                            fi

                            docker run --rm \
                                -v "$service_dir:/app" \
                                -w /app \
                                eclipse-temurin:21-jdk \
                                sh -c 'chmod +x gradlew && ./gradlew --no-daemon test'
                            ;;
                    esac
                done

                echo "Testing frontend..."

                docker run --rm \
                    -v "$PWD/frontend:/app" \
                    -w /app \
                    node:24-alpine \
                    sh -c 'npm ci && npm test -- --watch=false'

                echo "All tests passed successfully!"
            '''
            }

            post {
                always {
                    junit(
                        allowEmptyResults: true,
                        testResults: 'backend/**/target/surefire-reports/*.xml'
                    )
                }
            }
        }

        // 5. Deploy and wait until containers are healthy
        stage('Deploy & Health Check') {
            steps {
                script {
                    env.DEPLOYMENT_STARTED = 'true'
                }

                sh '''#!/bin/sh
                    set -eu

                    test -f .env

                    echo "Deploying release ci-${BUILD_NUMBER}..."

                    IMAGE_TAG=ci-${BUILD_NUMBER} \
                        docker compose up \
                            -d \
                            --build \
                            --remove-orphans \
                            --wait \
                            --wait-timeout 180

                    echo "Deployment completed. Container status:"
                    docker compose ps
                '''
            }
        }
    }

    post {
        success {
            sh '''#!/bin/sh
                set -eu

                echo "Marking this release as last-successful..."

                for service in $BACKEND_SERVICES $FRONTEND_SERVICE; do
                    docker image tag \
                        "buy01/${service}:ci-${BUILD_NUMBER}" \
                        "buy01/${service}:last-successful"
                done
            '''

            mail(
                to: "${EMAIL_RECIPIENT}",
                subject: "SUCCESS: ${JOB_NAME} #${BUILD_NUMBER}",
                body: "Build ${BUILD_URL} completed successfully. All deployment health checks passed."
            )
        }

        failure {
            script {
                if (env.DEPLOYMENT_STARTED == 'true') {
                    rollbackToLastHealthyRelease()
                }
            }

            mail(
                to: "${EMAIL_RECIPIENT}",
                subject: "FAILED: ${JOB_NAME} #${BUILD_NUMBER}",
                body: "Build ${BUILD_URL} failed. Check the Jenkins console log for details."
            )
        }

        always {
            sh 'rm -f .env'

            echo "Pipeline result: ${currentBuild.currentResult}"
        }
    }
}

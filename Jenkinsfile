boolean deploymentStarted = false

def rollbackToLastHealthyRelease() {
    echo 'Attempting to rollback to the last successful release (code + images)...'

    // 1. Verify if the last successful git tag exists
    def tagExists = sh(
        returnStatus: true,
        script: 'git rev-parse --verify last-successful-release >/dev/null 2>&1'
    ) == 0

    if (!tagExists) {
        echo 'No previous successful git release tag found. Code rollback is not possible.'
        return
    }

    // 2. Checkout the last good commit to restore code and configuration state
    echo 'Checking out the last successful git commit...'
    sh '''
        set -eu
        git checkout last-successful-release
    '''

    // 3. Restore the .env file from credentials so docker compose has its variables
    echo 'Restoring .env file for rollback...'
    try {
        withCredentials([
            file(
                credentialsId: 'buy01-env-file',
                variable: 'ENV_FILE'
            )
        ]) {
            sh '''#!/bin/sh
                set -eu
                cp "$ENV_FILE" .env
                echo ".env file restored successfully for rollback."
            '''
        }
    } catch (Exception e) {
        echo "WARNING: Could not restore .env file during rollback: ${e.message}"
    }

    // 4. Verify Docker images exist
    def allServices = "${BACKEND_SERVICES} ${FRONTEND_SERVICE}".tokenize()
    def allTagsExist = true

    for (service in allServices) {
        def imageExists = sh(
            returnStatus: true,
            script: "docker image inspect buy01/${service}:last-successful >/dev/null 2>&1"
        ) == 0

        if (!imageExists) {
            echo "Missing :last-successful tag for service: buy01/${service}"
            allTagsExist = false
        }
    }

    if (!allTagsExist) {
        echo 'Not all services have a valid last-successful tag. Rollback is not possible.'
        return
    }

    echo 'Previous git commit, environment file, and Docker images verified. Restoring the last successful release.'

    def rollbackStatus = sh(
        returnStatus: true,
        script: '''#!/bin/sh
            set -eu
            test -f .env
            IMAGE_TAG=last-successful
            docker compose up -d --no-build --remove-orphans --wait --wait-timeout 180
        '''
    )

    if (rollbackStatus != 0) {
        echo 'Rollback failed. Manual intervention is required (check container health or logs).'
    } else {
        echo 'Previous release (code + images) restored successfully.'
    }
}

def sendNotification(String status) {
    try {
        mail(
            to: "${EMAIL_RECIPIENT}",
            subject: "${status}: ${JOB_NAME} #${BUILD_NUMBER}",
            body: """
                Build: ${BUILD_URL}
                Status: ${status}
            """
        )
    } catch (Exception e) {
        echo "WARNING: Email notification failed: ${e.message}"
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
    }

    environment {
        EMAIL_RECIPIENT = 'baidahmed2005@gmail.com'
        BACKEND_SERVICES = 'discovery-service user-service product-service media-service api-gateway'
        FRONTEND_SERVICE = 'frontend'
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
                        service_dir="backend/$service"

                        echo "Testing $service"

                        if [ ! -d "$service_dir" ]; then
                            echo "Service directory not found: $service_dir"
                            exit 1
                        fi

                        cd "$service_dir"

                        case "$service" in
                            api-gateway|api_gateway|user-service)
                                echo "Using Maven..."
                                chmod +x mvnw
                                ./mvnw -B clean verify
                                ;;

                            *)
                                echo "Using Gradle..."
                                chmod +x gradlew
                                ./gradlew --no-daemon test
                                ;;
                        esac

                        cd "$WORKSPACE"
                    done

                    echo "Testing frontend..."

                    cd "$WORKSPACE/frontend"

                    npm ci
                    npm run test -- --watch=false

                    echo "All tests passed successfully!"
                '''
            }
        }

        // 5. Deploy and wait until containers are healthy
        stage('Deploy & Health Check') {
            steps {
                script {
                    deploymentStarted = true
                    echo "Deployment flag set to: ${deploymentStarted}"
                }
                sh '''#!/bin/sh
                    set -eu

                    test -f .env

                    echo "Deploying release ci-${BUILD_NUMBER}..."

                    IMAGE_TAG=ci-${BUILD_NUMBER}
                    docker compose up \
                    -d \
                    --no-build \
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
            sh '''
                set -eu

                echo "Marking this release as last-successful and updating git tag..."

                CURRENT_COMMIT=$(git rev-parse HEAD)
                echo "Current successful commit: $CURRENT_COMMIT"

                # Update the git tag to point to this last successful commit
                git tag -f last-successful-release "$CURRENT_COMMIT"

                # Update Docker images to point to the last-successful tag
                for service in $BACKEND_SERVICES $FRONTEND_SERVICE; do
                    docker image tag \
                        "buy01/${service}:ci-${BUILD_NUMBER}" \
                        "buy01/${service}:last-successful"
                done
            '''

            script {
                sendNotification('SUCCESS')
            }
        }

        failure {
            script {
                echo "DEBUG: Pipeline failed. deploymentStarted = ${deploymentStarted}"

                if (deploymentStarted) {
                    echo 'Deployment had started. Triggering rollback (code + images)...'
                    rollbackToLastHealthyRelease()
                } else {
                    echo 'Pipeline failed before deployment. Skipping rollback.'
                }

                sendNotification('FAILED')
            }
        }

        always {
            sh 'rm -f .env'
            echo "Pipeline result: ${currentBuild.currentResult}"
        }
    }
}

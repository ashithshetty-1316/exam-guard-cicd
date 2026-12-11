pipeline {
    agent any

    environment {
        DOCKER_REPO     = 'ashithshetty13/exam-guard-portal'
        DOCKERFILE_PATH = 'dockerfile'
        IMG_TAG         = "${env.BUILD_NUMBER}"
    PATH            = "/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:${env.PATH}"
    }

    stages {
        stage('1. Checkout & Unit Tests') {
            steps {
                checkout scm
                sh '''
                    MSYS_NO_PATHCONV=1 docker run --rm \
                      -v "$(pwd)":/workspace \
                      -v maven-m2-cache:/root/.m2 \
                      -w /workspace \
                      maven:3.9-eclipse-temurin-21 mvn -Dtest='!ExamProctorSeleniumTest' -Dsurefire.failIfNoSpecifiedTests=false package
                '''
            }
        }

        stage('2. Docker Build, Push & Prune') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    sh '''
                        echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                        docker build -f ${DOCKERFILE_PATH} -t ${DOCKER_REPO}:${IMG_TAG} -t ${DOCKER_REPO}:latest .
                        pushed=0
                        for attempt in 1 2 3; do
                            if docker push ${DOCKER_REPO}:${IMG_TAG} && docker push ${DOCKER_REPO}:latest; then
                                pushed=1
                                break
                            fi
                            echo "Push attempt $attempt failed, retrying in 10s..."
                            sleep 10
                        done
                        [ "$pushed" -eq 1 ]
                        docker image prune -f --filter "until=24h"
                    '''
                }
            }
        }

        stage('3. Terraform Namespace & K8s Deploy') {
            steps {
                sh '''
                    terraform init
                    terraform apply -auto-approve
                    kubectl apply -f k8s/
                '''
            }
        }

        stage('4. Selenium + Java Verification') {
            steps {
                sh '''
                    mvn -Dtest=ExamProctorSeleniumTest test
                '''
            }
        }
    }

    post {
        success {
            withCredentials([string(credentialsId: 'slack-bot-token', variable: 'SLACK_TOKEN')]) {
                sh '''
                    curl -s -X POST -H "Authorization: Bearer $SLACK_TOKEN" \
                         -H "Content-type: application/json" \
                         --data '{"channel":"#new-channel","text":"exam-guard-pipeline succeeded"}' \
                         https://slack.com/api/chat.postMessage
                '''
            }
        }
        failure {
            withCredentials([string(credentialsId: 'slack-bot-token', variable: 'SLACK_TOKEN')]) {
                sh '''
                    curl -s -X POST -H "Authorization: Bearer $SLACK_TOKEN" \
                         -H "Content-type: application/json" \
                         --data '{"channel":"#new-channel","text":"exam-guard-pipeline failed"}' \
                         https://slack.com/api/chat.postMessage
                '''
            }
        }
    }
}
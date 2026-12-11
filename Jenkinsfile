pipeline {
    agent any

    environment {
        DOCKER_REPO     = "ashithshetty13/exam-guard-portal"
        DOCKERFILE_PATH = "src/main/java/com/campus/Dockerfile"
        EXAM_NS         = "exam-guard-ns"
        EXAM_URL        = "http://127.0.0.1:30080"
        SLACK_CHANNEL   = "#new-channel"
        PATH            = "/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:${env.PATH}"
        MSYS_NO_PATHCONV = "1"
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '15'))
    }

    stages {
        stage('1. Checkout & Unit Tests') {
            steps {
                checkout scm
                script {
                    env.SHORT_SHA = sh(script: "git rev-parse --short HEAD", returnStdout: true).trim()
                    env.IMG_TAG   = "${env.BUILD_NUMBER}-${env.SHORT_SHA}"
                }
                sh """
                    docker run --rm \
                        -v "\$PWD":/usr/src/app \
                        -v maven-m2-cache:/root/.m2 \
                        -w /usr/src/app \
                        maven:3.9-eclipse-temurin-21 \
                        mvn -B clean test -Dtest=!ExamProctorSeleniumTest -Dsurefire.failIfNoSpecifiedTests=false \
                """
            }
        }

        stage('2. Docker Build, Push & Prune') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    sh """
                        echo "\$DOCKER_PASS" | docker login -u "\$DOCKER_USER" --password-stdin
                        docker build -f ${DOCKERFILE_PATH} -t ${DOCKER_REPO}:${env.IMG_TAG} -t ${DOCKER_REPO}:latest .
                        pushed=0
                        pushed=0
                        for attempt in 1 2 3; do
                            if docker push ${DOCKER_REPO}:${env.IMG_TAG} && docker push ${DOCKER_REPO}:latest; then
                                pushed=1
                                break
                            fi
                            echo "Push attempt $$attempt failed, retrying in 10s..."
                            sleep 10
                        done
                        [ "$$pushed" -eq 1 ]
                        docker image prune -f --filter "until=24h"
                    """
                }
            }
        }

        stage('3. Terraform Namespace & K8s Deploy') {
            steps {
                sh """
                    docker run --rm \
                        -v "\$PWD/infra/terraform":/workspace \
                        -v "/c/Users/User/.kube":/root/.kube \
                        -w /workspace \
                        hashicorp/terraform:1.9 \
                        init -input=false
                    docker run --rm \
                        -v "\$PWD/infra/terraform":/workspace \
                        -v "/c/Users/User/.kube":/root/.kube \
                        -w /workspace \
                        hashicorp/terraform:1.9 \
                        apply -auto-approve -var="namespace=${EXAM_NS}" -var="kubeconfig_path=/root/.kube/config"
                """
                sh """
                    sed "s|REPLACE_IMAGE|${DOCKER_REPO}:${env.IMG_TAG}|g" k8s/exam-deployment.yaml > k8s/rendered-deployment.yaml
                    kubectl apply -f k8s/rendered-deployment.yaml
                    kubectl rollout status deployment/exam-portal -n ${EXAM_NS} --timeout=120s
                """
            }
        }

        stage('4. Selenium + Java Verification') {
            steps {
                sh """
                    docker run --rm \
                        -v "\$PWD":/usr/src/app \
                        -v maven-m2-cache:/root/.m2 \
                        -w /usr/src/app \
                        maven:3.9-eclipse-temurin-21 \
                        mvn -B test -Dtest=ExamProctorSeleniumTest -Dexam.url=${EXAM_URL}
                """
            }
        }
    }

    post {
        success {
            script {
                try {
                    slackSend(
                        channel: "${SLACK_CHANNEL}",
                        color: "good",
                        message: "✅ *Exam Guard Pipeline Passed* | Build #${env.BUILD_NUMBER} | Tag `${DOCKER_REPO}:${env.IMG_TAG}` | `${EXAM_URL}`"
                    )
                } catch (err) {
                    echo "Slack notification skipped: ${err.message}"
                }
            }
        }
        failure {
            script {
                try {
                    slackSend(
                        channel: "${SLACK_CHANNEL}",
                        color: "danger",
                        message: "❌ *Exam Guard Pipeline Failed* | Build #${env.BUILD_NUMBER} (`${env.SHORT_SHA}`) | <${env.BUILD_URL}|Logs>"
                    )
                } catch (err) {
                    echo "Slack notification skipped: ${err.message}"
                }
            }
        }
        always {
            cleanWs()
        }
    }
}

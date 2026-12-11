pipeline {
    agent any

    environment {
        DOCKER_IMAGE = "ashithshetty13/exam-guard-portal"
    }

    stages {
        stage('1. Checkout & Unit Tests') {
            steps {
                sh '''
                  export PATH="$PATH:/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:/c/terraform"
                  export MSYS_NO_PATHCONV=1
                  docker version
                  docker run --rm \
                    -v /c/ProgramData/Jenkins/.jenkins/workspace/exam-guard-pipeline:/workspace \
                    -v maven-m2-cache:/root/.m2 \
                    -w /workspace \
                    maven:3.9-eclipse-temurin-21 \
                    mvn '-Dtest=!ExamProctorSeleniumTest' -Dsurefire.failIfNoSpecifiedTests=false package
                '''
            }
        }

        stage('2. Docker Build, Push & Prune') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    sh '''
                      export PATH="$PATH:/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:/c/terraform"
                      export MSYS_NO_PATHCONV=1
                      echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                      docker build -f dockerfile -t "${DOCKER_IMAGE}:${BUILD_NUMBER}" -t "${DOCKER_IMAGE}:latest" .
                      pushed=0
                      for attempt in 1 2 3; do
                        if docker push "${DOCKER_IMAGE}:${BUILD_NUMBER}" && docker push "${DOCKER_IMAGE}:latest"; then
                          pushed=1
                          break
                        fi
                        sleep 5
                      done
                      [ "$pushed" -eq 1 ]
                      docker image prune -f --filter until=24h
                    '''
                }
            }
        }

        stage('3. Terraform Namespace & K8s Deploy') {
            steps {
                sh '''
                  export PATH="$PATH:/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:/c/terraform"
                  terraform -chdir=infra/terraform init
                  terraform -chdir=infra/terraform apply -auto-approve
                '''
            }
        }

        stage('4. Selenium + Java Verification') {
            steps {
                sh '''
                  export PATH="$PATH:/c/Users/User/AppData/Local/Programs/DockerDesktop/resources/bin:/c/terraform"
                  export MSYS_NO_PATHCONV=1
                  docker run --rm \
                    -v /c/ProgramData/Jenkins/.jenkins/workspace/exam-guard-pipeline:/workspace \
                    -v maven-m2-cache:/root/.m2 \
                    -w /workspace \
                    maven:3.9-eclipse-temurin-21 \
                    mvn '-Dtest=!ExamProctorSeleniumTest' -Dsurefire.failIfNoSpecifiedTests=false test
                '''
            }
        }
    }

    post {
        always {
            withCredentials([string(credentialsId: 'slack-bot-token', variable: 'SLACK_TOKEN')]) {
                sh '''
                  if [ -n "$SLACK_TOKEN" ]; then
                    curl -s -X POST -H "Authorization: Bearer $SLACK_TOKEN" -H "Content-type: application/json" \
                      --data '{"channel":"#new-channel","text":"exam-guard-pipeline build finished"}' \
                      https://slack.com/api/chat.postMessage
                  fi
                '''
            }
        }
    }
}

pipeline {
    agent any

    tools {
        jdk 'jdk21'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build with Maven') {
            steps {
                sh 'chmod +x mvnw'
                sh './mvnw clean package -DskipTests'
            }
        }

        stage('Build Docker Image') {
            steps {
                sh 'docker build -t campusflow:latest .'
            }
        }
    }

    post {
        success {
            echo 'CampusFlow CI Pipeline completed successfully!'
        }
        failure {
            echo 'CampusFlow CI Pipeline failed. Check the logs.'
        }
    }
}

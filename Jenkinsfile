
pipeline {
    agent any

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

        stage('Deploy using Ansible') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'campusflow-db',
                        usernameVariable: 'DB_USERNAME',
                        passwordVariable: 'DB_PASSWORD'
                    )
                ]) {
                    sh '''
                        ansible-playbook \
                        -i ansible/inventory.ini \
                        ansible/deploy.yml
                    '''
                }
            }
        }
    }

    post {
        success {
            echo 'CampusFlow CI/CD Pipeline completed successfully!'
        }
        failure {
            echo 'CampusFlow CI/CD Pipeline failed. Check the logs.'
        }
    }
}

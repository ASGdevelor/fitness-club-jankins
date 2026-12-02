pipeline {
    agent any
    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Выберите конфигурацию приложения'
        )
    }
    stages {

        stage('Check workspace') {
            steps {
                bat 'echo CURRENT DIRECTORY:'
                bat 'cd'
                bat 'echo FILES:'
                bat 'dir /s /b'
            }
        }

        stage('Project Information') {
            steps {
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" help:evaluate -Dexpression=project.artifactId -q -DforceStdout'
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" help:evaluate -Dexpression=project.version -q -DforceStdout'
            }
        }

        stage('Build') {
            steps {
                echo 'Компиляция проекта'
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" compile'
            }
        }


        stage('Configuration Validation') {
            steps {
                script {
                    def configFile = params.APP_ENV == 'test'
                            ? 'config\\test.properties'
                            : 'config\\dev.properties'

                    echo "Проверка конфигурации: ${params.APP_ENV}"

                    bat "java -cp target\\classes config.ConfigCheckMain ${configFile}"
                }
            }
        }


        stage('Static Analysis') {
            steps {
                echo 'Запуск статического анализа Checkstyle'
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                echo 'Запуск автоматических тестов'
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" test'
            }
        }

        stage('Admin Secret Configuration') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'fitness-admin-secret',
                        variable: 'FITNESS_ADMIN_SECRET'
                    )
                ]) {
                    bat 'if not defined FITNESS_ADMIN_SECRET exit /b 1'
                    echo 'Административный секрет успешно подключен'
                }
            }
        }

        stage('Admin Cancellation Test') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'fitness-admin-secret',
                        variable: 'FITNESS_ADMIN_SECRET'
                    )
                ]) {
                    bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" -Dtest=FitnessCenterTest#testCancelRegistrationUsingEnvironmentSecret test'
                }
            }
        }

        stage('Package') {
            steps {
                echo 'Создание JAR-файла'
                bat '"D:\\IDEA\\IntelliJ IDEA 2026.2.2\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" package -DskipTests'
            }
        }
    }

    post {
        always {
            cleanWs()
        }
    }
}

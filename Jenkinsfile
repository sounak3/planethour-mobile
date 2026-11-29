pipeline {
    agent { label 'lin' }

    options {
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '10'))
    }

    parameters {
        booleanParam(
            name: 'RELEASE_CANDIDATE',
            defaultValue: false,
            description: 'Also build the release Android App Bundle for Play Console review.'
        )
    }

    environment {
        GRADLE_USER_HOME = "${WORKSPACE}@gradle"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Validate toolchain') {
            steps {
                sh './gradlew --version'
                sh 'test -f app/build.gradle.kts'
            }
        }

        stage('Test and debug build') {
            steps {
                sh './gradlew --no-daemon --stacktrace lintDebug testDebugUnitTest assembleDebug'
            }
        }

        stage('Release candidate bundle') {
            when {
                expression { params.RELEASE_CANDIDATE }
            }
            steps {
                sh './gradlew --no-daemon --stacktrace bundleRelease'
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'app/build/outputs/**/*.apk,app/build/outputs/**/*.aab,app/build/reports/**', allowEmptyArchive: true, fingerprint: true
            junit testResults: 'app/build/test-results/**/*.xml', allowEmptyResults: true
        }
        success {
            echo 'PlanetHour Android pipeline completed successfully.'
        }
        failure {
            echo 'PlanetHour Android pipeline failed; inspect the stage log and archived reports.'
        }
    }
}

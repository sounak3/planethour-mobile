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
        ANDROID_HOME = "/tmp/planethour-android-tools/sdk"
        ANDROID_SDK_ROOT = "/tmp/planethour-android-tools/sdk"
        PATH = "/tmp/planethour-android-tools/sdk/platform-tools:/tmp/planethour-android-tools/sdk/cmdline-tools/latest/bin:${env.PATH}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Validate toolchain') {
            steps {
                sh 'test -d "$ANDROID_HOME/platforms"'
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
                withCredentials([
                    file(credentialsId: 'planethour-upload-keystore', variable: 'ANDROID_UPLOAD_KEYSTORE'),
                    string(credentialsId: 'planethour-upload-store-password', variable: 'ANDROID_UPLOAD_STORE_PASSWORD'),
                    string(credentialsId: 'planethour-upload-key-alias', variable: 'ANDROID_UPLOAD_KEY_ALIAS'),
                    string(credentialsId: 'planethour-upload-key-password', variable: 'ANDROID_UPLOAD_KEY_PASSWORD')
                ]) {
                    sh './gradlew --no-daemon --stacktrace bundleRelease'
                    sh 'test -s app/build/outputs/bundle/release/app-release.aab'
                }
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

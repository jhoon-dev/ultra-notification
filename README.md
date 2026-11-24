# Ultra Notification

선택한 Android 앱의 알림을 소리, 진동, 전체 화면 알림으로 알려주는 앱입니다.
앱별 설정과 키워드 필터를 통해 확인할 알림을 조정할 수 있습니다.

## 주요 기능

- 알림을 감지할 앱 선택 및 검색
- 알림 제목과 본문 등의 키워드 필터링: 공백으로 구분한 키워드 중 하나가 포함되면 감지하며, 대소문자를 구분합니다. 비워 두면 모든 알림을 감지합니다.
- 알람 소리, 볼륨, 진동 설정
- 전역 기본 설정 및 앱별 개별 설정
- 잠금 화면의 전체 화면 알림 지원: Android 버전과 권한 상태에 따라 일반 알림으로 표시될 수 있습니다.
- 한국어 및 영어 지원

## 개발 환경

- Android Studio 또는 Android SDK를 갖춘 개발 환경
- JDK 17 이상 (Android Gradle Plugin 8.9.1 실행용)
- Android SDK Platform 36
- Gradle 8.11.1 (저장소의 Gradle Wrapper 사용)

앱은 Android 5.0 (API 21) 이상을 지원하며, 현재 버전은 `1.3.1`입니다.
Android Studio에서 `Android/` 디렉터리를 프로젝트로 엽니다.
명령행 빌드 시 `ANDROID_HOME`을 설정하거나 `Android/local.properties`에 `sdk.dir`을 지정합니다.
로컬 SDK 경로와 서명 정보는 커밋하지 않습니다.

## 빌드 및 테스트

```sh
git clone https://github.com/jhoon-dev/ultra-notification.git
cd ultra-notification/Android
bash ./gradlew assembleDebug testDebugUnitTest lintDebug
```

Windows PowerShell에서는 마지막 명령 대신 다음을 실행합니다.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

디버그 APK는 `Android/app/build/outputs/apk/debug/`에 생성됩니다.
배포용 빌드는 별도의 서명키가 필요하며, 개인 서명키와 인증 정보는 저장소에 포함하지 않습니다.

## 사용 방법

1. 앱을 실행하고 시스템 설정에서 알림 접근 권한을 허용합니다.
2. Android 13 이상에서는 알림 권한을 허용합니다. 전체 화면 알림을 사용하려면 해당 시스템 권한도 허용합니다.
3. 감지할 앱을 선택하고 필요에 따라 키워드, 소리, 진동을 설정합니다.
4. 절전 상태에서 알림이 누락되면 기기의 배터리 최적화 설정을 확인합니다.

## 광고 및 개인정보

Google AdMob 광고 SDK를 사용합니다. 현재 소스에 포함된 AdMob 앱 ID와 광고 단위 ID는
앱에 공개되는 식별자입니다. 개발 및 테스트 시 Google의 테스트 광고 ID를 사용하고,
자체 앱으로 배포할 때는 본인의 AdMob 식별자로 교체하세요.
식별자는 `AndroidManifest.xml`, `Constants.java`, 광고가 포함된 레이아웃 XML에서 확인할 수 있습니다.

앱별 설정은 기기 내부에 저장됩니다. 광고 SDK를 포함한 정보 처리에 관한 내용은
[개인정보처리방침](privacy-policy/index.html)을 확인하세요.

## 기여

버그 제보와 기능 제안은 [GitHub Issues](https://github.com/jhoon-dev/ultra-notification/issues)에 등록해 주세요.
수정 사항은 Pull Request로 제출할 수 있습니다. 코드 변경 시 관련 단위 테스트와 Android Lint를 실행해 주세요.

## 라이선스

[MIT License](LICENSE)

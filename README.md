# Dmitry Python (Prototype)

웹 기반 Python IDE를 Android 환경에서 사용할 수 있도록 구현한 애플리케이션 프로토타입입니다.

개인 취미 개발 프로젝트인 Dmitry Studio의 프로젝트 중 하나로, Android 애플리케이션 제작 및 Google Play 배포 경험을 쌓기 위해 제작되었습니다.

## 주요 기능

- Python 코드 작성 및 실행
- Python 대화형 Shell
- 작업 파일 생성 및 관리
- 로컬 파일 가져오기 및 내보내기
- 작업 파일의 로컬 저장
- 네트워크 연결 상태 확인 및 재접속

## 구현 구조

Android WebView를 통해 기존 웹 기반 Python IDE를 제공하며, Python 코드는 Pyodide를 이용하여 클라이언트 환경에서 실행됩니다.

Android의 파일 선택 및 저장 기능을 연동하여 로컬 파일을 가져오거나 내보낼 수 있도록 구현하였습니다.

웹 IDE에 접속하기 위해 인터넷 연결이 필요합니다.

## 개발 환경

- Android Studio
- Kotlin
- Android WebView
- Gradle
- Minimum SDK: Android 8.0 (API 26)

## 관련 링크

- [Dmitry Hub](https://hub.dmitry.pe.kr/)
- [Web Python IDE](https://hub.dmitry.pe.kr/python/)
- [Web Python IDE Repository](https://github.com/dmitry-studio/python)
- [Pyodide](https://pyodide.org/)

## 개인정보처리방침

[개인정보처리방침 (Privacy Policy)](./PRIVACY_POLICY.md)

## 참고 사항

- 본 애플리케이션은 프로토타입으로, 안정성과 모든 기기에서의 호환성을 보장하지 않습니다.
- 개인 학습 및 개발 경험을 목적으로 제작되었습니다.
- 광고 및 유료 결제 기능을 제공하지 않습니다.

## Developer

Dmitry Studio

---

본 README 문서는 ChatGPT를 통해 작성되었습니다.
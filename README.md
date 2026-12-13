# Family Locator – Android Application

**A Java-based Android application designed to help families stay connected through location sharing, family management and safety features.**

## Overview

Family Locator is an Android application developed using native Java and XML. It aims to provide a centralized platform for family members to stay connected, manage family groups and access safety-related features.

The application uses Firebase for backend integration and authentication-related functionality.

## Features

- **User Authentication:** Login and registration screens.
- **Family Management:** Manage family members within a family circle.
- **Family Invitations:** View and manage pending family invitations.
- **Location Tracking:** Background location tracking service.
- **Emergency SOS:** Emergency assistance feature.
- **Protection Service:** Safety-related background services.
- **Family Dashboard:** Centralized dashboard for family activity and safety features.
- **Broadcast Receivers:** Handle supported device events.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Android application development |
| XML | User interface design |
| Android SDK | Mobile application framework |
| Firebase | Backend integration |
| Gradle | Build automation |
| Git & GitHub | Version control |
| VS Code | Development environment |

## Project Architecture

```text
Family Locator
│
├── app/
│   ├── src/main/
│   │   ├── java/
│   │   │   └── com/example/familylocator/
│   │   │       ├── MainActivity.java
│   │   │       ├── LoginActivity.java
│   │   │       ├── FamilyMembersActivity.java
│   │   │       ├── PendingInvitationsActivity.java
│   │   │       ├── data/
│   │   │       │   └── FirebaseHelper.java
│   │   │       ├── receivers/
│   │   │       │   ├── CallReceiver.java
│   │   │       │   └── ShutdownReceiver.java
│   │   │       └── services/
│   │   │           └── LocationTrackingService.java
│   │   │
│   │   ├── res/
│   │   │   ├── drawable/
│   │   │   ├── layout/
│   │   │   ├── mipmap-mdpi/
│   │   │   └── values/
│   │   │
│   │   └── AndroidManifest.xml
│   │
│   └── build.gradle
│
├── gradle/
├── build.gradle
├── gradle.properties
├── settings.gradle
└── README.md
```

## Requirements

- Java Development Kit (JDK) 17
- Android SDK
- Android Gradle Plugin 8.3.2
- Gradle 8.4
- Android device or emulator

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/shubham8329/family-locator-android.git
```

### 2. Open the project

Open the cloned project directory in Visual Studio Code or another Android-compatible development environment.

### 3. Configure Firebase

This project requires its own Firebase configuration.

1. Create a Firebase project.
2. Register an Android application using package name `com.example.familylocator`.
3. Download `google-services.json`.
4. Place the file inside the `app/` directory.
5. Configure the required Firebase services and security rules.

**Important:** The Firebase configuration file is intentionally excluded from this public repository.

### 4. Build the application

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

### 5. Install the debug APK

```powershell
.\gradlew.bat installDebug
```

## Security

- Firebase configuration files are excluded from Git.
- Local environment configuration is excluded.
- Signing keys and credentials must never be committed.
- Firebase security rules should restrict access to authorized users.
- Location data should only be accessible to authorized family members.

## Future Enhancements

- AWS cloud backend integration.
- AWS Lambda and API Gateway.
- Amazon DynamoDB for location data.
- Amazon Cognito for authentication.
- Amazon SNS for emergency notifications.
- Improved real-time family location sharing.
- Enhanced security and performance.

## Project Status

**Status:** Under Development

This project is actively being developed and enhanced with additional Android and cloud capabilities.

## Developer

**Shubham Bugale**

Java Backend Developer | Android Development | Spring Boot | Firebase | AWS Learning

GitHub: https://github.com/shubham8329

---

*Built with Java, XML, Firebase and Android SDK.*

# StudyTracker – Project 2

**Enhanced Academic Task Management Application**

## Project Information

- **Project Name:** StudyTracker
- **Project:** Project 2
- **Student Name:** Nurain Syafiyah
- **Matric Number:** A210042
- **Programme:** Bachelor of Computer Science (Network Technology)
- **Course:** Mobile Application Programming
- **SDG:** SDG 4 – Quality Education

## Project Overview

StudyTracker Project 2 is an enhanced version of the academic task management application. It provides additional functionality to help university students organise their academic work, monitor their progress, share tasks with the community, and discover nearby libraries.

The application combines local database storage, cloud-based data sharing, web API integration, and GPS location services to provide a more comprehensive mobile application experience.

## Problem Statement

University students often manage multiple academic responsibilities, such as assignments, Final Year Projects (FYP), and laboratory reports. Managing these responsibilities without an organised system can result in missed deadlines and difficulties tracking academic progress.

StudyTracker aims to address these challenges by providing task management features, persistent data storage, community task sharing, and nearby library discovery. The application supports SDG 4 – Quality Education by helping students organise their studies and access useful learning resources.

## Main Features

### 1. Home
- Displays academic task categories.
- Provides an overview of upcoming tasks and due work.

### 2. Detail
- Displays tasks under selected categories.
- Allows users to manage and share tasks.

### 3. Add Task
- Allows users to create new academic tasks.

### 4. Search
- Provides task searching functionality.

### 5. Summary
- Displays task completion progress.

### 6. Community
- Allows users to share academic tasks through Firebase Firestore.
- Uses GPS location services to obtain the current location.
- Finds nearby libraries within a 5 km radius using the Overpass API and OpenStreetMap data.

### 7. About
- Displays the project information and problem statement.

## Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Application development |
| Android Studio | Development environment |
| Jetpack Compose | User interface |
| Room Database | Local data persistence |
| Firebase Firestore | Cloud-based community task sharing |
| Retrofit | Web API communication |
| Overpass API | Nearby library search |
| OpenStreetMap | Library location data |
| FusedLocationProviderClient | GPS location services |
| MVVM | Application architecture |

## Data Storage and API Integration

### Room Database
Room Database stores academic tasks and categories locally. This allows users to retain their data even after closing and reopening the application.

### Firebase Firestore
Firebase Firestore is used to store and retrieve tasks shared through the Community feature.

### Overpass API
The application uses Retrofit to communicate with the Overpass API and retrieve nearby library information from OpenStreetMap based on the user's current coordinates.

### GPS Location
FusedLocationProviderClient retrieves the user's current latitude and longitude after the required location permission is granted.

## Sustainable Development Goal

**SDG 4 – Quality Education**

StudyTracker supports SDG 4 by helping university students organise academic responsibilities, monitor their learning progress, collaborate through community task sharing, and discover nearby libraries as learning resources.

## Learning Outcomes

Through this project, I gained practical experience in:

- Developing Android applications using Kotlin and Jetpack Compose.
- Implementing MVVM architecture.
- Managing local data using Room Database.
- Integrating Firebase Firestore.
- Retrieving external data using Retrofit and web APIs.
- Accessing GPS location services.
- Building a multi-screen mobile application.

## Project Purpose

This project demonstrates the integration of mobile application development concepts, database management, cloud services, web API communication, and location-based services to create a more comprehensive academic task management application.

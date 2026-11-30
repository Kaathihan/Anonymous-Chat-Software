# Anonymous Chat Software

## Description
The Anonymous Chat Software is a Java-based application that allows users to communicate anonymously over a network. This project was developed as part of the Software Systems Development and Integration course at Ontario Tech University, focusing on network programming and user interface design. It supports multiple clients, direct messaging, and chat log saving. Users are identified only by a display name they choose.

## Table of Contents
- [Introduction](#introduction)
- [Features](#features)
- [Installation](#installation)
- [Usage](#usage)
- [Demo](#demo)
- [Architecture](#architecture)
- [Technologies Used](#technologies-used)
- [Contributors](#contributors)
- [Contributing](#contributing)

## Introduction
The Anonymous Chat Software enables users to connect to a server and communicate with others without revealing their identities. It runs on any JDK 17+ through the included Gradle wrapper.

## Features
- **Multi-client Support**: Allows multiple users to connect and chat simultaneously.
- **Direct Messaging**: Send private messages to specific users online.
- **Chat Log Saving**: Save chat history to a local file for future reference.
- **User Interface**: Intuitive UI designed using JavaFX.

## Installation

### Prerequisites
- JDK 17 or newer. Gradle and JavaFX are pulled in automatically by the bundled Gradle wrapper.

### Run it
1. **Clone the repository:**
   ```bash
   git clone https://github.com/Kaathihan/Anonymous-Chat-Software.git
   cd Anonymous-Chat-Software
   ```
2. **Start the server** (listens on port `6666`):
   ```bash
   ./gradlew runServer
   ```
3. **Start one or more clients** in other terminals (or on other machines on the same network):
   ```bash
   ./gradlew run
   ```
   On Windows use `gradlew.bat` instead of `./gradlew`.

### Usage
1. In the start window, enter a display name, the server's IP address (`127.0.0.1` if it's on the same machine), and port `6666`.
2. Chat in the main room, or pick an online user to send a direct message.
3. Use the save option to write the chat log to a local file.

### Demo
Watch the demo video to see the application in action: [Demo Video](https://www.youtube.com/watch?v=gFXL_MmL9RY)

### Architecture
- Client-Server Model: The application follows a client-server architecture, where the server manages multiple client connections.
- UI Design: The user interface is built using JavaFX, providing a responsive and interactive experience.
  
### Security notes
This was a networking course project, not a hardened messenger. If I were taking it further:
- **No transport encryption.** Messages cross the network as plaintext over a raw TCP socket. Wrapping it in TLS (`SSLServerSocket` / `SSLSocket`) is the first fix.
- **Anonymity is display-name only.** The server sees every client's IP address and every message.
- **No input validation on the wire protocol.** A message starting with `@` but missing `:` will throw on the server thread for that client.

### Technologies Used
- Programming Language: Java
- Build Tool: Gradle (wrapper included)
- UI Framework: JavaFX

### Contributors
- Kaathihan Luxmachandran
- Michael DeMelo
- Wenbo Zhang
- Ginthushan Kandasamy

### Contributing
Contributions are welcome:

1. Fork the repository.
2. Create a branch: `git checkout -b feature/YourFeature`
3. Commit your changes: `git commit -m "Add some feature"`
4. Push the branch: `git push origin feature/YourFeature`
5. Open a pull request.

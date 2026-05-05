# Simple Java FTP Application Instructions

This project is a simple, custom-built FTP application in Java that supports file transfers between a client and a server. It features an interactive command-line interface and includes robust file transfer resume capabilities for disconnected downloads and uploads.

## Prerequisites
- Java Development Kit (JDK) installed (Java 8 or higher).
- Ensure port `8021` is free on your machine.

## Getting Started

Follow these steps to compile and run the application.

### 1. Compilation
Open your terminal (or PowerShell) in the project root directory (`d:\Here_comes the_workshop\network-proj`) and compile the Java source files:
```powershell
javac src/FTPServer.java src/FTPClient.java
```

### 2. Starting the Server
The server manages incoming connections and hosts files from the `server_dir/` folder.
Run this command in your terminal to start the server:
```powershell
java -cp src FTPServer
```
*The server will start listening on port 8021.*

### 3. Starting the Client
Open a **new, separate terminal** in the project root directory, and run the client:
```powershell
java -cp src FTPClient
```
*(If you are connecting from another device on the network, pass the server's IP address like this: `java -cp src FTPClient 192.168.1.X`)*

*The client uses the `client_dir/` folder for downloading files from the server, as well as finding files to upload.*

---

## Client Commands

Once the client is connected, you will see an `ftp>` prompt. You can use the following commands:

- **`list`**  
  Lists all files currently hosted in the server's `server_dir/` folder.

- **`get <filename>`**  
  Downloads a file from the server.  
  *Resume functionality:* If the connection drops midway through a download, simply reconnect and run `get <filename>` again. The client will check the size of the partially downloaded file in `client_dir/` and automatically tell the server to resume sending from that exact offset.

- **`put <filename>`**  
  Uploads a file from your `client_dir/` folder to the server.  
  *Resume functionality:* If an upload fails midway, simply run `put <filename>` again. The client will query the server to see how much of the file was already received and will only upload the remaining bytes.

- **`quit`**  
  Safely disconnects from the server and exits the client application.

## Testing Resume Functionality

To manually test the resume features:
1. Start a large download using `get <large_file.zip>`.
2. Press `Ctrl + C` in the client terminal to forcefully kill the client midway through the download.
3. Restart the client and run `get <large_file.zip>` again.
4. You will see the download resume exactly from where it left off!

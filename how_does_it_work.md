# How It Works: Simple Java FTP

This document explains the internal mechanics of the File Transfer Protocol (FTP) application we built.

## 1. Network Communication (Sockets)
The application is built using standard TCP/IP sockets provided by the `java.net` package.
- **`ServerSocket` (Server)**: The server listens on a specific port (8021). When a client attempts to connect, the server accepts the connection and spawns a new Thread (`ClientHandler`). This allows the server to handle multiple clients simultaneously without blocking.
  - *Network Discovery*: On startup, the server uses `java.net.NetworkInterface` to enumerate all active network adapters on your machine and prints their IPv4 addresses. This makes it easy for you to know exactly which IP to use when connecting from other devices on your local network.
- **`Socket` (Client)**: The client connects to the server's IP address (defaulting to `localhost` unless specified) and port (`8021`) to establish a persistent, two-way communication channel.

## 2. The Communication Protocol
To ensure that text commands (like `"GET test.txt 0"`) and raw binary file data do not get mixed up or corrupted, we use `DataInputStream` and `DataOutputStream` from the `java.io` package.

These classes allow us to reliably send Java data types. We heavily rely on:
- `writeUTF()` / `readUTF()`: Used to send string commands and receive status messages (like `"OK"` or `"ERROR"`). It sends the length of the string first, ensuring the exact boundary is known.
- `writeLong()` / `readLong()`: Used to send file sizes or byte lengths.
- `write(byte[])` / `read(byte[])`: Used to transfer the actual raw binary bytes of the files.

By using these precise methods instead of a generic `BufferedReader`, we avoid "buffer swallowing" where a reader might accidentally consume bytes that belong to a file transfer instead of a text command.

## 3. Command Flow
When the client types a command, it is translated into a sequence of network messages.

### `LIST` (View files)
1. **Client**: Sends `LIST`.
2. **Server**: Reads the `server_dir/`, replies with `"OK"`, sends the integer count of files, and then sends the name of each file one by one.

### `GET` (Download)
1. **Client**: Checks if the file already exists in `client_dir/`. If yes, it determines its size (e.g., 500 bytes).
2. **Client**: Sends `"GET <filename> 500"`.
3. **Server**: Checks if the file exists. Replies `"OK"` followed by the remaining file size (`total size - 500`).
4. **Server**: Opens the file, skips the first 500 bytes, and streams the rest of the bytes over the socket.
5. **Client**: Reads the incoming bytes and appends them to the local file.

### `PUT` (Upload)
1. **Client**: Sends `"SIZE <filename>"` to ask the server how much of the file is already uploaded.
2. **Server**: Replies with `"OK"` and the file size (e.g., 200 bytes, or -1 if it doesn't exist).
3. **Client**: Calculates how much is left to send (`local size - 200`).
4. **Client**: Sends `"PUT <filename> 200 <remaining_length>"`.
5. **Server**: Replies `"OK"`.
6. **Client**: Opens the local file, skips 200 bytes, and streams the remaining bytes.
7. **Server**: Receives the bytes and appends them to the file on its end.

## 4. Random File Access (The Secret to Resume)
To make the "resume" functionality work, we need to be able to jump to a specific point in a file before reading or writing.

Standard `FileInputStream` or `FileOutputStream` only read/write from the very beginning of a file. To solve this, we use `RandomAccessFile`.
`RandomAccessFile` allows us to use the `.seek(offset)` method. 
- If a client has already downloaded 10 MB of a 15 MB file, the server uses `.seek(10_000_000)` to instantly jump to the 10 MB mark and stream only the final 5 MB.
- This prevents having to re-transfer the entire file, saving bandwidth and time if the connection drops.

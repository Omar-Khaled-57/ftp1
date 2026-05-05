# Simple Java FTP Application

A lightweight, custom-built File Transfer Protocol (FTP) application written in pure Java. It supports bidirectional file transfers between a client and a server via TCP/IP sockets, featuring robust resume capabilities for both uploads and downloads.

## Features
- **Interactive CLI**: Simple command-line interface for the client.
- **Smart Resume**: Automatically resumes disconnected downloads (`GET`) and uploads (`PUT`) without transferring the entire file again, using `RandomAccessFile` byte seeking.
- **Network Discovery**: Server automatically discovers and displays all available IPv4 addresses on your network upon startup, making it easy to connect from other devices.
- **No Dependencies**: Built entirely with standard `java.net` and `java.io` libraries.

## Documentation
Please check out the included markdown files for detailed instructions and explanations:

- [Instructions (Running the App)](instruction.md)
- [How it Works (Internal Mechanics)](how_does_it_work.md)

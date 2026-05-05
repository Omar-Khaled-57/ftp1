import java.io.*;
import java.net.*;
import java.util.Scanner;

public class FTPClient {
    private static final int PORT = 8021;
    private static final String CLIENT_DIR = "client_dir";

    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        new File(CLIENT_DIR).mkdirs();

        try (Socket socket = new Socket(host, PORT);
             DataInputStream dis = new DataInputStream(socket.getInputStream());
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Connected to FTP Server at " + host + ":" + PORT);
            System.out.println("Available commands: list, get <filename>, put <filename>, quit");

            while (true) {
                System.out.print("ftp> ");
                String input = scanner.nextLine().trim();
                if (input.isEmpty()) continue;

                String[] parts = input.split(" ");
                String cmd = parts[0].toLowerCase();

                if (cmd.equals("quit")) {
                    dos.writeUTF("QUIT");
                    break;
                } else if (cmd.equals("list")) {
                    handleList(dos, dis);
                } else if (cmd.equals("get") && parts.length == 2) {
                    handleGet(parts[1], dos, dis);
                } else if (cmd.equals("put") && parts.length == 2) {
                    handlePut(parts[1], dos, dis);
                } else {
                    System.out.println("Invalid command. Use: list, get <filename>, put <filename>, quit");
                }
            }

        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        }
    }

    private static void handleList(DataOutputStream dos, DataInputStream dis) throws IOException {
        dos.writeUTF("LIST");
        String status = dis.readUTF();
        if (status.equals("OK")) {
            int count = dis.readInt();
            System.out.println("Files on server (" + count + "):");
            for (int i = 0; i < count; i++) {
                System.out.println(" - " + dis.readUTF());
            }
        } else {
            System.out.println("Error: " + dis.readUTF());
        }
    }

    private static void handleGet(String filename, DataOutputStream dos, DataInputStream dis) throws IOException {
        File file = new File(CLIENT_DIR, filename);
        long offset = file.exists() ? file.length() : 0;

        dos.writeUTF("GET " + filename + " " + offset);
        String status = dis.readUTF();

        if (status.equals("OK")) {
            long length = dis.readLong();
            if (length == 0) {
                System.out.println("File is already fully downloaded or empty.");
                return;
            }

            System.out.println("Downloading " + length + " bytes (resuming from offset " + offset + ")...");
            try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
                raf.seek(offset);
                byte[] buffer = new byte[8192];
                long remaining = length;
                long totalRead = 0;
                
                while (remaining > 0) {
                    int toRead = (int) Math.min(buffer.length, remaining);
                    int bytesRead = dis.read(buffer, 0, toRead);
                    if (bytesRead == -1) {
                        System.out.println("\nConnection lost during download.");
                        break;
                    }
                    raf.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                    totalRead += bytesRead;
                    
                    // Simple progress
                    System.out.print("\rProgress: " + (totalRead * 100 / length) + "%");
                }
                System.out.println("\nDownload complete.");
            }
        } else {
            System.out.println("Error: " + dis.readUTF());
        }
    }

    private static void handlePut(String filename, DataOutputStream dos, DataInputStream dis) throws IOException {
        File file = new File(CLIENT_DIR, filename);
        if (!file.exists() || !file.isFile()) {
            System.out.println("Error: Local file not found.");
            return;
        }

        dos.writeUTF("SIZE " + filename);
        String status = dis.readUTF();
        if (!status.equals("OK")) {
            System.out.println("Error getting file size from server: " + dis.readUTF());
            return;
        }

        long serverSize = dis.readLong();
        long offset = (serverSize == -1) ? 0 : serverSize;
        long totalLength = file.length();

        if (offset >= totalLength) {
            System.out.println("File is already fully uploaded.");
            return;
        }

        long lengthToSend = totalLength - offset;
        System.out.println("Uploading " + lengthToSend + " bytes (resuming from offset " + offset + ")...");

        dos.writeUTF("PUT " + filename + " " + offset + " " + lengthToSend);
        status = dis.readUTF();

        if (status.equals("OK")) {
            try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                raf.seek(offset);
                byte[] buffer = new byte[8192];
                long remaining = lengthToSend;
                long totalSent = 0;

                while (remaining > 0) {
                    int toRead = (int) Math.min(buffer.length, remaining);
                    int bytesRead = raf.read(buffer, 0, toRead);
                    if (bytesRead == -1) break;
                    dos.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                    totalSent += bytesRead;

                    System.out.print("\rProgress: " + (totalSent * 100 / lengthToSend) + "%");
                }
                
                String doneStatus = dis.readUTF();
                if (doneStatus.equals("DONE")) {
                    System.out.println("\nUpload complete.");
                } else {
                    System.out.println("\nUnexpected status from server: " + doneStatus);
                }
            }
        } else {
            System.out.println("Error: " + dis.readUTF());
        }
    }
}

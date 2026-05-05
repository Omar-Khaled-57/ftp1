import java.io.*;
import java.net.*;
import java.nio.file.*;

public class FTPServer {
    private static final int PORT = 8021;
    private static final String SERVER_DIR = "server_dir";

    public static void main(String[] args) {
        // Ensure server directory exists
        new File(SERVER_DIR).mkdirs();

        printNetworkInterfaces();

        System.out.println("FTP Server starting on port " + PORT + "...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getInetAddress());
                new ClientHandler(clientSocket).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void printNetworkInterfaces() {
        System.out.println("+------------------------------------------+--------------------------------+");
        System.out.println("| Interface Name                           | IPv4 Address                   |");
        System.out.println("+------------------------------------------+--------------------------------+");
        try {
            java.util.Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                
                java.util.Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address) {
                        String name = iface.getDisplayName();
                        if (name.length() > 40) name = name.substring(0, 37) + "...";
                        System.out.printf("| %-40s | %-30s |\n", name, addr.getHostAddress());
                    }
                }
            }
        } catch (Exception e) {
            System.out.printf("| %-40s | %-30s |\n", "Error retrieving interfaces", e.getMessage());
        }
        System.out.println("+------------------------------------------+--------------------------------+");
    }

    private static class ClientHandler extends Thread {
        private Socket socket;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                DataInputStream dis = new DataInputStream(socket.getInputStream());
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream())
            ) {
                while (true) {
                    String cmdStr;
                    try {
                        cmdStr = dis.readUTF();
                    } catch (EOFException e) {
                        break; // Client disconnected gracefully
                    }

                    String[] parts = cmdStr.split(" ");
                    String cmd = parts[0].toUpperCase();

                    System.out.println("Received command: " + cmdStr);

                    if (cmd.equals("QUIT")) {
                        break;
                    } else if (cmd.equals("LIST")) {
                        handleList(dos);
                    } else if (cmd.equals("SIZE") && parts.length == 2) {
                        handleSize(parts[1], dos);
                    } else if (cmd.equals("GET") && parts.length == 3) {
                        handleGet(parts[1], Long.parseLong(parts[2]), dis, dos);
                    } else if (cmd.equals("PUT") && parts.length == 4) {
                        handlePut(parts[1], Long.parseLong(parts[2]), Long.parseLong(parts[3]), dis, dos);
                    } else {
                        dos.writeUTF("ERROR");
                        dos.writeUTF("Unknown command or invalid arguments");
                    }
                }
            } catch (IOException e) {
                System.out.println("Client error: " + e.getMessage());
            } finally {
                try {
                    socket.close();
                } catch (IOException e) { }
                System.out.println("Client disconnected.");
            }
        }

        private void handleList(DataOutputStream dos) throws IOException {
            File dir = new File(SERVER_DIR);
            File[] files = dir.listFiles();
            dos.writeUTF("OK");
            if (files != null) {
                dos.writeInt(files.length);
                for (File f : files) {
                    dos.writeUTF(f.getName());
                }
            } else {
                dos.writeInt(0);
            }
        }

        private void handleSize(String filename, DataOutputStream dos) throws IOException {
            File file = new File(SERVER_DIR, filename);
            dos.writeUTF("OK");
            if (file.exists() && file.isFile()) {
                dos.writeLong(file.length());
            } else {
                dos.writeLong(-1);
            }
        }

        private void handleGet(String filename, long offset, DataInputStream dis, DataOutputStream dos) throws IOException {
            File file = new File(SERVER_DIR, filename);
            if (!file.exists() || !file.isFile()) {
                dos.writeUTF("ERROR");
                dos.writeUTF("File not found");
                return;
            }

            long length = file.length() - offset;
            if (length < 0) length = 0;

            dos.writeUTF("OK");
            dos.writeLong(length);

            if (length > 0) {
                try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                    raf.seek(offset);
                    byte[] buffer = new byte[8192];
                    long remaining = length;
                    while (remaining > 0) {
                        int toRead = (int) Math.min(buffer.length, remaining);
                        int bytesRead = raf.read(buffer, 0, toRead);
                        if (bytesRead == -1) break;
                        dos.write(buffer, 0, bytesRead);
                        remaining -= bytesRead;
                    }
                }
            }
        }

        private void handlePut(String filename, long offset, long length, DataInputStream dis, DataOutputStream dos) throws IOException {
            File file = new File(SERVER_DIR, filename);
            dos.writeUTF("OK");

            try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
                raf.seek(offset);
                byte[] buffer = new byte[8192];
                long remaining = length;
                while (remaining > 0) {
                    int toRead = (int) Math.min(buffer.length, remaining);
                    int bytesRead = dis.read(buffer, 0, toRead);
                    if (bytesRead == -1) throw new EOFException("Unexpected end of stream");
                    raf.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                }
            }
            dos.writeUTF("DONE");
        }
    }
}

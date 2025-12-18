import java.io.*;
import java.net.*;

public class CommandClient {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 5000;

    public static void main(String[] args) {
        System.out.println("Connecting to server " + SERVER_HOST + ":" + SERVER_PORT);

        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader userIn = new BufferedReader(new InputStreamReader(System.in))) {

            System.out.println("Connected. Type commands. Type 'exit' to quit.");

            while (true) {
                System.out.print("> ");
                String userCommand = userIn.readLine();

                if (userCommand == null) {
                    System.out.println("No input. Closing connection...");
                    break;
                }

                if ("exit".equalsIgnoreCase(userCommand.trim())) {
                    serverOut.println("exit");
                    String response;
                    while ((response = serverIn.readLine()) != null) {
                        System.out.println(response);
                        if (response.startsWith("[Rejected]") || response.contains("Closing connection")) {
                            break;
                        }
                    }
                    break;
                }

                serverOut.println(userCommand);

                String response;
                while ((response = serverIn.readLine()) != null) {
                    System.out.println(response);
                    if (response.startsWith("[Process exited")
                            || response.startsWith("[Output truncated]")
                            || response.startsWith("[Rejected]")) {
                        break;
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}
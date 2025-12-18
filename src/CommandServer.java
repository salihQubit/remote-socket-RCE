import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.Pattern;

public class CommandServer {
    private static final int PORT = 5000;
    private static final int MAX_OUTPUT_LINES = 1000; // cap output to prevent flooding

    private static final Set<String> SAFE_COMMANDS = new HashSet<>(Arrays.asList(
            "whoami",
            "hostname",
            "date /T",   
            "ipconfig",  
            "netstat -an", 
            "dir"        
    ));

    private static final Pattern ECHO_SAFE_PATTERN =
            Pattern.compile("^\\s*echo\\s+[A-Za-z0-9 _.-]{1,200}\\s*$");

    private static final Pattern METACHAR_BLOCK =
            Pattern.compile("[;&|`$><*?~]");

private static final Pattern[] DENY_PATTERNS = new Pattern[] {
    // Windows destructive/admin
    Pattern.compile("(?i)^\\s*(del|format)\\b.*"),
    Pattern.compile("(?i)^\\s*reg\\s+(add|delete)\\b.*"),
    Pattern.compile("(?i)^\\s*net\\s+(user|localgroup)\\b.*"),

    // Download-and-execute / reverse shells
    Pattern.compile("(?i).*(wget|curl)\\b.*\\|\\s*(sh|bash)\\b.*"),
    Pattern.compile("(?i)^\\s*powershell\\b.*(Invoke-WebRequest|IWR)\\b.*"),
    Pattern.compile("(?i)^\\s*(nc|ncat|netcat)\\b.*"),
    Pattern.compile("(?i)^\\s*(python|bash)\\b.*-c\\b.*")
};

    public static void main(String[] args) {
        System.out.println("Secure Command Server started on port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                try (Socket clientSocket = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                     PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

                    System.out.println("Client connected: " + clientSocket.getInetAddress());

                    String command;
                    while ((command = in.readLine()) != null) {
                        String cmd = normalize(command);
                        System.out.println("Received: " + cmd);

                        if ("exit".equalsIgnoreCase(cmd)) {
                            out.println("Closing connection...");
                            out.println("[Rejected]");
                            break;
                        }

                        if (!isAllowed(cmd)) {
                            out.println("Command not allowed: This type of command cannot be executed remotely.");
                            out.println("[Rejected]");
                            continue;
                        }

                        ProcessBuilder pb = buildProcess(cmd);
                        pb.redirectErrorStream(true);

                        try {
                            Process process = pb.start();

                            try (BufferedReader processOutput =
                                         new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                                String line;
                                int lines = 0;
                                while ((line = processOutput.readLine()) != null) {
                                    out.println(line);
                                    lines++;
                                    if (lines >= MAX_OUTPUT_LINES) {
                                        out.println("[Output truncated]");
                                        break;
                                    }
                                }
                            }

                            int exitCode = process.waitFor(); // wait until process finishes naturally
                            out.println("[Process exited with code " + exitCode + "]");
                        } catch (IOException e) {
                            out.println("Error executing command: " + e.getMessage());
                            out.println("[Rejected]");
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            out.println("Error: execution interrupted.");
                            out.println("[Rejected]");
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Client connection error: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    private static String normalize(String cmd) {
        return cmd == null ? "" : cmd.trim();
    }

    private static boolean isAllowed(String cmd) {
        if (cmd.isEmpty()) return false;
        if (METACHAR_BLOCK.matcher(cmd).find()) return false;
        for (Pattern p : DENY_PATTERNS) {
            if (p.matcher(cmd).find()) return false;
        }
        if (SAFE_COMMANDS.contains(cmd)) return true;
        if (ECHO_SAFE_PATTERN.matcher(cmd).matches()) return true;
        return false;
    }

    private static ProcessBuilder buildProcess(String command) {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            return new ProcessBuilder("cmd.exe", "/c", command);
        } else {
            return new ProcessBuilder("bash", "-lc", command);
        }
    }
}
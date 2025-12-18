# This is just to simulate the remote code excution to the server
# name                           id                Section   Group
# Salahadin Sadik             UGR/35317/16            1        2


# Secure Java Socket Command Executor

This project is a simple client–server application written in Java that demonstrates how to safely execute system commands over a TCP socket connection. The focus here is on **security** — showing how to prevent Remote Code Execution (RCE) attacks while still allowing useful diagnostic commands.

---

## What it does
- Runs a server that listens on a TCP port.
- Accepts connections from a client program.
- Lets the client send commands like `whoami`, `hostname`, `date`, `dir`, or `ls -la`.
- Executes those commands on the server machine and sends the output back.
- Rejects anything dangerous (like `rm -rf /`, `del`, `format`, `net user`, `wget | sh`, etc.) with a clear message.

---

## Why it’s safe
- **Whitelist**: Only a small set of diagnostic commands are allowed.
- **Deny list**: Regex patterns block destructive or malicious commands (file deletion, disk formatting, reverse shells, etc.).
- **Input normalization**: Commands are trimmed and cleaned before validation.
- **Echo restriction**: Only allows `echo` with safe characters (letters, digits, space, dot, dash, underscore).
- **No leaks**: The server never reveals the whitelist to clients.
- **Markers**: Every response ends with either `[Process exited …]` or `[Rejected]` so the client never hangs.

---

## How to run it
1. Compile both files:
   javac CommandServer.java CommandClient.java
   java CommandServer
   then next
   on the other terminal
   java CommandClient
## example explanation
> whoami
serveruser
[Process exited with code 0]

> rm -rf /
Command not allowed: This type of command cannot be executed remotely.
[Rejected]

> exit
Closing connection...
[Rejected]
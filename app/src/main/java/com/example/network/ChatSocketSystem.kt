package com.example.network

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.model.ChatMessage
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

object ChatSocketSystem {
    private const val TAG = "ChatSocketSystem"
    private var serverSocket: ServerSocket? = null
    private var serverThread: Thread? = null
    private val clientHandlers = CopyOnWriteArrayList<ClientHandler>()
    var serverPort: Int = 9091
        private set

    @Synchronized
    fun startServer(): Int {
        if (serverSocket != null) {
            Log.d(TAG, "Server already running on port $serverPort")
            return serverPort
        }
        var port = 9091
        var attempts = 0
        while (attempts < 10) {
            try {
                serverSocket = ServerSocket(port)
                serverPort = port
                Log.d(TAG, "Server started successfully on port $port")
                break
            } catch (e: Exception) {
                Log.d(TAG, "Failed starting server on port $port, trying next...")
                port++
                attempts++
            }
        }

        serverThread = thread(start = true, name = "ChatServerThread") {
            try {
                while (serverSocket != null && !serverSocket!!.isClosed) {
                    val clientSocket = serverSocket?.accept() ?: break
                    Log.d(TAG, "New client socket connected: ${clientSocket.remoteSocketAddress}")
                    val handler = ClientHandler(clientSocket)
                    clientHandlers.add(handler)
                    handler.start()
                }
            } catch (e: Exception) {
                Log.d(TAG, "Server socket closed or error: ${e.message}")
            }
        }
        return serverPort
    }

    @Synchronized
    fun stopServer() {
        Log.d(TAG, "Stopping server...")
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing server socket", e)
        }
        serverSocket = null
        serverThread = null

        for (handler in clientHandlers) {
            handler.close()
        }
        clientHandlers.clear()
    }

    class ClientHandler(private val socket: Socket) : Thread("ClientHandler-${socket.port}") {
        private var reader: BufferedReader? = null
        private var writer: PrintWriter? = null

        override fun run() {
            try {
                reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                writer = PrintWriter(socket.getOutputStream(), true)

                while (true) {
                    val line = reader?.readLine() ?: break
                    Log.d(TAG, "Server received & broadcasting: $line")
                    broadcast(line)
                }
            } catch (e: Exception) {
                Log.d(TAG, "Client handler disconnected: ${e.message}")
            } finally {
                close()
            }
        }

        fun send(message: String) {
            thread {
                try {
                    writer?.println(message)
                } catch (e: Exception) {
                    Log.e(TAG, "Error writing to client socket", e)
                }
            }
        }

        fun close() {
            clientHandlers.remove(this)
            try {
                socket.close()
            } catch (e: Exception) {}
            try {
                reader?.close()
            } catch (e: Exception) {}
            try {
                writer?.close()
            } catch (e: Exception) {}
        }
    }

    fun broadcast(message: String) {
        for (handler in clientHandlers) {
            handler.send(message)
        }
    }

    // Message serialization and deserialization
    fun serialize(msg: ChatMessage): String {
        val escapedMsg = msg.message.replace("\\", "\\\\").replace("|", "\\p")
        val colorInt = msg.senderColor.toArgb()
        return "${msg.id}|${msg.senderName}|$colorInt|$escapedMsg|${msg.timestamp}"
    }

    fun deserialize(str: String): ChatMessage? {
        try {
            val parts = str.split("|")
            if (parts.size < 5) return null
            val id = parts[0]
            val senderName = parts[1]
            val colorInt = parts[2].toIntOrNull() ?: 0
            val escapedMsg = parts[3]
            val message = escapedMsg.replace("\\p", "|").replace("\\\\", "\\")
            val timestamp = parts[4].toLongOrNull() ?: System.currentTimeMillis()
            return ChatMessage(id, senderName, Color(colorInt), message, timestamp)
        } catch (e: Exception) {
            return null
        }
    }
}

class ChatSocketClient(
    private val host: String = "127.0.0.1",
    private val port: Int,
    private val onMessageReceived: (ChatMessage) -> Unit
) {
    private val TAG = "ChatSocketClient"
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null
    private var receiveThread: Thread? = null
    @Volatile
    private var isRunning = false

    fun connect() {
        if (isRunning) return
        isRunning = true

        receiveThread = thread(start = true, name = "ChatClientReceiveThread") {
            try {
                Log.d(TAG, "Connecting to socket server $host:$port...")
                // Give the server a tiny fraction of a second to bind in case of rapid start
                var connectedSocket: Socket? = null
                var attempt = 0
                while (attempt < 5 && isRunning) {
                    try {
                        connectedSocket = Socket(host, port)
                        break
                    } catch (e: Exception) {
                        attempt++
                        Thread.sleep(100)
                    }
                }
                if (connectedSocket == null) {
                    Log.e(TAG, "Could not connect to socket server after 5 attempts")
                    isRunning = false
                    return@thread
                }
                socket = connectedSocket
                writer = PrintWriter(socket!!.getOutputStream(), true)
                reader = BufferedReader(InputStreamReader(socket!!.getInputStream()))
                Log.d(TAG, "Connected to socket server successfully!")

                while (isRunning) {
                    val line = reader?.readLine() ?: break
                    Log.d(TAG, "Client received raw: $line")
                    val msg = ChatSocketSystem.deserialize(line)
                    if (msg != null) {
                        onMessageReceived(msg)
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Connection closed or error: ${e.message}")
            } finally {
                disconnect()
            }
        }
    }

    fun sendMessage(msg: ChatMessage) {
        thread {
            try {
                if (writer == null) {
                    Log.w(TAG, "Cannot send message, writer is null")
                    return@thread
                }
                val serialized = ChatSocketSystem.serialize(msg)
                Log.d(TAG, "Client sending: $serialized")
                writer?.println(serialized)
            } catch (e: Exception) {
                Log.e(TAG, "Error sending message", e)
            }
        }
    }

    fun disconnect() {
        if (!isRunning) return
        isRunning = false
        Log.d(TAG, "Disconnecting client...")
        try {
            socket?.close()
        } catch (e: Exception) {}
        try {
            reader?.close()
        } catch (e: Exception) {}
        try {
            writer?.close()
        } catch (e: Exception) {}
        socket = null
        reader = null
        writer = null
        receiveThread = null
    }
}

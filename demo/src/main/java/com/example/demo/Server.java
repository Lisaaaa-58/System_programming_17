package com.example.demo;// Server.java

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {
    private static final int PORT = 8189;
    private static CopyOnWriteArrayList<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        System.out.println("Сервер запущен...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (clients.size() < 2) {
                Socket socket = serverSocket.accept();
                System.out.println("Подключился клиент: " + socket);

                ClientHandler client = new ClientHandler(socket, "User" + (clients.size() + 1));
                clients.add(client);
                new Thread(client).start();

                if (clients.size() == 2) {
                    broadcastMessage("СЕРВЕР: Оба пользователя подключены. Чат начался!");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void broadcastMessage(String message) {
        System.out.println(message);
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        broadcastMessage("СЕРВЕР: " + client.getClientName() + " покинул чат");
    }
}

class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;
    private String clientName;

    public ClientHandler(Socket socket, String name) throws IOException {
        this.socket = socket;
        this.clientName = name;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"));
    }

    @Override
    public void run() {
        try {
            sendMessage("СЕРВЕР: Добро пожаловать в чат! Вы: " + clientName);
            sendMessage("СЕРВЕР: Ожидаем второго пользователя...");

            String message;
            while ((message = in.readLine()) != null) {
                String formattedMessage = clientName + ": " + message;
                Server.broadcastMessage(formattedMessage);
            }
        } catch (IOException e) {
            System.out.println("Ошибка клиента " + clientName + ": " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            Server.removeClient(this);
        }
    }

    public void sendMessage(String message) {
        try {
            out.write(message);
            out.newLine();
            out.flush();
        } catch (IOException e) {
            System.out.println("Ошибка отправки сообщения клиенту " + clientName + ": " + e.getMessage());
        }
    }

    public String getClientName() {
        return clientName;
    }
}
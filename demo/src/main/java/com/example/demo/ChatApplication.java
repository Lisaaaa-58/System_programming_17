package com.example.demo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.net.Socket;

public class ChatApplication extends JFrame implements ActionListener {
    private static final String HOST_NAME = "localhost";
    private static final int PORT_NUMBER = 8189;
    private static final int FRAME_WIDTH = 500;
    private static final int FRAME_HEIGHT = 400;

    private JTextArea messageDisplay;
    private JTextField textInput;
    private JButton submitButton;
    private BufferedWriter outputStream;
    private BufferedReader inputStream;
    private Socket connection;
    private boolean isConnected = false;

    public ChatApplication() {
        setupInterface();
        establishConnection();
    }

    private void setupInterface() {
        setTitle("Двухпользовательский чат");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setLocationRelativeTo(null);

        // Область отображения сообщений
        messageDisplay = new JTextArea();
        messageDisplay.setEditable(false);
        messageDisplay.setBackground(new Color(245, 245, 245));
        JScrollPane scrollContainer = new JScrollPane(messageDisplay);
        add(scrollContainer, BorderLayout.CENTER);

        // Панель управления вводом
        JPanel controlPanel = new JPanel(new BorderLayout());
        textInput = new JTextField();
        textInput.addActionListener(this);
        submitButton = new JButton("Отправить");
        submitButton.addActionListener(this);

        controlPanel.add(textInput, BorderLayout.CENTER);
        controlPanel.add(submitButton, BorderLayout.EAST);
        add(controlPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    private void establishConnection() {
        try {
            connection = new Socket(HOST_NAME, PORT_NUMBER);
            outputStream = new BufferedWriter(new OutputStreamWriter(connection.getOutputStream(), "UTF-8"));
            inputStream = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
            isConnected = true;

            // Запуск потока обработки входящих сообщений
            new Thread(new ServerMessageHandler()).start();

            showMessage("Соединение с сервером установлено");

        } catch (IOException ex) {
            showMessage("Не удалось подключиться: " + ex.getMessage());
            isConnected = false;
            // Блокируем возможность отправки сообщений
            textInput.setEnabled(false);
            submitButton.setEnabled(false);
        }
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        String userInput = textInput.getText().trim();
        if (!userInput.isEmpty() && isConnected) {
            transmitMessage(userInput);
            textInput.setText("");
        } else if (!isConnected) {
            showMessage("Нет соединения с сервером");
        }
    }

    private void transmitMessage(String text) {
        if (!isConnected || outputStream == null) {
            showMessage("Ошибка: нет соединения с сервером");
            return;
        }

        try {
            outputStream.write(text);
            outputStream.newLine();
            outputStream.flush();
        } catch (IOException ex) {
            showMessage("Ошибка передачи: " + ex.getMessage());
            isConnected = false;
        }
    }

    private void showMessage(String text) {
        SwingUtilities.invokeLater(() -> {
            messageDisplay.append(text + "\n");
            messageDisplay.setCaretPosition(messageDisplay.getDocument().getLength());
        });
    }

    private class ServerMessageHandler implements Runnable {
        @Override
        public void run() {
            try {
                String serverResponse;
                while ((serverResponse = inputStream.readLine()) != null) {
                    showMessage(serverResponse);
                }
            } catch (IOException ex) {
                showMessage("Разрыв соединения с сервером");
            } finally {
                isConnected = false;
                try {
                    if (connection != null) {
                        connection.close();
                    }
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
                // Блокируем интерфейс при разрыве соединения
                SwingUtilities.invokeLater(() -> {
                    textInput.setEnabled(false);
                    submitButton.setEnabled(false);
                });
            }
        }
    }

    public static void main(String[] arguments) {
        SwingUtilities.invokeLater(() -> {
            new ChatApplication();
        });
    }
}
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        try {
            Socket socket = new Socket("localhost", 8080);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            Scanner console = new Scanner(System.in);

            // Поток для чтения сообщений от сервера
            Thread readThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String serverMessage;
                        while ((serverMessage = in.readLine()) != null) {
                            System.out.println(serverMessage);
                        }
                    } catch (IOException e) {
                        System.out.println("Соединение с сервером разорвано.");
                    }
                }
            });
            readThread.start();

            // Основной поток читает с консоли и отправляет на сервер
            while (true) {
                String userMessage = console.nextLine();
                out.println(userMessage);
                if (userMessage.equalsIgnoreCase("/exitapp")) {
                    break;
                }
            }

            socket.close();
            console.close();
        } catch (IOException e) {
            System.out.println("Ошибка подключения к серверу: " + e.getMessage());
        }
    }
}

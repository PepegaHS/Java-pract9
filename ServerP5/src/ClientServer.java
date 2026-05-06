/// Server class
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashSet;
import java.util.Set;

public class ClientServer {
    // Порт, на котором будет работать сервер
    private static final int PORT = 12345;
    // Набор для хранения объектов PrintWriter, представляющих клиентов
    private static Set<PrintWriter> clientWriters = new HashSet<>();

    public static void main(String[] args) {
        System.out.println("Chat server started...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Бесконечный цикл для ожидания подключений клиентов
            while (true) {
                // Принимаем новое подключение и создаем новый поток для обработки клиента
                new ClientHandler(serverSocket.accept()).start();
            }
        } catch (IOException e) {
            // Обработка исключений, возникающих при работе с сетью
            e.printStackTrace();
        }
    }

    // Вложенный класс для обработки подключений клиентов
    private static class ClientHandler extends Thread {
        private Socket socket; // Сокет для общения с клиентом
        private PrintWriter out; // Для отправки сообщений клиенту
        private BufferedReader in; // Для получения сообщений от клиента

        public ClientHandler(Socket socket) {
            this.socket = socket; // Инициализация сокета
        }

        public void run() {
            try {
                // Создаем потоки ввода и вывода для общения с клиентом
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Синхронизируем доступ к набору клиентов и добавляем текущего клиента
                synchronized (clientWriters) {
                    clientWriters.add(out);
                }

                String message;
                // Читаем сообщения от клиента до тех пор, пока они не закончатся
                while ((message = in.readLine()) != null) {
                    System.out.println("Received: " + message); // Выводим полученное сообщение на консоль

                    Logger.log(message); // Серверный лог

                    broadcast(message); // Рассылаем сообщение всем клиентам
                }
            } catch (IOException e) {
                // Обработка исключений при работе с вводом-выводом
                e.printStackTrace();
            } finally {
                try {
                    socket.close(); // Закрываем сокет при завершении работы
                } catch (IOException e) {
                    e.printStackTrace(); // Обработка исключений при закрытии сокета
                }
                // Удаляем клиента из набора при отключении
                synchronized (clientWriters) {
                    clientWriters.remove(out);
                }
            }
        }

        // Метод для рассылки сообщения всем подключенным клиентам
        private void broadcast(String message) {
            synchronized (clientWriters) { // Синхронизация доступа к набору клиентов
                for (PrintWriter writer : clientWriters) {
                    writer.println(message); // Отправляем сообщение каждому клиенту
                }
            }
        }
    }
}
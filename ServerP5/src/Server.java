import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

public class Server {
    // Список всех подключенных клиентов
    private static ArrayList<ClientHandler> clients = new ArrayList<ClientHandler>();

    public static void main(String[] args) {
        try {
            ServerSocket serverSocket = new ServerSocket(8080);
            System.out.println("Сервер запущен на порту 8080...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Новый клиент подключился.");
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clients.add(clientHandler);
                clientHandler.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Рассылка сообщения всем клиентам, которые находятся в том же чате
    public static synchronized void broadcast(String message, String chatName) {
        for (int i = 0; i < clients.size(); i++) {
            ClientHandler client = clients.get(i);
            if (client.getCurrentChat() != null && client.getCurrentChat().equals(chatName)) {
                client.sendMessage(message);
            }
        }
    }

    // Удаление клиента из списка при отключении
    public static synchronized void removeClient(ClientHandler client) {
        clients.remove(client);
    }
}

class ClientHandler extends Thread {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String login;
    private String currentChat;
    private SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public String getCurrentChat() {
        return currentChat;
    }

    public void sendMessage(String message) {
        out.println(message);
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // 1. Авторизация или Регистрация
            while (true) {
                out.println("1. Войти");
                out.println("2. Зарегистрироваться");
                String choice = in.readLine();
                if (choice == null)
                    return;

                if (choice.equals("1")) {
                    out.println("Введите логин:");
                    String inputLogin = in.readLine();
                    out.println("Введите пароль:");
                    String inputPassword = in.readLine();

                    if (checkAuth(inputLogin, inputPassword)) {
                        this.login = inputLogin;
                        out.println("Успешный вход!");
                        break; // Выходим из цикла авторизации
                    } else {
                        out.println("Неверный логин или пароль.");
                    }
                } else if (choice.equals("2")) {
                    out.println("Введите новый логин:");
                    String inputLogin = in.readLine();
                    out.println("Введите новый пароль:");
                    String inputPassword = in.readLine();

                    if (registerUser(inputLogin, inputPassword)) {
                        this.login = inputLogin;
                        out.println("Регистрация успешна! Вы вошли в систему.");
                        break; // Выходим из цикла авторизации
                    } else {
                        out.println("Такой пользователь уже существует.");
                    }
                } else {
                    out.println("Неверный выбор.");
                }
            }

            // 2. Выбор чата
            while (true) {
                out.println("Выберите чат:");
                out.println("1. Канал 1");
                out.println("2. Канал 2");
                out.println("3. Канал 3");
                out.println("4. Личные сообщения");
                out.println("(Введите /exit, чтобы выйти из чата в это меню)");

                String chatChoice = in.readLine();
                if (chatChoice == null)
                    return;

                if (chatChoice.equals("1")) {
                    currentChat = "channel1_log.txt";
                } else if (chatChoice.equals("2")) {
                    currentChat = "channel2_log.txt";
                } else if (chatChoice.equals("3")) {
                    currentChat = "channel3_log.txt";
                } else if (chatChoice.equals("4")) {
                    out.println("Введите логин пользователя, которому хотите написать:");
                    String targetUser = in.readLine();
                    // Чтобы файл был общим для двух пользователей, сортируем их имена по алфавиту
                    if (this.login.compareTo(targetUser) < 0) {
                        currentChat = "private_" + this.login + "_" + targetUser + ".txt";
                    } else {
                        currentChat = "private_" + targetUser + "_" + this.login + ".txt";
                    }
                } else {
                    out.println("Неверный выбор.");
                    continue;
                }

                out.println("Вы подключились к чату: " + currentChat);
                out.println("--- История сообщений за последние 3 дня ---");
                sendHistory(currentChat);
                out.println("--------------------------------------------");

                // 3. Чтение сообщений от клиента
                while (true) {
                    String message = in.readLine();
                    if (message == null)
                        return;

                    if (message.equals("/exit")) {
                        currentChat = null; // Выходим из текущего чата
                        break; // Возвращаемся в меню выбора чата
                    }

                    // Формирование строки сообщения
                    String dateStr = sdf.format(new Date());
                    String fullMessage = "[" + this.login + "] [" + dateStr + "]: " + message;

                    // Сохранение в файл
                    saveMessageToFile(currentChat, fullMessage);

                    // Рассылка другим клиентам
                    Server.broadcast(fullMessage, currentChat);
                }
            }
        } catch (IOException e) {
            System.out.println("Клиент " + login + " отключился.");
        } finally {
            Server.removeClient(this);
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private boolean checkAuth(String l, String p) {
        synchronized (ClientHandler.class) {
            try {
                File file = new File("users.txt");
                if (!file.exists())
                    return false;

                BufferedReader br = new BufferedReader(new FileReader(file));
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(":");
                    if (parts.length == 2) {
                        if (parts[0].equals(l) && parts[1].equals(p)) {
                            br.close();
                            return true;
                        }
                    }
                }
                br.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            return false;
        }
    }

    private boolean registerUser(String l, String p) {
        synchronized (ClientHandler.class) {
            try {
                File file = new File("users.txt");
                if (!file.exists()) {
                    file.createNewFile();
                }

                BufferedReader br = new BufferedReader(new FileReader(file));
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(":");
                    if (parts.length > 0 && parts[0].equals(l)) {
                        br.close();
                        return false; // Логин уже занят
                    }
                }
                br.close();

                PrintWriter pw = new PrintWriter(new FileWriter(file, true));
                pw.println(l + ":" + p);
                pw.close();
                return true;
            } catch (IOException e) {
                e.printStackTrace();
            }
            return false;
        }
    }

    private void saveMessageToFile(String filename, String message) {
        synchronized (ClientHandler.class) {
            try {
                File file = new File(filename);
                if (!file.exists()) {
                    file.createNewFile();
                }
                PrintWriter pw = new PrintWriter(new FileWriter(file, true));
                pw.println(message);
                pw.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void sendHistory(String filename) {
        synchronized (ClientHandler.class) {
            try {
                File file = new File(filename);
                if (!file.exists())
                    return;

                BufferedReader br = new BufferedReader(new FileReader(file));
                String line;
                long threeDaysInMillis = 3L * 24 * 60 * 60 * 1000;
                long currentTime = System.currentTimeMillis();

                while ((line = br.readLine()) != null) {
                    int startBracket = line.indexOf("] [");
                    int endBracket = line.indexOf("]: ");

                    if (startBracket != -1 && endBracket != -1) {
                        String dateStr = line.substring(startBracket + 3, endBracket);
                        try {
                            Date msgDate = sdf.parse(dateStr);
                            // Если сообщение отправлено за последние 3 дня
                            if ((currentTime - msgDate.getTime()) <= threeDaysInMillis) {
                                out.println(line);
                            }
                        } catch (Exception e) {
                            // Если не удалось разобрать дату, выводим на всякий случай
                            out.println(line);
                        }
                    } else {
                        // Системные или неправильно отформатированные строки тоже выводим
                        out.println(line);
                    }
                }
                br.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}

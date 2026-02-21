package org.example;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.io.InputStream;
import java.util.*;

public class BookingBot extends TelegramLongPollingBot {
    private final Properties props = new Properties();
    private final Database db;
    private FootballGame currentGame;
    private static final String CURRENT_GAME_ID = "zhilino_current";
    private Long adminId;
    private Map<Long, String> userNames = new HashMap<>();
    private Map<Long, Boolean> rulesAccepted = new HashMap<>();
    private Map<Long, String> waitingFor = new HashMap<>();

    // Номер для перевода (можно менять через админку)
    private String paymentPhone = "+7 (XXX) XXX-XX-XX"; // Замени на реальный номер

    public BookingBot() {
        try (InputStream in = BookingBot.class.getClassLoader().getResourceAsStream("app.properties")) {
            if (in == null) throw new RuntimeException("Не найден app.properties");
            props.load(in);
            this.adminId = Long.parseLong(props.getProperty("admin.ids").split(",")[0]);
            this.db = new Database();
            loadOrCreateGame();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void loadOrCreateGame() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY);
        cal.set(Calendar.HOUR_OF_DAY, 22);
        cal.set(Calendar.MINUTE, 0);
        if (cal.getTime().before(new Date())) {
            cal.add(Calendar.WEEK_OF_YEAR, 1);
        }
        currentGame = new FootballGame("Жилино", cal.getTime(), 22, 0);
    }

    @Override
    public String getBotUsername() {
        return System.getenv("BOT_USERNAME");
    }

    @Override
    public String getBotToken() {
        return System.getenv("BOT_TOKEN");
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            Long chatId = update.getMessage().getChatId();
            String text = update.getMessage().getText();

            if (waitingFor.containsKey(chatId)) {
                handleWaitingInput(chatId, text);
                return;
            }

            if (!rulesAccepted.getOrDefault(chatId, false) && !text.equals("✅ Принимаю правила")) {
                sendRules(chatId);
                return;
            }

            switch (text) {
                case "/start":
                    sendRules(chatId);
                    break;
                case "✅ Принимаю правила":
                    rulesAccepted.put(chatId, true);
                    sendMessageWithButtons(chatId, "Отлично! Выбери действие:", getMainMenu());
                    break;
                case "🏠 Главное меню":
                    sendMessageWithButtons(chatId, "Главное меню:", getMainMenu());
                    break;
                case "📝 Записаться":
                    handleJoin(chatId);
                    break;
                case "❌ Отменить запись":
                    handleCancel(chatId);
                    break;
                case "📋 Список игроков":
                    handleList(chatId);
                    break;
                case "✅ Я приду":
                    handleConfirm(chatId);
                    break;
                case "💰 Оплатил":
                    handlePayment(chatId);
                    break;
                case "⚙️ Админ панель":
                    if (chatId.equals(adminId)) {
                        sendAdminPanel(chatId);
                    } else {
                        sendMessage(chatId, "⛔ Только для админа");
                    }
                    break;
                case "🔙 Выйти из админки":
                    sendMessageWithButtons(chatId, "Главное меню:", getMainMenu());
                    break;
                case "📅 Новая игра":
                    if (chatId.equals(adminId)) {
                        waitingFor.put(chatId, "newgame_date");
                        sendMessage(chatId, "Введи дату игры (например: 25.02 22:00):");
                    }
                    break;
                case "💳 Изменить номер для оплаты":
                    if (chatId.equals(adminId)) {
                        waitingFor.put(chatId, "change_phone");
                        sendMessage(chatId, "Введи новый номер для перевода:");
                    }
                    break;
                case "📢 Рассылка":
                    if (chatId.equals(adminId)) {
                        waitingFor.put(chatId, "broadcast");
                        sendMessage(chatId, "Введи сообщение для всех:");
                    }
                    break;
                case "🗑 Очистить список":
                    if (chatId.equals(adminId)) {
                        currentGame = new FootballGame("Жилино", new Date(), 22, 0);
                        broadcastToAll("🗑 Список очищен админом");
                        sendMessage(chatId, "✅ Список очищен");
                    }
                    break;
                default:
                    sendMessageWithButtons(chatId, "Выбери действие:", getMainMenu());
            }
        }
    }

    private void sendRules(Long chatId) {
        String rules = "☪️ *Всем Саламалейкум!*\n\n" +
                "*Правила группы:*\n\n" +
                "1️⃣ Играем *аккуратно* — ноги наш хлеб! Без зла и ярости, контакт есть, но уважительно.\n\n" +
                "2️⃣ *Оплата заранее* по возможности. Если снимаешься за 2 часа — оплачиваешь замене.\n\n" +
                "3️⃣ *Не опаздываем!* Каждая минута оплачена. Из-за опозданий меньше матчей.\n\n" +
                "4️⃣ *Без алкоголя и наркотиков* — жёстко не допускается.\n\n" +
                "5️⃣ Пишем *реальные имена*, не клички.\n\n" +
                "6️⃣ Играют *первые 15 человек*. Резерв самостоятельно. Кто не придёт — замена из резерва.\n\n" +
                "7️⃣ На игру не допускается человек в состоянии алкогольного или наркотического опьянения.\n\n" +
                "_На уважении)_";

        ReplyKeyboardMarkup keyboard = new ReplyKeyboardMarkup();
        keyboard.setResizeKeyboard(true);
        List<KeyboardRow> rows = new ArrayList<>();
        KeyboardRow row = new KeyboardRow();
        row.add(new KeyboardButton("✅ Принимаю правила"));
        rows.add(row);
        keyboard.setKeyboard(rows);

        sendMessageWithButtons(chatId, rules, keyboard);
    }

    private void handleWaitingInput(Long chatId, String text) {
        String waiting = waitingFor.get(chatId);

        if (waiting.equals("name")) {
            userNames.put(chatId, text);
            waitingFor.remove(chatId);
            processJoin(chatId, text);
        } else if (waiting.equals("newgame_date") && chatId.equals(adminId)) {
            waitingFor.remove(chatId);
            createNewGame(text);
            sendMessage(chatId, "✅ Новая игра создана!");
        } else if (waiting.equals("change_phone") && chatId.equals(adminId)) {
            paymentPhone = text;
            waitingFor.remove(chatId);
            sendMessage(chatId, "✅ Номер обновлён: " + paymentPhone);
        } else if (waiting.equals("broadcast") && chatId.equals(adminId)) {
            waitingFor.remove(chatId);
            broadcastToAll("📢 *Сообщение от админа:*\n\n" + text);
            sendMessage(chatId, "✅ Рассылка отправлена");
        }
    }

    private void createNewGame(String dateText) {
        try {
            String[] parts = dateText.split(" ");
            String[] dateParts = parts[0].split("\\.");
            String[] timeParts = parts[1].split(":");

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_MONTH, Integer.parseInt(dateParts[0]));
            cal.set(Calendar.MONTH, Integer.parseInt(dateParts[1]) - 1);
            cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(timeParts[0]));
            cal.set(Calendar.MINUTE, Integer.parseInt(timeParts[1]));

            currentGame = new FootballGame("Жилино", cal.getTime(),
                    Integer.parseInt(timeParts[0]), Integer.parseInt(timeParts[1]));
        } catch (Exception e) {
            createDefaultGame();
        }
    }

    private void createDefaultGame() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY);
        cal.set(Calendar.HOUR_OF_DAY, 22);
        cal.set(Calendar.MINUTE, 0);
        if (cal.getTime().before(new Date())) {
            cal.add(Calendar.WEEK_OF_YEAR, 1);
        }
        currentGame = new FootballGame("Жилино", cal.getTime(), 22, 0);
    }

    private void handleJoin(Long chatId) {
        if (currentGame.getMainList().containsKey(chatId) ||
                currentGame.getReserveList().containsKey(chatId)) {
            sendMessageWithButtons(chatId, "⚠️ Ты уже записан!", getMainMenu());
            return;
        }

        String savedName = userNames.get(chatId);
        if (savedName != null) {
            processJoin(chatId, savedName);
        } else {
            waitingFor.put(chatId, "name");
            sendMessage(chatId, "✏️ Напиши своё имя:");
        }
    }

    private void processJoin(Long chatId, String name) {
        String result = currentGame.addPlayer(chatId, name);
        sendMessageWithButtons(chatId, result, getMainMenu());

        if (result.contains("✅")) {
            broadcastUpdate("🎉 " + name + " записался на игру!");
        }
    }

    private void handleCancel(Long chatId) {
        String name = getPlayerName(chatId);
        String result = currentGame.removePlayer(chatId);
        sendMessageWithButtons(chatId, result, getMainMenu());

        if (result.contains("🎉")) {
            broadcastUpdate("❌ " + name + " отменил. Кто-то из резерва поднялся!");
        }
    }

    private void handleList(Long chatId) {
        String list = currentGame.getFormattedList() +
                "\n\n💳 *Для оплаты:* " + paymentPhone;
        sendMessageWithButtons(chatId, list, getMainMenu());
    }

    private void handleConfirm(Long chatId) {
        String result = currentGame.confirmPlayer(chatId);
        sendMessageWithButtons(chatId, result + "\n\n💳 Номер для оплаты: " + paymentPhone, getMainMenu());
    }

    private void handlePayment(Long chatId) {
        String result = currentGame.togglePayment(chatId);
        sendMessageWithButtons(chatId, result, getMainMenu());
    }

    private void sendAdminPanel(Long chatId) {
        String text = "⚙️ *Админ панель*\n\n" +
                "📅 Игра: " + currentGame.getGameInfo() + "\n" +
                "👥 Записано: " + currentGame.getMainList().size() + "/15\n" +
                "💳 Номер для оплаты: " + paymentPhone;

        ReplyKeyboardMarkup keyboard = new ReplyKeyboardMarkup();
        keyboard.setResizeKeyboard(true);
        List<KeyboardRow> rows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("📅 Новая игра"));
        row1.add(new KeyboardButton("💳 Изменить номер для оплаты"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton("📢 Рассылка"));
        row2.add(new KeyboardButton("🗑 Очистить список"));

        KeyboardRow row3 = new KeyboardRow();
        row3.add(new KeyboardButton("🔙 Выйти из админки"));

        rows.add(row1);
        rows.add(row2);
        rows.add(row3);
        keyboard.setKeyboard(rows);

        sendMessageWithButtons(chatId, text, keyboard);
    }

    private String getPlayerName(Long chatId) {
        if (currentGame.getMainList().containsKey(chatId)) {
            return currentGame.getMainList().get(chatId).getName();
        }
        if (currentGame.getReserveList().containsKey(chatId)) {
            return currentGame.getReserveList().get(chatId).getName();
        }
        return "Игрок";
    }

    private void broadcastUpdate(String action) {
        String message = action + "\n\n" + currentGame.getFormattedList();
        Set<Long> allPlayers = new HashSet<>();
        allPlayers.addAll(currentGame.getMainList().keySet());
        allPlayers.addAll(currentGame.getReserveList().keySet());

        for (Long playerId : allPlayers) {
            sendMessageWithButtons(playerId, message, getMainMenu());
        }
    }

    private void broadcastToAll(String message) {
        Set<Long> allPlayers = new HashSet<>();
        allPlayers.addAll(currentGame.getMainList().keySet());
        allPlayers.addAll(currentGame.getReserveList().keySet());

        for (Long playerId : allPlayers) {
            sendMessageWithButtons(playerId, message, getMainMenu());
        }
    }

    private ReplyKeyboardMarkup getMainMenu() {
        ReplyKeyboardMarkup keyboard = new ReplyKeyboardMarkup();
        keyboard.setResizeKeyboard(true);
        keyboard.setOneTimeKeyboard(false);

        List<KeyboardRow> rows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("📝 Записаться"));
        row1.add(new KeyboardButton("❌ Отменить запись"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton("📋 Список игроков"));
        row2.add(new KeyboardButton("✅ Я приду"));

        KeyboardRow row3 = new KeyboardRow();
        row3.add(new KeyboardButton("💰 Оплатил"));
        row3.add(new KeyboardButton("🏠 Главное меню"));

        KeyboardRow row4 = new KeyboardRow();
        row4.add(new KeyboardButton("⚙️ Админ панель"));

        rows.add(row1);
        rows.add(row2);
        rows.add(row3);
        rows.add(row4);

        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private void sendMessage(Long chatId, String text) {
        try {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText(text);
            message.setParseMode("Markdown");
            execute(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendMessageWithButtons(Long chatId, String text, ReplyKeyboardMarkup keyboard) {
        try {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText(text);
            message.setParseMode("Markdown");
            message.setReplyMarkup(keyboard);
            execute(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
package org.example;

import java.text.SimpleDateFormat;
import java.util.*;

public class FootballGame {
    private final String location;
    private final Date date;
    private final int hour;
    private final int minute;

    private final LinkedHashMap<Long, Player> mainList = new LinkedHashMap<>();
    private final LinkedHashMap<Long, Player> reserveList = new LinkedHashMap<>();
    private Long lastPromotedId = null;

    private static final int MAX_PLAYERS = 15;

    public FootballGame(String location, Date date, int hour, int minute) {
        this.location = location;
        this.date = date;
        this.hour = hour;
        this.minute = minute;
    }

    public String addPlayer(Long chatId, String name) {
        if (mainList.containsKey(chatId)) {
            return "⚠️ Ты уже в основном списке! Место: " + getPlayerPosition(chatId);
        }
        if (reserveList.containsKey(chatId)) {
            return "⚠️ Ты уже в резерве!";
        }

        Player player = new Player(chatId, name);
        int currentMainSize = mainList.size();

        if (currentMainSize < MAX_PLAYERS) {
            mainList.put(chatId, player);
            return formatSuccessMessage(player, currentMainSize + 1);
        } else {
            reserveList.put(chatId, player);
            return "⏳ *Резерв*\nМесто: " + (reserveList.size()) + "\nЖди, если кто-то отменится.";
        }
    }

    private String formatSuccessMessage(Player player, int position) {
        StringBuilder sb = new StringBuilder();
        sb.append("✅ *Записан!*\n\n");
        sb.append("📍 Место: ").append(position).append("/").append(MAX_PLAYERS).append("\n");
        sb.append("🏟 ").append(location).append("\n");
        sb.append("🕐 ").append(formatTime()).append("\n\n");
        sb.append("💳 Статус: ").append(player.getPaymentStatus()).append("\n\n");
        sb.append("Не забудь оплатить до игры!\n");
        sb.append("Нажми ✅ *Я приду* чтобы подтвердить участие");
        return sb.toString();
    }

    public String removePlayer(Long chatId) {
        if (mainList.containsKey(chatId)) {
            String name = mainList.get(chatId).getName();
            mainList.remove(chatId);

            if (!reserveList.isEmpty()) {
                Map.Entry<Long, Player> firstReserve = reserveList.entrySet().iterator().next();
                reserveList.remove(firstReserve.getKey());
                mainList.put(firstReserve.getKey(), firstReserve.getValue());
                lastPromotedId = firstReserve.getKey();

                return "❌ Отменено\n🎉 " + firstReserve.getValue().getName() + " из резерва!";
            }

            return "❌ Отменено. Ты удалён из списка.";
        } else if (reserveList.containsKey(chatId)) {
            reserveList.remove(chatId);
            return "❌ Отменено. Ты удалён из резерва.";
        }
        return "⚠️ Ты не был записан.";
    }

    public String confirmPlayer(Long chatId) {
        if (mainList.containsKey(chatId)) {
            Player player = mainList.get(chatId);
            player.setConfirmed(true);
            return "✅ Подтверждено!\n\n" + player.getName() +
                    "\n💳 " + player.getPaymentStatus() +
                    "\n\nКогда оплатишь — нажми 💰 *Оплатил*";
        }
        return "⚠️ Сначала запишись в основной список.";
    }

    public String togglePayment(Long chatId) {
        if (mainList.containsKey(chatId)) {
            Player player = mainList.get(chatId);
            player.setPaid(!player.isPaid());
            return "💰 " + player.getName() + "\nСтатус: " + player.getPaymentStatus();
        }
        return "⚠️ Ты не в основном списке.";
    }

    public String getFormattedList() {
        StringBuilder sb = new StringBuilder();
        sb.append("⚽ *Жилино | ").append(formatDate()).append(" ").append(formatTime()).append("*\n\n");

        sb.append("*Основной список:*\n");
        if (mainList.isEmpty()) {
            sb.append("Пусто\n");
        } else {
            int i = 1;
            for (Player player : mainList.values()) {
                String confirm = player.isConfirmed() ? "✅" : "⏳";
                String paid = player.isPaid() ? "💰" : "❌";
                sb.append(String.format("%d. %s %s %s\n", i, player.getName(), confirm, paid));
                i++;
            }
        }

        if (!reserveList.isEmpty()) {
            sb.append("\n*Резерв:*\n");
            int i = 1;
            for (Player player : reserveList.values()) {
                sb.append(i).append(". ").append(player.getName()).append("\n");
                i++;
            }
        }

        int freeSlots = MAX_PLAYERS - mainList.size();
        sb.append(String.format("\n_Свободно: %d из %d_", freeSlots, MAX_PLAYERS));

        return sb.toString();
    }

    public String getGameInfo() {
        return formatDate() + " " + formatTime();
    }

    public int getPlayerPosition(Long chatId) {
        int pos = 1;
        for (Long id : mainList.keySet()) {
            if (id.equals(chatId)) return pos;
            pos++;
        }
        return -1;
    }

    public Map.Entry<Long, String> getLastPromoted() {
        if (lastPromotedId != null && mainList.containsKey(lastPromotedId)) {
            Player p = mainList.get(lastPromotedId);
            return new AbstractMap.SimpleEntry<>(lastPromotedId, p.getName());
        }
        return null;
    }

    private String formatDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
        return sdf.format(date);
    }

    private String formatTime() {
        return String.format("%02d:%02d", hour, minute);
    }

    // Геттеры
    public Map<Long, Player> getMainList() { return mainList; }
    public Map<Long, Player> getReserveList() { return reserveList; }
    public String getLocation() { return location; }
    public Date getDate() { return date; }
    public int getHour() { return hour; }
    public int getMinute() { return minute; }

    public static class Player {
        private final Long chatId;
        private final String name;
        private boolean confirmed;
        private boolean paid;

        public Player(Long chatId, String name) {
            this.chatId = chatId;
            this.name = name;
            this.confirmed = false;
            this.paid = false;
        }

        public String getName() { return name; }
        public boolean isConfirmed() { return confirmed; }
        public void setConfirmed(boolean confirmed) { this.confirmed = confirmed; }
        public boolean isPaid() { return paid; }
        public void setPaid(boolean paid) { this.paid = paid; }

        public String getPaymentStatus() {
            if (paid) return "💰 Оплачено";
            if (confirmed) return "✅ Подтверждено (ожидает оплаты)";
            return "⏳ Не подтверждено";
        }
    }
}
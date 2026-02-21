package org.example;

import java.sql.*;
import java.util.*;

public class Database {
    private static final String DB_URL = "jdbc:sqlite:booking_bot.db";
    private Connection conn;

    public Database() {
        try {
            conn = DriverManager.getConnection(DB_URL);
            createTables();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        String gamesTable = "CREATE TABLE IF NOT EXISTS games (" +
                "id TEXT PRIMARY KEY," +
                "location TEXT," +
                "game_date INTEGER," +
                "hour INTEGER," +
                "minute INTEGER" +
                ")";

        String playersTable = "CREATE TABLE IF NOT EXISTS players (" +
                "chat_id INTEGER," +
                "game_id TEXT," +
                "name TEXT," +
                "is_main INTEGER," +
                "position INTEGER," +
                "confirmed INTEGER," +
                "paid INTEGER," +
                "PRIMARY KEY (chat_id, game_id)" +
                ")";

        Statement stmt = conn.createStatement();
        stmt.execute(gamesTable);
        stmt.execute(playersTable);
        stmt.close();
    }

    // Сохранить игру
    public void saveGame(String gameId, FootballGame game) {
        try {
            String sql = "INSERT OR REPLACE INTO games (id, location, game_date, hour, minute) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, gameId);
            pstmt.setString(2, game.getLocation());
            pstmt.setLong(3, game.getDate().getTime());
            pstmt.setInt(4, game.getHour());
            pstmt.setInt(5, game.getMinute());
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Сохранить игрока (без VIP)
    public void savePlayer(String gameId, Long chatId, String name, boolean isMain, int position, boolean confirmed, boolean paid) {
        try {
            String sql = "INSERT OR REPLACE INTO players (chat_id, game_id, name, is_main, position, confirmed, paid) VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, chatId);
            pstmt.setString(2, gameId);
            pstmt.setString(3, name);
            pstmt.setInt(4, isMain ? 1 : 0);
            pstmt.setInt(5, position);
            pstmt.setInt(6, confirmed ? 1 : 0);
            pstmt.setInt(7, paid ? 1 : 0);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Удалить игрока
    public void removePlayer(String gameId, Long chatId) {
        try {
            String sql = "DELETE FROM players WHERE chat_id = ? AND game_id = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, chatId);
            pstmt.setString(2, gameId);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Загрузить игроков (без VIP)
    public Map<Long, FootballGame.Player> loadPlayers(String gameId, boolean mainList) {
        Map<Long, FootballGame.Player> players = new LinkedHashMap<>();
        try {
            String sql = "SELECT * FROM players WHERE game_id = ? AND is_main = ? ORDER BY position";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, gameId);
            pstmt.setInt(2, mainList ? 1 : 0);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Long chatId = rs.getLong("chat_id");
                String name = rs.getString("name");
                boolean confirmed = rs.getInt("confirmed") == 1;
                boolean paid = rs.getInt("paid") == 1;

                FootballGame.Player player = new FootballGame.Player(chatId, name);
                if (confirmed) player.setConfirmed(true);
                if (paid) player.setPaid(true);
                players.put(chatId, player);
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return players;
    }

    // Получить имя пользователя
    public String getUserName(Long chatId) {
        try {
            String sql = "SELECT name FROM players WHERE chat_id = ? LIMIT 1";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, chatId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String name = rs.getString("name");
                rs.close();
                pstmt.close();
                return name;
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void close() {
        try {
            if (conn != null) conn.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
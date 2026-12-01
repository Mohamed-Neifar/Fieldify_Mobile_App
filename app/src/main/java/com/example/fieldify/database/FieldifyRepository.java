package com.example.fieldify.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.fieldify.model.Sport;
import com.example.fieldify.model.User;
import com.example.fieldify.model.Terrain;
import com.example.fieldify.model.Reservation;
import com.example.fieldify.model.Invitation;
import com.example.fieldify.model.Notification;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FieldifyRepository {

    private static FieldifyRepository instance;
    private final FieldifyDatabaseHelper dbHelper;

    private FieldifyRepository(Context context) {
        dbHelper = new FieldifyDatabaseHelper(context.getApplicationContext());
    }

    public static synchronized FieldifyRepository getInstance(Context context) {
        if (instance == null) {
            instance = new FieldifyRepository(context);
        }
        return instance;
    }

    // --- Users ---
    
    public User getUserById(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        User user = null;
        if (cursor.moveToFirst()) {
            user = extractUserFromCursor(cursor);
        }
        cursor.close();
        return user;
    }

    public void updateUserProfile(long id, String name, String phone, String profileImageUri) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("phone", phone);
        if (profileImageUri != null) {
            cv.put("profile_image_uri", profileImageUri);
        }
        db.update("users", cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE email = ?", new String[]{email});
        User user = null;
        if (cursor.moveToFirst()) {
            user = extractUserFromCursor(cursor);
        }
        cursor.close();
        return user;
    }

    public User authenticateUser(String email, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE email = ? AND password = ?", new String[]{email, password});
        User user = null;
        if (cursor.moveToFirst()) {
            user = extractUserFromCursor(cursor);
        }
        cursor.close();
        return user;
    }

    private User extractUserFromCursor(Cursor cursor) {
        String profileImg = null;
        int profileIdx = cursor.getColumnIndex("profile_image_uri");
        if (profileIdx != -1) {
            profileImg = cursor.getString(profileIdx);
        }
        return new User(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("email")),
                cursor.getString(cursor.getColumnIndexOrThrow("password")),
                cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                cursor.getString(cursor.getColumnIndexOrThrow("role")),
                profileImg,
                cursor.getInt(cursor.getColumnIndexOrThrow("verified")) == 1
        );
    }

    public long registerUser(String name, String email, String password, String phone, String role) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("email", email);
        cv.put("password", password);
        cv.put("phone", phone);
        cv.put("role", role);
        cv.put("verified", 1);
        return db.insert("users", null, cv);
    }

    public List<User> getPlayersExcept(long currentUserId) {
        List<User> players = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE role = 'PLAYER' AND id != ?", new String[]{String.valueOf(currentUserId)});
        while (cursor.moveToNext()) {
            players.add(extractUserFromCursor(cursor));
        }
        cursor.close();
        return players;
    }

    // --- Sports ---
    public List<Sport> getSports() {
        List<Sport> sports = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM sports", null);
        while (cursor.moveToNext()) {
            sports.add(new Sport(
                    cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    cursor.getString(cursor.getColumnIndexOrThrow("icon"))
            ));
        }
        cursor.close();
        return sports;
    }

    // --- Terrains ---

    private Terrain cursorToTerrain(Cursor cursor, long currentUserId) {
        Terrain t = new Terrain();
        t.setId(String.valueOf(cursor.getLong(cursor.getColumnIndexOrThrow("id"))));
        t.setCategory(cursor.getString(cursor.getColumnIndexOrThrow("sport_name")));
        t.setName(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        t.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
        t.setAddress(cursor.getString(cursor.getColumnIndexOrThrow("address")));
        t.setZone(cursor.getString(cursor.getColumnIndexOrThrow("city")));
        t.setPricePerHour(cursor.getDouble(cursor.getColumnIndexOrThrow("price_per_hour")));
        t.setRating(cursor.getDouble(cursor.getColumnIndexOrThrow("rating")));
        
        int latIdx = cursor.getColumnIndex("latitude");
        if (latIdx != -1 && !cursor.isNull(latIdx)) t.setLatitude(cursor.getDouble(latIdx));
        
        int lngIdx = cursor.getColumnIndex("longitude");
        if (lngIdx != -1 && !cursor.isNull(lngIdx)) t.setLongitude(cursor.getDouble(lngIdx));

        String equipStr = cursor.getString(cursor.getColumnIndexOrThrow("equipments"));
        t.setEquipments(equipStr != null && !equipStr.isEmpty() ? Arrays.asList(equipStr.split(",")) : new ArrayList<>());

        String imgStr = cursor.getString(cursor.getColumnIndexOrThrow("images"));
        t.setImageUrls(imgStr != null && !imgStr.isEmpty() ? Arrays.asList(imgStr.split("\\|\\|")) : new ArrayList<>());

        if (currentUserId > 0) {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor favCur = db.rawQuery("SELECT 1 FROM favorites WHERE user_id = ? AND terrain_id = ?",
                    new String[]{String.valueOf(currentUserId), t.getId()});
            t.setFavorite(favCur.getCount() > 0);
            favCur.close();
        } else {
            t.setFavorite(false);
        }

        return t;
    }

    public List<Terrain> getActiveTerrains(long currentUserId) {
        List<Terrain> terrains = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM terrains WHERE active = 1", null);
        while (cursor.moveToNext()) {
            terrains.add(cursorToTerrain(cursor, currentUserId));
        }
        cursor.close();
        return terrains;
    }

    public List<Terrain> filterTerrains(String category, String searchQuery, double maxPrice, String zone, long currentUserId) {
        List<Terrain> terrains = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        StringBuilder query = new StringBuilder("SELECT * FROM terrains WHERE active = 1");
        List<String> args = new ArrayList<>();

        if (category != null && !category.isEmpty() && !category.equalsIgnoreCase("Tous")) {
            query.append(" AND sport_name = ?");
            args.add(category);
        }

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            query.append(" AND (LOWER(name) LIKE ? OR LOWER(city) LIKE ?)");
            args.add("%" + searchQuery.toLowerCase() + "%");
            args.add("%" + searchQuery.toLowerCase() + "%");
        }

        if (maxPrice > 0) {
            query.append(" AND price_per_hour <= ?");
            args.add(String.valueOf(maxPrice));
        }

        if (zone != null && !zone.isEmpty() && !zone.equalsIgnoreCase("Toutes")) {
            query.append(" AND LOWER(city) LIKE ?");
            args.add("%" + zone.toLowerCase() + "%");
        }

        Cursor cursor = db.rawQuery(query.toString(), args.toArray(new String[0]));
        while (cursor.moveToNext()) {
            terrains.add(cursorToTerrain(cursor, currentUserId));
        }
        cursor.close();
        return terrains;
    }

    public Terrain getTerrainById(long id, long currentUserId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM terrains WHERE id = ?", new String[]{String.valueOf(id)});
        Terrain t = null;
        if (cursor.moveToFirst()) {
            t = cursorToTerrain(cursor, currentUserId);
        }
        cursor.close();
        return t;
    }

    public List<Terrain> getManagerTerrains(long managerId) {
        List<Terrain> terrains = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM terrains WHERE active = 1", null);
        while (cursor.moveToNext()) {
            terrains.add(cursorToTerrain(cursor, managerId));
        }
        cursor.close();
        return terrains;
    }

    public long addTerrain(long managerId, String sportName, String name, String description, String address,
                           String city, double price, String equipments, String images, double latitude, double longitude) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("manager_id", managerId);
        cv.put("sport_name", sportName);
        cv.put("name", name);
        cv.put("description", description);
        cv.put("address", address);
        cv.put("city", city);
        cv.put("price_per_hour", price);
        cv.put("rating", 4.8); // Default
        cv.put("equipments", equipments);
        cv.put("images", images);
        cv.put("latitude", latitude);
        cv.put("longitude", longitude);
        cv.put("active", 1);
        return db.insert("terrains", null, cv);
    }

    // --- Favorites ---

    public List<Terrain> getFavoriteTerrains(long currentUserId) {
        List<Terrain> terrains = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT t.* FROM terrains t INNER JOIN favorites f ON t.id = f.terrain_id WHERE f.user_id = ? AND t.active = 1", new String[]{String.valueOf(currentUserId)});
        while (cursor.moveToNext()) {
            terrains.add(cursorToTerrain(cursor, currentUserId));
        }
        cursor.close();
        return terrains;
    }

    public void toggleFavorite(long userId, long terrainId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        Cursor cur = db.rawQuery("SELECT 1 FROM favorites WHERE user_id = ? AND terrain_id = ?", new String[]{String.valueOf(userId), String.valueOf(terrainId)});
        boolean exists = cur.getCount() > 0;
        cur.close();

        if (exists) {
            db.delete("favorites", "user_id = ? AND terrain_id = ?", new String[]{String.valueOf(userId), String.valueOf(terrainId)});
        } else {
            ContentValues cv = new ContentValues();
            cv.put("user_id", userId);
            cv.put("terrain_id", terrainId);
            db.insert("favorites", null, cv);
        }
    }

    public boolean isFavorite(long userId, long terrainId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cur = db.rawQuery("SELECT 1 FROM favorites WHERE user_id = ? AND terrain_id = ?", new String[]{String.valueOf(userId), String.valueOf(terrainId)});
        boolean exists = cur.getCount() > 0;
        cur.close();
        return exists;
    }

    // --- Reservations ---
    
    public void syncExpiredBookingsAndInvitations() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        Cursor cur = db.rawQuery("SELECT id, date, time_slot, status FROM reservations WHERE status IN ('PENDING', 'CONFIRMED')", null);
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        Date now = new Date();
        
        db.beginTransaction();
        try {
            while (cur.moveToNext()) {
                long resId = cur.getLong(0);
                String date = cur.getString(1);
                String timeSlot = cur.getString(2);
                String status = cur.getString(3);
                
                String endTimeStr = timeSlot;
                if (timeSlot.contains("-")) {
                    String[] parts = timeSlot.split("-");
                    if (parts.length > 1) {
                        endTimeStr = parts[1].trim();
                    }
                }
                
                try {
                    Date endDate = sdf.parse(date + " " + endTimeStr);
                    if (endDate != null && endDate.before(now)) {
                        String newStatus = "CONFIRMED".equalsIgnoreCase(status) ? "COMPLETED" : "EXPIRED";
                        ContentValues cv = new ContentValues();
                        cv.put("status", newStatus);
                        db.update("reservations", cv, "id = ?", new String[]{String.valueOf(resId)});
                        
                        ContentValues invCv = new ContentValues();
                        invCv.put("status", "EXPIRED");
                        db.update("invitations", invCv, "reservation_id = ? AND status = 'PENDING'", new String[]{String.valueOf(resId)});
                    }
                } catch (Exception ignored) {
                }
            }
            db.setTransactionSuccessful();
        } finally {
            cur.close();
            db.endTransaction();
        }
    }

    public List<Reservation> getMyReservations(long userId, boolean isHistory) {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String statusFilter = isHistory ? "status IN ('COMPLETED', 'REJECTED', 'CANCELLED', 'EXPIRED')" 
                                        : "status IN ('PENDING', 'CONFIRMED')";
        
        Cursor cur = db.rawQuery("SELECT * FROM reservations WHERE player_id = ? AND " + statusFilter, new String[]{String.valueOf(userId)});
        while (cur.moveToNext()) {
            Reservation r = new Reservation();
            r.setId(String.valueOf(cur.getLong(cur.getColumnIndexOrThrow("id"))));
            r.setDate(cur.getString(cur.getColumnIndexOrThrow("date")));
            r.setTimeSlot(cur.getString(cur.getColumnIndexOrThrow("time_slot")));
            r.setStatus(cur.getString(cur.getColumnIndexOrThrow("status")));
            r.setOrganizer(true);
            
            long terrainId = cur.getLong(cur.getColumnIndexOrThrow("terrain_id"));
            r.setTerrain(getTerrainById(terrainId, userId));
            
            // Get invited friends
            List<String> friends = new ArrayList<>();
            Cursor invCur = db.rawQuery("SELECT invited_email, status FROM invitations WHERE reservation_id = ?", new String[]{r.getId()});
            while (invCur.moveToNext()) {
                String friendEmail = invCur.getString(0);
                String invStatus = invCur.getString(1);
                String statusLabel = "⏳ En attente";
                if ("ACCEPTED".equals(invStatus)) statusLabel = "✅ Confirmé";
                else if ("DECLINED".equals(invStatus)) statusLabel = "❌ Refusé";
                else if ("EXPIRED".equals(invStatus)) statusLabel = "⚠️ Expiré";
                
                friends.add(friendEmail + " (" + statusLabel + ")");
            }
            invCur.close();
            r.setInvitedFriends(friends);
            
            reservations.add(r);
        }
        cur.close();
        
        // Accepted invitations become reservations
        String email = "";
        Cursor userCur = db.rawQuery("SELECT email FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        if (userCur.moveToFirst()) {
            email = userCur.getString(userCur.getColumnIndexOrThrow("email"));
        }
        userCur.close();
        
        if (!email.isEmpty()) {
            Cursor accCur = db.rawQuery("SELECT r.* FROM reservations r INNER JOIN invitations i ON r.id = i.reservation_id WHERE i.invited_email = ? AND i.status = 'ACCEPTED' AND r." + statusFilter, new String[]{email});
            while (accCur.moveToNext()) {
                Reservation r = new Reservation();
                r.setId(String.valueOf(accCur.getLong(accCur.getColumnIndexOrThrow("id"))));
                r.setDate(accCur.getString(accCur.getColumnIndexOrThrow("date")));
                r.setTimeSlot(accCur.getString(accCur.getColumnIndexOrThrow("time_slot")));
                r.setStatus(accCur.getString(accCur.getColumnIndexOrThrow("status")));
                r.setOrganizer(false);
                
                long terrainId = accCur.getLong(accCur.getColumnIndexOrThrow("terrain_id"));
                r.setTerrain(getTerrainById(terrainId, userId));
                r.setInvitedFriends(new ArrayList<>());
                
                reservations.add(r);
            }
            accCur.close();
        }
        
        reservations.sort((r1, r2) -> {
            int cmp = r1.getDate().compareTo(r2.getDate());
            if (cmp == 0) {
                cmp = r1.getTimeSlot().compareTo(r2.getTimeSlot());
            }
            return isHistory ? -cmp : cmp;
        });
        
        return reservations;
    }
    
    public List<Invitation> getMyInvitations(long userId) {
        List<Invitation> invitations = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String email = "";
        Cursor userCur = db.rawQuery("SELECT email FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        if (userCur.moveToFirst()) {
            email = userCur.getString(userCur.getColumnIndexOrThrow("email"));
        }
        userCur.close();
        
        if (!email.isEmpty()) {
            Cursor cur = db.rawQuery("SELECT i.id as inv_id, i.status as inv_status, r.*, u.name as sender_name FROM invitations i INNER JOIN reservations r ON i.reservation_id = r.id INNER JOIN users u ON r.player_id = u.id WHERE i.invited_email = ? AND r.status IN ('PENDING', 'CONFIRMED')", new String[]{email});
            while (cur.moveToNext()) {
                Invitation inv = new Invitation();
                inv.setId(String.valueOf(cur.getLong(cur.getColumnIndexOrThrow("inv_id"))));
                inv.setSenderName(cur.getString(cur.getColumnIndexOrThrow("sender_name")));
                inv.setDate(cur.getString(cur.getColumnIndexOrThrow("date")));
                inv.setTimeSlot(cur.getString(cur.getColumnIndexOrThrow("time_slot")));
                inv.setStatus(cur.getString(cur.getColumnIndexOrThrow("inv_status")));
                
                long terrainId = cur.getLong(cur.getColumnIndexOrThrow("terrain_id"));
                inv.setTerrain(getTerrainById(terrainId, userId));
                
                invitations.add(inv);
            }
            cur.close();
        }
        return invitations;
    }
    
    public void respondInvitation(long invitationId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        db.update("invitations", cv, "id = ?", new String[]{String.valueOf(invitationId)});
        
        // Notification for organizer
        Cursor c = db.rawQuery("SELECT r.player_id, i.invited_email, t.name, r.date FROM invitations i JOIN reservations r ON i.reservation_id = r.id JOIN terrains t ON r.terrain_id = t.id WHERE i.id = ?", new String[]{String.valueOf(invitationId)});
        if (c.moveToFirst()) {
            long organizerId = c.getLong(0);
            String invitedEmail = c.getString(1);
            String terrainName = c.getString(2);
            String date = c.getString(3);
            
            String friendName = invitedEmail;
            Cursor userCur = db.rawQuery("SELECT name FROM users WHERE email = ?", new String[]{invitedEmail});
            if (userCur.moveToFirst()) friendName = userCur.getString(0);
            userCur.close();
            
            String title = "ACCEPTED".equals(status) ? "Invitation acceptée" : "Invitation refusée";
            String msg = friendName + ("ACCEPTED".equals(status) ? " a confirmé sa participation" : " a refusé votre invitation") + " pour " + terrainName + " le " + date + ".";
            
            createNotification(organizerId, title, msg);
        }
        c.close();
    }
    
    public void inviteFriend(long reservationId, String email, long organizerId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("reservation_id", reservationId);
        cv.put("invited_email", email.trim().toLowerCase());
        cv.put("status", "PENDING");
        db.insert("invitations", null, cv);
        
        // Notify the friend if they are registered
        User friend = getUserByEmail(email.trim().toLowerCase());
        if (friend != null) {
            String orgName = "Un joueur";
            User org = getUserById(organizerId);
            if (org != null) orgName = org.getName();
            
            String terrainName = "un terrain";
            String date = "bientôt";
            Cursor c = db.rawQuery("SELECT t.name, r.date FROM reservations r JOIN terrains t ON r.terrain_id = t.id WHERE r.id = ?", new String[]{String.valueOf(reservationId)});
            if (c.moveToFirst()) {
                terrainName = c.getString(0);
                date = c.getString(1);
            }
            c.close();
            
            createNotification(friend.getId(), "Nouvelle invitation", orgName + " vous invite à jouer sur " + terrainName + " le " + date + ".");
        }
    }
    
    public long createReservation(long terrainId, long playerId, String date, String timeSlot, double totalPrice, String paymentMethod, String status, List<String> invitedEmails) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long reservationId = -1;
        db.beginTransaction();
        try {
            // Anti-conflit transactionnel
            Cursor cur = db.rawQuery("SELECT 1 FROM reservations WHERE terrain_id = ? AND date = ? AND time_slot = ? AND status IN ('PENDING', 'CONFIRMED')", 
                    new String[]{String.valueOf(terrainId), date, timeSlot});
            boolean isBooked = cur.getCount() > 0;
            cur.close();
            
            if (isBooked) {
                return -1; // Conflict
            }
            
            ContentValues cv = new ContentValues();
            cv.put("terrain_id", terrainId);
            cv.put("player_id", playerId);
            cv.put("date", date);
            cv.put("time_slot", timeSlot);
            cv.put("total_price", totalPrice);
            cv.put("payment_method", paymentMethod);
            cv.put("status", status);
            cv.put("created_at", String.valueOf(System.currentTimeMillis()));
            reservationId = db.insert("reservations", null, cv);
            
            // Invites
            if (reservationId > 0 && invitedEmails != null) {
                for (String email : invitedEmails) {
                    inviteFriend(reservationId, email, playerId);
                }
            }
            
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return reservationId;
    }
    
    public List<String> getBookedTimeSlots(long terrainId, String date) {
        List<String> bookedSlots = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cur = db.rawQuery("SELECT time_slot FROM reservations WHERE terrain_id = ? AND date = ? AND status IN ('PENDING', 'CONFIRMED')",
                new String[]{String.valueOf(terrainId), date});
        while (cur.moveToNext()) {
            bookedSlots.add(cur.getString(cur.getColumnIndexOrThrow("time_slot")));
        }
        cur.close();
        return bookedSlots;
    }
    
    public List<Reservation> getManagerReservations(long managerId) {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cur = db.rawQuery("SELECT r.* FROM reservations r INNER JOIN terrains t ON r.terrain_id = t.id ORDER BY r.date DESC, r.time_slot DESC", null);
        while (cur.moveToNext()) {
            Reservation r = new Reservation();
            r.setId(String.valueOf(cur.getLong(cur.getColumnIndexOrThrow("id"))));
            r.setDate(cur.getString(cur.getColumnIndexOrThrow("date")));
            r.setTimeSlot(cur.getString(cur.getColumnIndexOrThrow("time_slot")));
            r.setStatus(cur.getString(cur.getColumnIndexOrThrow("status")));
            r.setOrganizer(true);
            
            long terrainId = cur.getLong(cur.getColumnIndexOrThrow("terrain_id"));
            r.setTerrain(getTerrainById(terrainId, managerId));
            
            reservations.add(r);
        }
        cur.close();
        return reservations;
    }
    
    public void createNotification(long userId, String title, String message) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("title", title);
        cv.put("message", message);
        cv.put("created_at", String.valueOf(System.currentTimeMillis()));
        db.insert("notifications", null, cv);
    }
    
    public int getUnreadNotificationCount(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0", new String[]{String.valueOf(userId)});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }
    
    public List<Notification> getNotifications(long userId) {
        List<Notification> notifs = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC", new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            notifs.add(new Notification(
                    c.getLong(c.getColumnIndexOrThrow("id")),
                    c.getLong(c.getColumnIndexOrThrow("user_id")),
                    c.getString(c.getColumnIndexOrThrow("title")),
                    c.getString(c.getColumnIndexOrThrow("message")),
                    c.getString(c.getColumnIndexOrThrow("created_at")),
                    c.getInt(c.getColumnIndexOrThrow("is_read")) == 1
            ));
        }
        c.close();
        return notifs;
    }
    
    public void markNotificationsAsRead(long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        db.update("notifications", cv, "user_id = ? AND is_read = 0", new String[]{String.valueOf(userId)});
    }
    
    public void updateReservationStatus(long reservationId, String status, String rejectionReason) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        if (rejectionReason != null) {
            cv.put("rejection_reason", rejectionReason);
        }
        db.update("reservations", cv, "id = ?", new String[]{String.valueOf(reservationId)});
    }

    public void syncTerrainsFromBackend(Context context) {
        if (context == null) return;
        com.example.fieldify.network.RetrofitClient.getFieldifyApiService(context)
                .getTerrains(null, null, null, null)
                .enqueue(new retrofit2.Callback<List<com.example.fieldify.network.model.TerrainDto>>() {
                    @Override
                    public void onResponse(retrofit2.Call<List<com.example.fieldify.network.model.TerrainDto>> call, retrofit2.Response<List<com.example.fieldify.network.model.TerrainDto>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            SQLiteDatabase db = dbHelper.getWritableDatabase();
                            db.beginTransaction();
                            try {
                                for (com.example.fieldify.network.model.TerrainDto dto : response.body()) {
                                    ContentValues cv = new ContentValues();
                                    cv.put("id", dto.getId());
                                    cv.put("manager_id", 2);
                                    cv.put("sport_name", dto.getCategory());
                                    cv.put("name", dto.getName());
                                    cv.put("description", dto.getDescription());
                                    cv.put("address", dto.getAddress() != null ? dto.getAddress() : "Sfax, Tunisie");
                                    cv.put("city", dto.getCity());
                                    cv.put("price_per_hour", dto.getPricePerHour());
                                    cv.put("rating", dto.getRating());
                                    cv.put("equipments", dto.getEquipments() != null ? String.join(",", dto.getEquipments()) : "");
                                    cv.put("images", dto.getImageUrls() != null ? String.join("||", dto.getImageUrls()) : "");
                                    cv.put("active", 1);
                                    db.insertWithOnConflict("terrains", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                                }
                                db.setTransactionSuccessful();
                            } catch (Exception e) {
                                Log.e("FieldifyRepository", "Error syncing terrains from backend", e);
                            } finally {
                                db.endTransaction();
                            }
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<List<com.example.fieldify.network.model.TerrainDto>> call, Throwable t) {
                        Log.w("FieldifyRepository", "Failed to sync terrains from backend: " + t.getMessage());
                    }
                });
    }
}
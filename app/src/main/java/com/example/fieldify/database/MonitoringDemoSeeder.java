package com.example.fieldify.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MonitoringDemoSeeder {

    private static final String TAG = "MonitoringDemoSeeder";
    private static final String SEED_ID = "DEFAULT_10K_RESERVATIONS_V1";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void seedDatabaseIfNeeded(Context context) {
        executor.execute(() -> {
            FieldifyDatabaseHelper dbHelper = new FieldifyDatabaseHelper(context);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            if (isAlreadySeeded(db, SEED_ID)) {
                Log.d(TAG, "Demo dataset already seeded successfully. Skipping.");
                return;
            }

            Log.d(TAG, "Starting automatic background dataset generation (10,000 reservations)...");
            long startTime = System.currentTimeMillis();
            String startTimeStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(startTime));

            // Record seed run as RUNNING
            db.beginTransaction();
            try {
                ContentValues cvRun = new ContentValues();
                cvRun.put("seed_identifier", SEED_ID);
                cvRun.put("status", "RUNNING");
                cvRun.put("start_timestamp", startTimeStr);
                cvRun.put("record_count", 0);
                db.insertWithOnConflict("monitoring_seed_runs", null, cvRun, SQLiteDatabase.CONFLICT_REPLACE);
                db.setTransactionSuccessful();
            } catch (Exception e) {
                Log.e(TAG, "Failed to record seed run start", e);
                return;
            } finally {
                db.endTransaction();
            }

            try {
                int generatedCount = performSeeding(db);

                String endTimeStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
                db.beginTransaction();
                ContentValues cvUpdate = new ContentValues();
                cvUpdate.put("status", "SUCCESS");
                cvUpdate.put("completion_timestamp", endTimeStr);
                cvUpdate.put("record_count", generatedCount);
                db.update("monitoring_seed_runs", cvUpdate, "seed_identifier = ?", new String[]{SEED_ID});
                db.setTransactionSuccessful();
                db.endTransaction();

                Log.d(TAG, "Successfully generated " + generatedCount + " synthetic records in " + (System.currentTimeMillis() - startTime) + "ms");
            } catch (Exception e) {
                Log.e(TAG, "Error during synthetic data generation", e);
                db.beginTransaction();
                ContentValues cvErr = new ContentValues();
                cvErr.put("status", "FAILED");
                cvErr.put("error_info", e.getMessage());
                db.update("monitoring_seed_runs", cvErr, "seed_identifier = ?", new String[]{SEED_ID});
                db.setTransactionSuccessful();
                db.endTransaction();
            }
        });
    }

    private static boolean isAlreadySeeded(SQLiteDatabase db, String seedIdentifier) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT status FROM monitoring_seed_runs WHERE seed_identifier = ?", new String[]{seedIdentifier});
            if (cursor.moveToFirst()) {
                String status = cursor.getString(0);
                return "SUCCESS".equals(status);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking seed status", e);
        } finally {
            if (cursor != null) cursor.close();
        }
        return false;
    }

    private static int performSeeding(SQLiteDatabase db) {
        Random random = new Random(42); // Deterministic seed for reproducible synthetic data
        int totalRecords = 0;

        // 1. Get or create synthetic players (~100 players)
        List<Long> playerIds = new ArrayList<>();
        Cursor cPlayers = db.rawQuery("SELECT id FROM users WHERE role = 'PLAYER'", null);
        while (cPlayers.moveToNext()) {
            playerIds.add(cPlayers.getLong(0));
        }
        cPlayers.close();

        if (playerIds.size() < 100) {
            db.beginTransaction();
            try {
                String[] firstNames = {"Amine", "Mehdi", "Yassine", "Hamza", "Karim", "Omar", "Aymen", "Bilal", "Sofiane", "Rami", "Sami", "Nader", "Anis", "Tarek", "Zied", "Malek", "Skander", "Mourad", "Nizar", "Walid"};
                String[] lastNames = {"Trabelsi", "Gharbi", "Ben Salah", "Jaziri", "Khemiri", "Mejri", "Bouazizi", "Saidi", "Dridi", "Tlili", "Mansour", "Cherni", "Oueslati", "Chebbi", "Laabidi"};

                for (int i = playerIds.size() + 1; i <= 100; i++) {
                    String fn = firstNames[random.nextInt(firstNames.length)];
                    String ln = lastNames[random.nextInt(lastNames.length)];
                    String email = "synthetic_player_" + i + "@fieldify.tn";

                    ContentValues cv = new ContentValues();
                    cv.put("name", fn + " " + ln);
                    cv.put("email", email);
                    cv.put("password", "123456");
                    cv.put("phone", "90" + String.format(Locale.getDefault(), "%06d", random.nextInt(1000000)));
                    cv.put("role", "PLAYER");
                    cv.put("verified", 1);
                    long pId = db.insert("users", null, cv);
                    if (pId != -1) {
                        playerIds.add(pId);
                        totalRecords++;
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        // 2. Get all terrain IDs and their price per hour
        List<TerrainInfo> terrains = new ArrayList<>();
        Cursor cTerrains = db.rawQuery("SELECT id, price_per_hour FROM terrains", null);
        while (cTerrains.moveToNext()) {
            terrains.add(new TerrainInfo(cTerrains.getLong(0), cTerrains.getDouble(1)));
        }
        cTerrains.close();

        if (terrains.isEmpty()) {
            return totalRecords;
        }

        // 3. Generate 10,000 reservations distributed across past 6 months to coming weeks
        String[] statuses = {"COMPLETED", "CONFIRMED", "PENDING", "REJECTED", "CANCELLED"};
        String[] paymentMethods = {"CASH", "ONLINE"};
        String[] timeSlots = {"08:00 - 10:00", "10:00 - 12:00", "14:00 - 16:00", "16:00 - 18:00", "18:00 - 20:00", "20:00 - 22:00"};

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        Calendar cal = Calendar.getInstance();

        db.beginTransaction();
        try {
            int batchCount = 0;
            for (int i = 0; i < 10000; i++) {
                // Random day offset between -180 days (6 months ago) and +30 days (next month)
                int dayOffset = random.nextInt(211) - 180;
                cal.setTime(new Date());
                cal.add(Calendar.DAY_OF_YEAR, dayOffset);
                String dateStr = dateFormat.format(cal.getTime());

                TerrainInfo terrain = terrains.get(random.nextInt(terrains.size()));
                long playerId = playerIds.get(random.nextInt(playerIds.size()));
                String timeSlot = timeSlots[random.nextInt(timeSlots.length)];

                // Status distribution
                String status;
                if (dayOffset < -1) {
                    // Past reservations are mostly completed, some cancelled/rejected
                    int r = random.nextInt(100);
                    if (r < 75) status = "COMPLETED";
                    else if (r < 90) status = "CANCELLED";
                    else status = "REJECTED";
                } else if (dayOffset == 0) {
                    status = random.nextBoolean() ? "CONFIRMED" : "PENDING";
                } else {
                    // Future reservations
                    int r = random.nextInt(100);
                    if (r < 60) status = "CONFIRMED";
                    else if (r < 85) status = "PENDING";
                    else status = "CANCELLED";
                }

                String paymentMethod = paymentMethods[random.nextInt(paymentMethods.length)];
                double totalPrice = terrain.pricePerHour * 2.0; // 2 hour slot typically

                // Created at timestamp (a few days before reservation date)
                cal.add(Calendar.DAY_OF_YEAR, -random.nextInt(5) - 1);
                String createdAt = dateTimeFormat.format(cal.getTime());

                ContentValues cvRes = new ContentValues();
                cvRes.put("terrain_id", terrain.id);
                cvRes.put("player_id", playerId);
                cvRes.put("date", dateStr);
                cvRes.put("time_slot", timeSlot);
                cvRes.put("total_price", totalPrice);
                cvRes.put("payment_method", paymentMethod);
                cvRes.put("status", status);
                cvRes.put("rejection_reason", "REJECTED".equals(status) ? "Créneau déjà réservé ou indisponible" : null);
                cvRes.put("created_at", createdAt);

                long resId = db.insert("reservations", null, cvRes);
                if (resId != -1) {
                    totalRecords++;
                    batchCount++;

                    // Generate an invitation for 30% of reservations
                    if (random.nextInt(100) < 30) {
                        long invitedPlayerId = playerIds.get(random.nextInt(playerIds.size()));
                        if (invitedPlayerId != playerId) {
                            // get email of invited player
                            Cursor cEmail = db.rawQuery("SELECT email FROM users WHERE id = ?", new String[]{String.valueOf(invitedPlayerId)});
                            if (cEmail.moveToFirst()) {
                                String invEmail = cEmail.getString(0);
                                ContentValues cvInv = new ContentValues();
                                cvInv.put("reservation_id", resId);
                                cvInv.put("invited_email", invEmail);
                                cvInv.put("status", random.nextBoolean() ? "ACCEPTED" : "PENDING");
                                db.insert("invitations", null, cvInv);
                                totalRecords++;
                            }
                            cEmail.close();
                        }
                    }

                    // Generate favorite for 10% chance
                    if (random.nextInt(100) < 10) {
                        ContentValues cvFav = new ContentValues();
                        cvFav.put("user_id", playerId);
                        cvFav.put("terrain_id", terrain.id);
                        db.insertWithOnConflict("favorites", null, cvFav, SQLiteDatabase.CONFLICT_IGNORE);
                    }
                }

                if (batchCount >= 1000) {
                    db.setTransactionSuccessful();
                    db.endTransaction();
                    db.beginTransaction();
                    batchCount = 0;
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        return totalRecords;
    }

    private static class TerrainInfo {
        long id;
        double pricePerHour;

        TerrainInfo(long id, double pricePerHour) {
            this.id = id;
            this.pricePerHour = pricePerHour;
        }
    }
}

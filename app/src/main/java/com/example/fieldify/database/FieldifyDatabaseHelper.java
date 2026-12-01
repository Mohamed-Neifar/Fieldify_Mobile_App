package com.example.fieldify.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class FieldifyDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "fieldify_local.db";
    private static final int DATABASE_VERSION = 5;

    public FieldifyDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d("FieldifyDB", "Creating tables...");

        // 1. Table users
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE, " +
                "password TEXT NOT NULL, " +
                "phone TEXT, " +
                "role TEXT NOT NULL, " + // 'PLAYER' or 'MANAGER'
                "profile_image_uri TEXT, " +
                "verified INTEGER NOT NULL DEFAULT 1)");

        // 2. Table sports
        db.execSQL("CREATE TABLE sports (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE, " +
                "icon TEXT NOT NULL)");

        // 3. Table terrains
        db.execSQL("CREATE TABLE terrains (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "manager_id INTEGER NOT NULL REFERENCES users(id), " +
                "sport_name TEXT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "description TEXT, " +
                "address TEXT NOT NULL, " +
                "city TEXT NOT NULL, " +
                "price_per_hour REAL NOT NULL, " +
                "rating REAL NOT NULL DEFAULT 4.8, " +
                "equipments TEXT, " +
                "images TEXT, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "active INTEGER NOT NULL DEFAULT 1)");

        // 4. Table favorites
        db.execSQL("CREATE TABLE favorites (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "terrain_id INTEGER NOT NULL REFERENCES terrains(id) ON DELETE CASCADE, " +
                "UNIQUE(user_id, terrain_id))");

        // 5. Table reservations
        db.execSQL("CREATE TABLE reservations (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "terrain_id INTEGER NOT NULL REFERENCES terrains(id), " +
                "player_id INTEGER NOT NULL REFERENCES users(id), " +
                "date TEXT NOT NULL, " + // 'YYYY-MM-DD'
                "time_slot TEXT NOT NULL, " +
                "total_price REAL NOT NULL, " +
                "payment_method TEXT NOT NULL, " + // 'CASH' or 'ONLINE'
                "status TEXT NOT NULL, " + // 'PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED'
                "rejection_reason TEXT, " +
                "created_at TEXT NOT NULL)");

        // 6. Table invitations
        db.execSQL("CREATE TABLE invitations (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "reservation_id INTEGER NOT NULL REFERENCES reservations(id) ON DELETE CASCADE, " +
                "invited_email TEXT NOT NULL, " +
                "status TEXT NOT NULL)"); // 'PENDING', 'ACCEPTED', 'DECLINED'
                
        // 7. Table notifications
        db.execSQL("CREATE TABLE notifications (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "title TEXT NOT NULL, " +
                "message TEXT NOT NULL, " +
                "created_at TEXT NOT NULL, " +
                "is_read INTEGER NOT NULL DEFAULT 0)");

        // 8. Table monitoring_seed_runs
        db.execSQL("CREATE TABLE monitoring_seed_runs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "seed_identifier TEXT NOT NULL UNIQUE, " +
                "status TEXT NOT NULL, " +
                "start_timestamp TEXT NOT NULL, " +
                "completion_timestamp TEXT, " +
                "record_count INTEGER DEFAULT 0, " +
                "error_info TEXT)");

        // 9. Table terrain_schedule
        db.execSQL("CREATE TABLE terrain_schedule (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "terrain_id INTEGER NOT NULL REFERENCES terrains(id) ON DELETE CASCADE, " +
                "day_of_week INTEGER NOT NULL, " +
                "opens_at TEXT NOT NULL, " +
                "closes_at TEXT NOT NULL, " +
                "slot_minutes INTEGER NOT NULL DEFAULT 60, " +
                "is_open INTEGER NOT NULL DEFAULT 1, " +
                "UNIQUE(terrain_id, day_of_week))");

        // 10. Table terrain_unavailability
        db.execSQL("CREATE TABLE terrain_unavailability (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "terrain_id INTEGER NOT NULL REFERENCES terrains(id) ON DELETE CASCADE, " +
                "start_datetime TEXT NOT NULL, " +
                "end_datetime TEXT NOT NULL, " +
                "reason TEXT)");

        insertInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN profile_image_uri TEXT");
            } catch (Exception ignored) {}
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS notifications (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "title TEXT NOT NULL, " +
                "message TEXT NOT NULL, " +
                "created_at TEXT NOT NULL, " +
                "is_read INTEGER NOT NULL DEFAULT 0)");
        }
        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE terrains ADD COLUMN latitude REAL");
            } catch (Exception ignored) {}
            try {
                db.execSQL("ALTER TABLE terrains ADD COLUMN longitude REAL");
            } catch (Exception ignored) {}
        }
        if (oldVersion < 5) {
            db.execSQL("CREATE TABLE IF NOT EXISTS monitoring_seed_runs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "seed_identifier TEXT NOT NULL UNIQUE, " +
                    "status TEXT NOT NULL, " +
                    "start_timestamp TEXT NOT NULL, " +
                    "completion_timestamp TEXT, " +
                    "record_count INTEGER DEFAULT 0, " +
                    "error_info TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS terrain_schedule (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "terrain_id INTEGER NOT NULL REFERENCES terrains(id) ON DELETE CASCADE, " +
                    "day_of_week INTEGER NOT NULL, " +
                    "opens_at TEXT NOT NULL, " +
                    "closes_at TEXT NOT NULL, " +
                    "slot_minutes INTEGER NOT NULL DEFAULT 60, " +
                    "is_open INTEGER NOT NULL DEFAULT 1, " +
                    "UNIQUE(terrain_id, day_of_week))");
            db.execSQL("CREATE TABLE IF NOT EXISTS terrain_unavailability (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "terrain_id INTEGER NOT NULL REFERENCES terrains(id) ON DELETE CASCADE, " +
                    "start_datetime TEXT NOT NULL, " +
                    "end_datetime TEXT NOT NULL, " +
                    "reason TEXT)");
        }
    }

    private void insertInitialData(SQLiteDatabase db) {
        Log.d("FieldifyDB", "Inserting initial data...");
        // 1. Users
        long player1Id = insertUser(db, "Joueur Test", "joueur@fieldify.tn", "123456", "20111222", "PLAYER");
        long player2Id = insertUser(db, "Youssef Triki", "youssef@fieldify.tn", "123456", "22333444", "PLAYER");
        long managerId = insertUser(db, "Gestionnaire Sfax", "gestionnaire@fieldify.tn", "123456", "55666777", "MANAGER");

        // 2. Sports
        insertSport(db, "Football", "⚽");
        insertSport(db, "Padel", "🎾");
        insertSport(db, "Tennis", "🎾");
        insertSport(db, "Basket-ball", "🏀");
        insertSport(db, "Volley-ball", "🏐");
        insertSport(db, "Golf", "⛳");
        insertSport(db, "Piscine privée", "🏊");

        // 3. Terrains
        String standardEq = "Parking,Vestiaires,Éclairage LED,Café,Douches,Location matériel";

        insertTerrain(db, managerId, "Football", "Stade Municipal de Sfax",
                "Terrain en gazon synthétique de dernière génération 5v5 et 7v7, avec éclairage LED haute intensité et vestiaires haut de gamme.",
                "Avenue Habib Bourguiba, Sfax", "Sfax Centre", 50.0, 4.9,
                "Parking,Vestiaires,Éclairage LED,Café,Douches,Location matériel",
                "drawable:footbalfieldimg1||drawable:footbalfieldimg2||drawable:footbalfieldimg3||drawable:footbalfieldimg4",
                34.7398, 10.7478);

        insertTerrain(db, managerId, "Padel", "Padel Club Sfax",
                "Pistes de Padel panoramiques aux normes internationales avec vitre renforcée, gazon bleu haute densité et lounge VIP.",
                "Rue de la République, Sfax", "Sfax Ville", 35.0, 4.7,
                "Parking,Vestiaires,Éclairage LED,Café",
                "drawable:padelfield",
                34.7645, 10.7612);

        insertTerrain(db, managerId, "Tennis", "Club Tennis El Mouradi",
                "Courts de tennis en terre battue et surface rapide, idéal pour l'entraînement professionnel et les matchs amicaux.",
                "Route de Tunis km 3, Sfax", "Sfax Nord", 30.0, 4.6,
                "Parking,Vestiaires,Douches",
                "drawable:tennisfield",
                34.7235, 10.7180);

        insertTerrain(db, managerId, "Basket-ball", "Salle Omnisport Sfax",
                "Terrain de Basket couvert et plein air avec parquets amortissants professionnels et paniers réglables FIBA.",
                "Avenue Majida Boulila, Sfax", "Sfax Centre", 40.0, 4.5,
                "Parking,Vestiaires,Éclairage LED,Douches",
                "drawable:basketballfield",
                34.7520, 10.7410);

        insertTerrain(db, managerId, "Volley-ball", "Plage Volley Sfax",
                "Terrains de Beach Volley en sable fin siliceux blanc, douches extérieures et buvette rafraîchissante.",
                "Corniche de Sfax", "Sfax Plage", 25.0, 4.8,
                "Parking,Douches,Café",
                "drawable:volleyballfiled",
                34.7985, 10.7715);

        insertTerrain(db, managerId, "Golf", "Golf de Sfax",
                "Parcours de Golf d'entraînement 9 trous, Driving Range et Putting Green supervisés par des coachs certifiés.",
                "Route de Skhira, Sfax", "Sfax Sud", 120.0, 4.9,
                "Parking,Vestiaires,Café,Location matériel",
                "drawable:golffield",
                34.6950, 10.7120);

        insertTerrain(db, managerId, "Piscine privée", "Piscine Privée Les Palmiers",
                "Espace aquatique privé avec piscine chauffée, transats, système sonore Bluetooth et service restauration privée.",
                "Rue Tahar Sfar, Sfax", "Sfax Ouest", 80.0, 4.7,
                "Parking,Vestiaires,Douches,Café",
                "drawable:img_welcome_sports",
                34.7406, 10.7603);

        // Additional Terrains (IDs 8 to 40) matching backend data
        insertTerrain(db, managerId, "Football", "Football Arena Sfax #01", "Complexe sportif moderne pour football situé à Sfax Centre.", "185 Route de Tunis", "Sfax Centre", 70.0, 4.6, standardEq, "drawable:footbalfieldimg1", 34.7400, 10.7500);
        insertTerrain(db, managerId, "Padel", "Padel Arena Sfax #02", "Complexe sportif moderne pour padel situé à Sfax Nord.", "12 Avenue de la Liberté", "Sfax Nord", 35.0, 4.7, "Vitres panoramiques,Éclairage LED,Vestiaires,Parking", "drawable:padelfield", 34.7700, 10.7700);
        insertTerrain(db, managerId, "Tennis", "Tennis Arena Sfax #03", "Complexe sportif moderne pour tennis situé à Sfax Sud.", "26 Boulevard de l'Environnement", "Sfax Sud", 25.0, 4.7, "Terre battue,Éclairage,Tribunes", "drawable:tennisfield", 34.6900, 10.7100);
        insertTerrain(db, managerId, "Basket-ball", "Basket-ball Arena Tunis #04", "Complexe sportif moderne pour basket-ball situé à Tunis.", "64 Avenue Majida Boulila", "Tunis", 45.0, 4.1, "Parquet bois,Climatisation,Vestiaires", "drawable:basketballfield", 36.8000, 10.1800);
        insertTerrain(db, managerId, "Volley-ball", "Volley-ball Arena La #05", "Complexe sportif moderne pour volley-ball situé à La Marsa.", "76 Rue Ibn Khaldoun", "La Marsa", 50.0, 4.3, "Filet pro,Douches,Parking", "drawable:volleyballfiled", 36.8780, 10.3200);
        insertTerrain(db, managerId, "Golf", "Golf Arena Ariana #06", "Complexe sportif moderne pour golf situé à Ariana.", "139 Avenue Farhat Hached", "Ariana", 90.0, 5.0, "18 trous,Voiturette,Caddie,Restaurant", "drawable:golffield", 36.8625, 10.1956);
        insertTerrain(db, managerId, "Piscine privée", "Piscine privée Arena Sousse #07", "Complexe sportif moderne pour piscine privée situé à Sousse.", "86 Rue de la République", "Sousse", 95.0, 4.2, "Chauffage,Jacuzzi,Transats", "drawable:img_welcome_sports", 35.8256, 10.6411);
        insertTerrain(db, managerId, "Football", "Football Arena Monastir #08", "Complexe sportif moderne pour football situé à Monastir.", "57 Corniche", "Monastir", 80.0, 5.0, standardEq, "drawable:footbalfieldimg2", 35.7780, 10.8260);
        insertTerrain(db, managerId, "Tennis", "Tennis Arena Nabeul #10", "Complexe sportif moderne pour tennis situé à Nabeul.", "197 Avenue Habib Bourguiba", "Nabeul", 35.0, 4.9, "Terre battue,Éclairage,Tribunes,Cafétéria", "drawable:tennisfield", 36.4560, 10.7376);
        insertTerrain(db, managerId, "Basket-ball", "Basket-ball Arena Bizerte #11", "Complexe sportif moderne pour basket-ball situé à Bizerte.", "44 Route de Tunis", "Bizerte", 50.0, 4.1, "Parquet bois,Climatisation,Vestiaires", "drawable:basketballfield", 37.2744, 9.8739);
        insertTerrain(db, managerId, "Volley-ball", "Volley-ball Arena Gabès #12", "Complexe sportif moderne pour volley-ball situé à Gabès.", "120 Avenue de la Liberté", "Gabès", 40.0, 4.8, "Filet pro,Douches,Parking", "drawable:volleyballfiled", 33.8815, 10.0982);
        insertTerrain(db, managerId, "Golf", "Golf Arena Sfax #13", "Complexe sportif moderne pour golf situé à Sfax Centre.", "71 Boulevard de l'Environnement", "Sfax Centre", 140.0, 4.3, "18 trous,Voiturette,Caddie,Restaurant", "drawable:golffield", 34.7450, 10.7550);
        insertTerrain(db, managerId, "Piscine privée", "Piscine privée Arena Sfax #14", "Complexe sportif moderne pour piscine privée situé à Sfax Nord.", "172 Avenue Majida Boulila", "Sfax Nord", 65.0, 4.5, "Chauffage,Jacuzzi,Transats", "drawable:img_welcome_sports", 34.7600, 10.7600);
        insertTerrain(db, managerId, "Football", "Football Arena Sfax #15", "Complexe sportif moderne pour football situé à Sfax Sud.", "77 Rue Ibn Khaldoun", "Sfax Sud", 70.0, 4.3, standardEq, "drawable:footbalfieldimg3", 34.7000, 10.7200);
        insertTerrain(db, managerId, "Padel", "Padel Arena Tunis #16", "Complexe sportif moderne pour padel situé à Tunis.", "103 Avenue Farhat Hached", "Tunis", 35.0, 4.7, "Vitres panoramiques,Éclairage LED,Vestiaires", "drawable:padelfield", 36.8100, 10.1900);
        insertTerrain(db, managerId, "Tennis", "Tennis Arena La #17", "Complexe sportif moderne pour tennis situé à La Marsa.", "198 Rue de la République", "La Marsa", 35.0, 4.8, "Terre battue,Éclairage,Tribunes", "drawable:tennisfield", 36.8800, 10.3300);
        insertTerrain(db, managerId, "Basket-ball", "Basket-ball Arena Ariana #18", "Complexe sportif moderne pour basket-ball situé à Ariana.", "92 Corniche", "Ariana", 50.0, 4.6, "Parquet bois,Climatisation,Vestiaires", "drawable:basketballfield", 36.8600, 10.1900);
        insertTerrain(db, managerId, "Golf", "Golf Arena Monastir #20", "Complexe sportif moderne pour golf situé à Monastir.", "192 Avenue Habib Bourguiba", "Monastir", 120.0, 5.0, "18 trous,Voiturette,Caddie", "drawable:golffield", 35.7800, 10.8300);
        insertTerrain(db, managerId, "Piscine privée", "Piscine privée Arena Hammamet #21", "Complexe sportif moderne pour piscine privée situé à Hammamet.", "171 Route de Tunis", "Hammamet", 85.0, 4.8, "Chauffage,Jacuzzi,Transats", "drawable:img_welcome_sports", 36.4000, 10.6100);
        insertTerrain(db, managerId, "Football", "Football Arena Nabeul #22", "Complexe sportif moderne pour football situé à Nabeul.", "153 Avenue de la Liberté", "Nabeul", 60.0, 4.3, standardEq, "drawable:footbalfieldimg4", 36.4500, 10.7300);
        insertTerrain(db, managerId, "Padel", "Padel Arena Bizerte #23", "Complexe sportif moderne pour padel situé à Bizerte.", "114 Boulevard de l'Environnement", "Bizerte", 25.0, 4.8, "Vitres panoramiques,Éclairage LED,Vestiaires", "drawable:padelfield", 37.2700, 9.8700);
        insertTerrain(db, managerId, "Tennis", "Tennis Arena Gabès #24", "Complexe sportif moderne pour tennis situé à Gabès.", "125 Avenue Majida Boulila", "Gabès", 25.0, 4.8, "Terre battue,Éclairage,Tribunes", "drawable:tennisfield", 33.8800, 10.0900);
        insertTerrain(db, managerId, "Basket-ball", "Basket-ball Arena Sfax #25", "Complexe sportif moderne pour basket-ball situé à Sfax Centre.", "54 Rue Ibn Khaldoun", "Sfax Centre", 35.0, 4.4, "Parquet bois,Climatisation,Vestiaires", "drawable:basketballfield", 34.7400, 10.7500);
        insertTerrain(db, managerId, "Volley-ball", "Volley-ball Arena Sfax #26", "Complexe sportif moderne pour volley-ball situé à Sfax Nord.", "42 Avenue Farhat Hached", "Sfax Nord", 30.0, 4.7, "Filet pro,Douches,Parking,Éclairage", "drawable:volleyballfiled", 34.7600, 10.7700);
        insertTerrain(db, managerId, "Golf", "Golf Arena Sfax #27", "Complexe sportif moderne pour golf situé à Sfax Sud.", "79 Rue de la République", "Sfax Sud", 140.0, 4.7, "18 trous,Voiturette,Caddie", "drawable:golffield", 34.6900, 10.7100);
        insertTerrain(db, managerId, "Piscine privée", "Piscine privée Arena Tunis #28", "Complexe sportif moderne pour piscine privée situé à Tunis.", "37 Corniche", "Tunis", 105.0, 4.2, "Chauffage,Jacuzzi,Transats", "drawable:img_welcome_sports", 36.8000, 10.1800);
        insertTerrain(db, managerId, "Padel", "Padel Arena Ariana #30", "Complexe sportif moderne pour padel situé à Ariana.", "12 Avenue Habib Bourguiba", "Ariana", 50.0, 4.9, "Vitres panoramiques,Éclairage LED,Vestiaires", "drawable:padelfield", 36.8600, 10.1900);
        insertTerrain(db, managerId, "Tennis", "Tennis Arena Sousse #31", "Complexe sportif moderne pour tennis situé à Sousse.", "83 Route de Tunis", "Sousse", 30.0, 4.3, "Terre battue,Éclairage,Tribunes", "drawable:tennisfield", 35.8200, 10.6400);
        insertTerrain(db, managerId, "Basket-ball", "Basket-ball Arena Monastir #32", "Complexe sportif moderne pour basket-ball situé à Monastir.", "101 Avenue de la Liberté", "Monastir", 50.0, 4.6, "Parquet bois,Climatisation,Vestiaires", "drawable:basketballfield", 35.7700, 10.8200);
        insertTerrain(db, managerId, "Volley-ball", "Volley-ball Arena Hammamet #33", "Complexe sportif moderne pour volley-ball situé à Hammamet.", "97 Boulevard de l'Environnement", "Hammamet", 50.0, 4.4, "Filet pro,Douches,Parking,Éclairage", "drawable:volleyballfiled", 36.4000, 10.6100);
    }

    private long insertUser(SQLiteDatabase db, String name, String email, String password, String phone, String role) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("email", email);
        cv.put("password", password);
        cv.put("phone", phone);
        cv.put("role", role);
        cv.put("verified", 1);
        return db.insert("users", null, cv);
    }

    private void insertSport(SQLiteDatabase db, String name, String icon) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("icon", icon);
        db.insert("sports", null, cv);
    }

    private long insertTerrain(SQLiteDatabase db, long managerId, String sportName, String name,
                               String description, String address, String city, double price, double rating,
                               String equipments, String images, double latitude, double longitude) {
        ContentValues cv = new ContentValues();
        cv.put("manager_id", managerId);
        cv.put("sport_name", sportName);
        cv.put("name", name);
        cv.put("description", description);
        cv.put("address", address);
        cv.put("city", city);
        cv.put("price_per_hour", price);
        cv.put("rating", rating);
        cv.put("equipments", equipments);
        cv.put("images", images);
        cv.put("latitude", latitude);
        cv.put("longitude", longitude);
        cv.put("active", 1);
        long terrainId = db.insert("terrains", null, cv);
        if (terrainId != -1) {
            insertDefaultSchedule(db, terrainId);
        }
        return terrainId;
    }

    private void insertDefaultSchedule(SQLiteDatabase db, long terrainId) {
        for (int day = 1; day <= 7; day++) {
            ContentValues cv = new ContentValues();
            cv.put("terrain_id", terrainId);
            cv.put("day_of_week", day);
            cv.put("opens_at", "08:00");
            cv.put("closes_at", "23:00");
            cv.put("slot_minutes", 60);
            cv.put("is_open", 1);
            db.insert("terrain_schedule", null, cv);
        }
    }
}
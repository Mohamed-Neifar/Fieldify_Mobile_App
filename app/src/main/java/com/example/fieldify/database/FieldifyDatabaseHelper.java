package com.example.fieldify.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class FieldifyDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "fieldify_local.db";
    private static final int DATABASE_VERSION = 4;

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

        insertInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN profile_image_uri TEXT");
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE notifications (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "title TEXT NOT NULL, " +
                "message TEXT NOT NULL, " +
                "created_at TEXT NOT NULL, " +
                "is_read INTEGER NOT NULL DEFAULT 0)");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE terrains ADD COLUMN latitude REAL");
            db.execSQL("ALTER TABLE terrains ADD COLUMN longitude REAL");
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

    private void insertTerrain(SQLiteDatabase db, long managerId, String sportName, String name,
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
        db.insert("terrains", null, cv);
    }
}
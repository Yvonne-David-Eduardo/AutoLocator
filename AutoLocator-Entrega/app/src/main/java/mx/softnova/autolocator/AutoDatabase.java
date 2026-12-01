package mx.softnova.autolocator;

import android.content.Context;
import androidx.room.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Expense.class, Parking.class}, version = 1, exportSchema = false)
public abstract class AutoDatabase extends RoomDatabase {
    private static AutoDatabase instance;
    static final ExecutorService executor = Executors.newSingleThreadExecutor();

    static synchronized AutoDatabase get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    AutoDatabase.class, "autolocator.db").build();
        }
        return instance;
    }

    public abstract Records records();

    @Dao public interface Records {
        @Query("SELECT * FROM gasto ORDER BY day DESC, id DESC") List<Expense> expenses();
        @Query("SELECT COALESCE(SUM(cents), 0) FROM gasto WHERE day >= :start AND day < :end")
        long total(long start, long end);
        @Insert void insert(Expense expense);
        @Update void update(Expense expense);
        @Delete void delete(Expense expense);
        @Query("SELECT * FROM estacionamiento WHERE active = 1 ORDER BY recordedAt DESC, id DESC LIMIT 1")
        Parking activeParking();
        @Insert long insert(Parking parking);
        @Query("UPDATE estacionamiento SET active = 0 WHERE id = :id") void finishParking(long id);
    }
}

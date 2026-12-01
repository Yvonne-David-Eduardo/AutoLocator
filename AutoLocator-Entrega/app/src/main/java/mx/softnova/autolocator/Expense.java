package mx.softnova.autolocator;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "gasto")
public class Expense {
    @PrimaryKey(autoGenerate = true) public long id;
    public long cents;
    @NonNull public String category = "";
    public long day;
    public String photoUri;
}

package mx.softnova.autolocator;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "estacionamiento")
public class Parking {
    @PrimaryKey(autoGenerate = true) public long id;
    public double latitude;
    public double longitude;
    public long recordedAt;
    public boolean active;
    public String photoUri;
}

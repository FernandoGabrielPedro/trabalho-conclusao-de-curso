package fernandog.tcc;

import java.io.Serializable;

public class SerializableMob implements Serializable {
    public static final String ENEMY_ID = "";

    public int HT = 0;
    public int HP = 0;
    public int Alignment = 0;
    public int paralysed	    = 0;
    public boolean rooted		= false;
    public boolean flying		= false;
    public int invisible		= 0;
}

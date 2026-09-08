package fernandog.tcc;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

import java.io.Serializable;

public class PixelDungeonTile implements Serializable {
    public int linearPos;
    public int posX;
    public int posY;

    public int heroFOV = -1;
    public int mapped = -1;
    public int pit = -1;
    public int passable = -1;
    public int solid = -1;
    public int water = -1;

    public int trap = -1;
    public SerializableMob mob = null;
}

package fernandog.tcc;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

import java.io.Serializable;

public class PixelDungeonTile implements Serializable {
    public int linearPos;
    public int posX;
    public int posY;
    public boolean heroFOV;
    public boolean mapped;
    public boolean pit;
    public boolean passable;
    public boolean solid;
    public boolean water;

    public boolean trap = false;
    public SerializableMob mob = null;
}

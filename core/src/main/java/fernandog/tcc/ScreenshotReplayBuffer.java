package fernandog.tcc;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fixed-capacity reservoir of collected frames, used to fine-tune the
 * autoencoder between generations without forgetting older gameplay.
 */
public class ScreenshotReplayBuffer implements Serializable {

    private final int capacity;
    public final List<byte[]> buffer = new ArrayList<>();
    private final Random rand = new Random();
    private int seenCount = 0;

    public ScreenshotReplayBuffer(int capacity) {
        this.capacity = capacity;
    }

    /** Reservoir sampling: keeps a bounded, roughly-uniform sample over all frames ever seen. */
    public void add(byte[] frame) {
        seenCount++;
        if (buffer.size() < capacity) {
            buffer.add(frame);
        } else {
            int replaceIndex = rand.nextInt(seenCount);
            if (replaceIndex < capacity) {
                buffer.set(replaceIndex, frame);
            }
        }
    }

    public byte[][] toArray() {
        return buffer.toArray(new byte[0][]);
    }

    public int capacity() {
        return capacity;
    }

    public int size() {
        return buffer.size();
    }

    public void save(File file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(this);
        }
    }

    public void clear() {
        buffer.clear();
    }

    public static ScreenshotReplayBuffer load(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (ScreenshotReplayBuffer) in.readObject();
        }
    }
}
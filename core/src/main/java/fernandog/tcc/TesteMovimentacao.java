package fernandog.tcc;

import com.watabou.input.KeyEvent;
import fernandog.tcc.Keycodes;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.jar.JarFile;

public class TesteMovimentacao {
    public static int num = 0;
    public static Runnable runnable = new Runnable() {
        @Override
        public void run() {
            try {
                Thread.sleep(1000);
//                KeyEvent.addKeyEvent(new KeyEvent(Keycodes.NORTH, true));
                ExecuteMov();
            } catch(InterruptedException e) { }
        }
    };
    public static Thread t;
    //Executor Service??

    public static void ExecuteMov() {
        switch(num) {
            case 0:
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.NORTH, true ) );
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.NORTH, false ) );
                break;
            case 1:
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.EAST, true ) );
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.EAST, false ) );
                break;
            case 2:
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.SOUTH, true ) );
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.SOUTH, false ) );
                break;
            case 3:
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.WEST, true ) );
                KeyEvent.addKeyEvent( new KeyEvent( Keycodes.WEST, false ) );
                break;
        }
        num = (num + 1) % 4;
    }



//    public static void Execute() {
//        Thread t = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                try {
//                    Instrumentation inst = new Instrumentation();
//                    Thread.sleep(50);
//                    inst.sendKey
//                } catch(InterruptedException e) {
//                    System.out.println("a");
//                }
//            }
//        });
//        t.start();
//    }
}

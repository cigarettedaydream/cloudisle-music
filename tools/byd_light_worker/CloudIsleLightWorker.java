import android.content.Context;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.*;

public class CloudIsleLightWorker {
    static Object mgr;
    static Class<?> mc, ids;
    static Method getInt, setInt, setIntArray;

    static int fid(String n) throws Exception { return ids.getField(n).getInt(null); }
    static int get(String n) throws Exception { return ((Number) getInt.invoke(mgr, 1023, fid(n))).intValue(); }
    static String read() throws Exception {
        return "hasLamp=" + get("SET_HAS_INTERIOR_ATMOSPHERE_LAMP")
            + " frontColor=" + get("SET_IAL_FRONT_COLOR")
            + " backColor=" + get("SET_IAL_BACK_COLOR")
            + " frontBrightness=" + get("SET_IAL_FRONT_BRIGHTNESS")
            + " backBrightness=" + get("SET_IAL_BACK_BRIGHTNESS")
            + " area=" + get("SET_INTERIOR_ATMOSPHERE_LAMP_AREA");
    }
    static void init() throws Exception {
        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        Object main = at.getMethod("systemMain").invoke(null);
        Context sys = (Context) at.getMethod("getSystemContext").invoke(main);
        Context ctx = sys.createPackageContext("com.android.shell", 0);
        mc = Class.forName("android.hardware.bydauto.BYDAutoDeviceManager");
        mgr = mc.getMethod("getInstance", Context.class).invoke(null, ctx);
        ids = Class.forName("android.hardware.bydauto.BYDAutoFeatureIds$Setting");
        getInt = mc.getMethod("getInt", int.class, int.class);
        setInt = mc.getMethod("setInt", int.class, int.class, int.class);
        for (Method m : mc.getMethods()) if (m.getName().equals("setIntArray") && m.getParameterTypes().length == 3) setIntArray = m;
    }
    static int set(int color, int brightness, int area) throws Exception {
        int[] names = {fid("SET_INTERIOR_ATMOSPHERE_LAMP_COLOR_SET"), fid("SET_INTERIOR_ATMOSPHERE_LAMP_BRIGHTNESS_SET"), fid("SET_INTERIOR_ATMOSPHERE_LAMP_AREA_SET")};
        int[] vals = {color, brightness, area};
        return ((Number) setIntArray.invoke(mgr, 1023, names, vals)).intValue();
    }
    public static void main(String[] args) throws Exception {
        init();
        System.out.println("READY");
        System.out.flush();
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while ((line = br.readLine()) != null) {
            try {
                if (line.equals("ping")) {
                    System.out.println("PONG");
                } else if (line.equals("read")) {
                    System.out.println("STATE " + read());
                } else if (line.startsWith("set ")) {
                    String[] p = line.split(" ");
                    int color = Integer.parseInt(p[1]);
                    int brightness = Math.max(0, Math.min(6, Integer.parseInt(p[2])));
                    int area = Integer.parseInt(p[3]);
                    int r = set(color, brightness, area);
                    // 单独再写一次亮度，部分车机只在单个 setInt 事件上刷新物理灯亮度。
                    setInt.invoke(mgr, 1023, fid("SET_INTERIOR_ATMOSPHERE_LAMP_BRIGHTNESS_SET"), brightness);
                    System.out.println("OK " + r + " " + read());
                } else if (line.equals("quit")) {
                    break;
                } else {
                    System.out.println("ERR unknown");
                }
            } catch (Throwable t) {
                System.out.println("ERR " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            System.out.println("done");
            System.out.flush();
        }
    }
}

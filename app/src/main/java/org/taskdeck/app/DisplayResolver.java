package org.taskdeck.app;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import java.util.ArrayList;
import java.util.List;

/** Picks the screen TaskDeck opens on. Single-screen devices keep Android's default placement. */
final class DisplayResolver {
    static final String LAUNCH_SCREEN="launchScreen", LAST_DISPLAY="lastDisplay";
    static final String MAIN="main", SECONDARY="secondary", LAST="last";
    static final int NONE=Display.INVALID_DISPLAY;

    private DisplayResolver(){}

    /** Built-in screens that can show TaskDeck: the default display first, then public non-default displays by ID. */
    // TODO: count only built-in screens. Today any public second display qualifies, so a single-screen phone
    // connected to a TV or monitor (USB-C/HDMI, possibly wireless casting) is treated as dual-screen and TaskDeck
    // opens on the external display. Fix on API 31+: keep a display only if
    // getDeviceProductInfo()?.getConnectionToSinkType()==DeviceProductInfo.CONNECTION_TO_SINK_BUILT_IN
    // (both Duo screens report built-in); below API 31, treat the device as single-screen. Needs testing with an external display.
    static List<Integer> screens(Context context){
        List<Integer> ids=new ArrayList<>();
        DisplayManager manager=context.getSystemService(DisplayManager.class);
        if(manager==null) return ids;
        for(Display display:manager.getDisplays()){
            if(!display.isValid() || (display.getFlags()&Display.FLAG_PRIVATE)!=0) continue;
            ids.add(display.getDisplayId());
        }
        ids.sort((a,b)->a==Display.DEFAULT_DISPLAY?-1:b==Display.DEFAULT_DISPLAY?1:Integer.compare(a,b));
        return ids;
    }

    static boolean dualScreen(Context context){ return screens(context).size()>1; }

    /** Pure choice, so it can be tested without displays: NONE leaves placement to Android. */
    static int choose(List<Integer> screens,String mode,int last){
        if(screens.size()<2 || !screens.contains(Display.DEFAULT_DISPLAY)) return NONE;
        int secondary=screens.get(1);
        if(MAIN.equals(mode)) return Display.DEFAULT_DISPLAY;
        if(LAST.equals(mode)) return screens.contains(last)?last:secondary;
        return secondary;
    }

    static int target(Context context,SharedPreferences prefs){
        return choose(screens(context),prefs.getString(LAUNCH_SCREEN,SECONDARY),prefs.getInt(LAST_DISPLAY,NONE));
    }

    /** Launch options for the preferred screen, or null when Android should decide. */
    static Bundle options(Context context,SharedPreferences prefs){
        int display=target(context,prefs);
        return display==NONE?null:ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle();
    }

    @SuppressWarnings("deprecation")
    static int current(Activity activity){
        Display display=null;
        if(Build.VERSION.SDK_INT>=30) try { display=activity.getDisplay(); } catch(UnsupportedOperationException detached){ display=null; }
        if(display==null && activity.getWindowManager()!=null) display=activity.getWindowManager().getDefaultDisplay();
        return display==null?NONE:display.getDisplayId();
    }
}

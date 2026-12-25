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
import org.json.JSONException;
import org.json.JSONObject;

/** Picks the screen TaskDeck opens on and which screen is on top. Single-screen devices keep Android's default placement. */
final class DisplayResolver {
    static final String LAUNCH_SCREEN="launchScreen", LAST_DISPLAY="lastDisplay", TOP_DISPLAY="topDisplay";
    /** launchScreen values: physical position, so the UI reads the same whichever display is the main one. */
    static final String TOP="top", BOTTOM="bottom", LAST="last";
    /** topDisplay values: the main display is on top by default; add-on screens can put it at the bottom. */
    static final String MAIN="main", SECONDARY="secondary";
    /** dockScreen: where Dock apps that are not running open; SAME keeps Android's default, TaskDeck's own screen. */
    static final String DOCK_SCREEN="dockScreen", SAME="same";
    /** taskScreens: JSON map of recent task ID to the screen it was last seen on, so an app Android stopped reopens there. Not backed up. */
    static final String TASK_SCREENS="taskScreens";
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

    /** {top, bottom} display IDs from the main and first secondary display; fewer than two screens gives the list unchanged. */
    static List<Integer> order(List<Integer> screens,String topDisplay){
        if(screens.size()<2) return new ArrayList<>(screens);
        int main=screens.get(0),secondary=screens.get(1);
        return SECONDARY.equals(topDisplay)?List.of(secondary,main):List.of(main,secondary);
    }

    /** Pure choice, so it can be tested without displays: NONE leaves placement to Android. Bottom is the default. */
    static int choose(List<Integer> screens,String mode,int last,String topDisplay){
        if(screens.size()<2 || !screens.contains(Display.DEFAULT_DISPLAY)) return NONE;
        List<Integer> order=order(screens,topDisplay);
        if(TOP.equals(mode)) return order.get(0);
        if(LAST.equals(mode)) return screens.contains(last)?last:order.get(1);
        return order.get(1);
    }

    /** Screen for a Dock app that is not running yet; NONE leaves it on TaskDeck's screen. */
    static int dock(List<Integer> screens,String mode,String topDisplay){
        if(screens.size()<2 || !screens.contains(Display.DEFAULT_DISPLAY)) return NONE;
        List<Integer> order=order(screens,topDisplay);
        return TOP.equals(mode)?order.get(0):BOTTOM.equals(mode)?order.get(1):NONE;
    }

    /** The top or bottom screen that TaskDeck is not on, or NONE when it is on neither. */
    static int other(List<Integer> screens,int current,String topDisplay){
        if(screens.size()<2) return NONE;
        List<Integer> order=order(screens,topDisplay);
        return order.get(0)==current?order.get(1):order.get(1)==current?order.get(0):NONE;
    }

    /** Running tasks update their screen; tasks that left recents (closed in TaskDeck, a launcher or Recents) are forgotten. */
    static JSONObject rememberTasks(JSONObject old,List<JSONObject> tasks,List<Integer> screens){
        JSONObject next=new JSONObject();
        for(JSONObject task:tasks){
            String id=String.valueOf(task.optInt("id",-1)); int display=task.optInt("displayId",NONE);
            try { if(task.optBoolean("running") && screens.contains(display)) next.put(id,display); else if(old.has(id)) next.put(id,old.optInt(id)); }
            catch(JSONException ignored){}
        }
        return next;
    }

    /** Screen to restart a stopped task on, or NONE to let Android choose. Running tasks always keep their own screen. */
    static int reopen(JSONObject remembered,JSONObject task,List<Integer> screens){
        if(task.optBoolean("running",true) || screens.size()<2) return NONE;
        int display=remembered.optInt(String.valueOf(task.optInt("id",-1)),NONE);
        return screens.contains(display)?display:NONE;
    }

    static int target(Context context,SharedPreferences prefs){
        return choose(screens(context),prefs.getString(LAUNCH_SCREEN,BOTTOM),prefs.getInt(LAST_DISPLAY,NONE),prefs.getString(TOP_DISPLAY,MAIN));
    }

    /** Launch options for the preferred screen, or null when Android should decide. */
    static Bundle options(Context context,SharedPreferences prefs){
        return on(target(context,prefs));
    }

    static Bundle on(int display){ return display==NONE?null:ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle(); }

    @SuppressWarnings("deprecation")
    static int current(Activity activity){
        Display display=null;
        if(Build.VERSION.SDK_INT>=30) try { display=activity.getDisplay(); } catch(UnsupportedOperationException detached){ display=null; }
        if(display==null && activity.getWindowManager()!=null) display=activity.getWindowManager().getDefaultDisplay();
        return display==null?NONE:display.getDisplayId();
    }
}

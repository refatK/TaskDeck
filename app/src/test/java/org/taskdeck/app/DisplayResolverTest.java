package org.taskdeck.app;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=33)
public class DisplayResolverTest {
    private static final List<Integer> DUO=List.of(0,2);
    @Test public void singleScreenLeavesPlacementToAndroid(){
        for(String mode:List.of("top","bottom","last")) assertEquals(DisplayResolver.NONE,DisplayResolver.choose(List.of(0),mode,0,"main"));
        assertEquals(DisplayResolver.NONE,DisplayResolver.choose(List.of(),"bottom",DisplayResolver.NONE,"main"));
    }
    @Test public void mainDisplayIsOnTopByDefaultAndBottomIsTheDefaultLaunchScreen(){
        assertEquals(List.of(0,2),DisplayResolver.order(DUO,"main"));
        assertEquals(List.of(0,2),DisplayResolver.order(DUO,null));
        assertEquals(2,DisplayResolver.choose(DUO,"bottom",DisplayResolver.NONE,"main"));
        assertEquals(2,DisplayResolver.choose(DUO,null,DisplayResolver.NONE,null));
        assertEquals(0,DisplayResolver.choose(DUO,"top",2,"main"));
        assertEquals(4,DisplayResolver.choose(List.of(0,4,7),"bottom",DisplayResolver.NONE,"main"));
    }
    @Test public void secondaryOnTopSwapsTopAndBottom(){
        assertEquals(List.of(2,0),DisplayResolver.order(DUO,"secondary"));
        assertEquals(2,DisplayResolver.choose(DUO,"top",DisplayResolver.NONE,"secondary"));
        assertEquals(0,DisplayResolver.choose(DUO,"bottom",DisplayResolver.NONE,"secondary"));
        assertEquals(List.of(0),DisplayResolver.order(List.of(0),"secondary"));
    }
    @Test public void lastUsedFallsBackToBottomWhenThatScreenIsGone(){
        assertEquals(0,DisplayResolver.choose(DUO,"last",0,"main"));
        assertEquals(2,DisplayResolver.choose(DUO,"last",2,"main"));
        assertEquals(2,DisplayResolver.choose(DUO,"last",9,"main"));
        assertEquals(0,DisplayResolver.choose(DUO,"last",DisplayResolver.NONE,"secondary"));
    }
    @Test public void screenSettingsAreBackedUpAndValidated() throws Exception {
        JSONObject settings=new JSONObject().put("launchScreen","top").put("topDisplay","secondary");
        String document=new JSONObject().put("format","TaskDeck settings").put("version",1).put("settings",settings).toString();
        JSONObject clean=SettingsBackup.validate(document);
        assertEquals("top",clean.getString("launchScreen")); assertEquals("secondary",clean.getString("topDisplay"));
        for(String[] bad:new String[][]{{"launchScreen","main"},{"topDisplay","bottom"}}){
            JSONObject values=new JSONObject().put(bad[0],bad[1]);
            String invalid=new JSONObject().put("format","TaskDeck settings").put("version",1).put("settings",values).toString();
            assertThrows(JSONException.class,()->SettingsBackup.validate(invalid));
        }
    }
}

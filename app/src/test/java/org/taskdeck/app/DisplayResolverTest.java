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
        for(String mode:List.of("main","secondary","last")) assertEquals(DisplayResolver.NONE,DisplayResolver.choose(List.of(0),mode,0));
        assertEquals(DisplayResolver.NONE,DisplayResolver.choose(List.of(),"secondary",DisplayResolver.NONE));
    }
    @Test public void secondaryIsTheDefaultAndUsesTheFirstNonDefaultScreen(){
        assertEquals(2,DisplayResolver.choose(DUO,"secondary",DisplayResolver.NONE));
        assertEquals(2,DisplayResolver.choose(DUO,null,DisplayResolver.NONE));
        assertEquals(4,DisplayResolver.choose(List.of(0,4,7),"secondary",DisplayResolver.NONE));
        assertEquals(0,DisplayResolver.choose(DUO,"main",2));
    }
    @Test public void lastUsedFallsBackToSecondaryWhenThatScreenIsGone(){
        assertEquals(0,DisplayResolver.choose(DUO,"last",0));
        assertEquals(2,DisplayResolver.choose(DUO,"last",2));
        assertEquals(2,DisplayResolver.choose(DUO,"last",9));
        assertEquals(2,DisplayResolver.choose(DUO,"last",DisplayResolver.NONE));
    }
    @Test public void launchScreenIsBackedUpAndValidated() throws Exception {
        JSONObject settings=new JSONObject().put("launchScreen","main");
        String document=new JSONObject().put("format","TaskDeck settings").put("version",1).put("settings",settings).toString();
        assertEquals("main",SettingsBackup.validate(document).getString("launchScreen"));
        settings.put("launchScreen","left");
        String invalid=new JSONObject().put("format","TaskDeck settings").put("version",1).put("settings",settings).toString();
        assertThrows(JSONException.class,()->SettingsBackup.validate(invalid));
    }
}

package dev.rgdock;
import android.service.quicksettings.*;
public final class ScreenTile extends TileService {
    @Override public void onStartListening(){Tile t=getQsTile();if(t!=null){t.setState(Session.get(this).status==null?Tile.STATE_UNAVAILABLE:Tile.STATE_ACTIVE);t.updateTile();}}
    @Override public void onClick(){Session s=Session.get(this);s.jobs.execute(()->{try{var state=s.bridge.request("status");s.call(new org.json.JSONObject().put("op","screen").put("mode",state.optString("screen","on").equals("on")?"power":"on"));}catch(Exception e){s.message=e.getMessage();}});}
}

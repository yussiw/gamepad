package com.example.gamepadoverlay;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ProfileStore {
    private static final String PREF="gamepad_profiles";
    private static final String PROFILES="profiles";
    private static final String ACTIVE="active";
    private ProfileStore(){}

    private static SharedPreferences prefs(Context c){ return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static JSONArray all(Context c){
        String raw=prefs(c).getString(PROFILES,null);
        if(raw!=null) try{return new JSONArray(raw);}catch(Exception ignored){}
        JSONArray a=new JSONArray();
        a.put(defaultProfile());
        prefs(c).edit().putString(PROFILES,a.toString()).putString(ACTIVE,"Padrão").apply();
        return a;
    }

    private static JSONObject defaultProfile(){
        JSONObject p=new JSONObject();
        JSONArray b=new JSONArray();
        try{
            p.put("name","Padrão");
            add(b,"▲",19,KeyCode.UP,.105,.72);
            add(b,"◀",21,KeyCode.LEFT,.035,.80);
            add(b,"▼",20,KeyCode.DOWN,.105,.80);
            add(b,"▶",22,KeyCode.RIGHT,.175,.80);
            add(b,"Esc",111,1,.64,.72);
            add(b,"F1",131,1,.72,.72);
            add(b,"F3",133,1,.80,.72);
            add(b,"F4",134,1,.88,.72);
            add(b,"7",16,1,.72,.81);
            add(b,"⌫",67,3,.80,.81);
            add(b,"Space",62,4,.72,.90);
            p.put("buttons",b);
        }catch(Exception ignored){}
        return p;
    }

    private static void add(JSONArray a,String label,int code,int width,double x,double y)throws Exception{
        JSONObject o=new JSONObject();o.put("label",label);o.put("code",code);o.put("width",width);o.put("x",x);o.put("y",y);a.put(o);
    }

    public static String active(Context c){all(c);return prefs(c).getString(ACTIVE,"Padrão");}
    public static void setActive(Context c,String name){prefs(c).edit().putString(ACTIVE,name).apply();}
    public static JSONObject get(Context c,String name){
        JSONArray a=all(c);
        for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p!=null&&name.equals(p.optString("name")))return p;}
        return null;
    }
    public static boolean save(Context c,JSONObject profile){
        try{
            JSONArray old=all(c), next=new JSONArray();String name=profile.getString("name");
            for(int i=0;i<old.length();i++){JSONObject p=old.getJSONObject(i);if(!name.equals(p.optString("name")))next.put(p);}
            next.put(profile);prefs(c).edit().putString(PROFILES,next.toString()).apply();return true;
        }catch(Exception e){return false;}
    }
    public static boolean create(Context c,String name){
        if(name==null||name.trim().isEmpty()||get(c,name.trim())!=null)return false;
        try{JSONObject p=defaultProfile();p.put("name",name.trim());return save(c,p);}catch(Exception e){return false;}
    }
    public static void delete(Context c,String name){
        if("Padrão".equals(name))return;
        JSONArray old=all(c),next=new JSONArray();
        for(int i=0;i<old.length();i++){JSONObject p=old.optJSONObject(i);if(p!=null&&!name.equals(p.optString("name")))next.put(p);}
        prefs(c).edit().putString(PROFILES,next.toString()).apply();
        if(name.equals(active(c)))setActive(c,"Padrão");
    }
    public static final class KeyCode{
        public static final int UP=19,LEFT=21,DOWN=20,RIGHT=22;
    }
}

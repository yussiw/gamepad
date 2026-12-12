package com.example.gamepadoverlay;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import org.json.JSONArray;
import org.json.JSONObject;

public class GamepadEditorActivity extends Activity {
    private String selected="Padrão";
    private JSONObject profile;
    private FrameLayout preview;
    private LinearLayout root, profileBar;
    private int buttonDp=48;

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        selected=ProfileStore.active(this);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(12),dp(16),dp(12));
        TextView title=new TextView(this);title.setText("Gamepad Editor");title.setTextSize(23);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        TextView subtitle=new TextView(this);subtitle.setText("Perfis salvos");subtitle.setTextSize(13);root.addView(subtitle);
        profileBar=new LinearLayout(this);profileBar.setOrientation(LinearLayout.HORIZONTAL);root.addView(profileBar);
        preview=new FrameLayout(this);preview.setBackground(round(0xFF20232B,dp(16)));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1);pp.topMargin=dp(12);pp.bottomMargin=dp(10);root.addView(preview,pp);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(action("Adicionar",v->addButton()),new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(action("Salvar",v->save()),new LinearLayout.LayoutParams(0,-2,1));
        root.addView(actions);
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.addView(action("Novo perfil",v->newProfile()),new LinearLayout.LayoutParams(0,-2,1));
        bottom.addView(action("Ativar",v->{ProfileStore.setActive(this,selected);Toast.makeText(this,"Gamepad ativado: "+selected,Toast.LENGTH_SHORT).show();}),new LinearLayout.LayoutParams(0,-2,1));
        bottom.addView(action("Excluir",v->deleteProfile()),new LinearLayout.LayoutParams(0,-2,1));
        root.addView(bottom);
        setContentView(root);
        loadProfile();
    }

    private void refreshProfiles(){
        profileBar.removeAllViews();
        JSONArray a=ProfileStore.all(this);
        for(int i=0;i<a.length();i++){
            JSONObject p=a.optJSONObject(i);if(p==null)continue;
            String n=p.optString("name");
            Button b=new Button(this);b.setText(n.equals(selected)?"✓ "+n:n);b.setTextSize(11);
            b.setOnClickListener(v->{saveQuietly();selected=n;loadProfile();});
            profileBar.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
        }
    }

    private void loadProfile(){
        profile=ProfileStore.get(this,selected);
        if(profile==null){selected="Padrão";profile=ProfileStore.get(this,selected);}
        refreshProfiles();drawButtons();
    }

    private void drawButtons(){
        preview.removeAllViews();if(profile==null)return;
        JSONArray a=profile.optJSONArray("buttons");if(a==null)return;
        preview.post(()->{
            for(int i=0;i<a.length();i++){
                JSONObject o=a.optJSONObject(i);if(o==null)continue;
                TextView t=new TextView(this);t.setText(o.optString("label"));t.setTextColor(Color.WHITE);t.setTextSize(13);t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER);t.setBackground(round(0xAA596579,dp(10)));
                int w=Math.max(1,o.optInt("width",1));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(buttonDp*w),dp(buttonDp));
                lp.leftMargin=(int)(Math.max(0,Math.min(1,o.optDouble("x",.1)))*Math.max(1,preview.getWidth()-dp(buttonDp*w)));
                lp.topMargin=(int)(Math.max(0,Math.min(1,o.optDouble("y",.7)))*Math.max(1,preview.getHeight()-dp(buttonDp)));
                t.setTag(i);
                t.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int ox,oy;
                    public boolean onTouch(View v,MotionEvent e){
                        FrameLayout.LayoutParams q=(FrameLayout.LayoutParams)v.getLayoutParams();
                        if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=q.leftMargin;oy=q.topMargin;return true;}
                        if(e.getAction()==MotionEvent.ACTION_MOVE){q.leftMargin=Math.max(0,Math.min(preview.getWidth()-v.getWidth(),ox+(int)(e.getRawX()-sx)));q.topMargin=Math.max(0,Math.min(preview.getHeight()-v.getHeight(),oy+(int)(e.getRawY()-sy)));v.setLayoutParams(q);return true;}
                        if(e.getAction()==MotionEvent.ACTION_UP){int index=(Integer)v.getTag();try{JSONObject item=a.getJSONObject(index);item.put("x",q.leftMargin/(double)Math.max(1,preview.getWidth()-v.getWidth()));item.put("y",q.topMargin/(double)Math.max(1,preview.getHeight()-v.getHeight()));}catch(Exception ignored){}return true;}
                        return true;
                    }});
                t.setOnLongClickListener(v->{removeButton((Integer)v.getTag());return true;});
                preview.addView(t,lp);
            }
        });
    }

    private void addButton(){
        String[] labels={"Enter","Tab","Shift","Ctrl","Alt","A","B","C","D","W","S","1","2","3","←","↑","↓","→","F2","F5"};
        int[] codes={66,61,59,113,57,29,30,31,32,51,47,8,9,10,21,19,20,22,132,135};
        new AlertDialog.Builder(this).setTitle("Adicionar botão").setItems(labels,(d,which)->{
            try{JSONArray a=profile.optJSONArray("buttons");JSONObject o=new JSONObject();o.put("label",labels[which]);o.put("code",codes[which]);o.put("width",1);o.put("x",.45);o.put("y",.45);a.put(o);drawButtons();}catch(Exception ignored){}
        }).show();
    }
    private void removeButton(int index){
        JSONArray old=profile.optJSONArray("buttons"),next=new JSONArray();
        for(int i=0;i<old.length();i++)if(i!=index)next.put(old.optJSONObject(i));
        try{profile.put("buttons",next);}catch(Exception ignored){}drawButtons();
    }
    private void save(){saveQuietly();Toast.makeText(this,"Perfil salvo: "+selected,Toast.LENGTH_SHORT).show();}
    private void saveQuietly(){if(profile!=null)ProfileStore.save(this,profile);}
    private void newProfile(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Nome do gamepad");
        new AlertDialog.Builder(this).setTitle("Novo gamepad").setView(input).setPositiveButton("Criar",(d,w)->{
            String name=input.getText().toString().trim();
            if(ProfileStore.create(this,name)){selected=name;loadProfile();}else Toast.makeText(this,"Nome vazio ou já existente.",Toast.LENGTH_SHORT).show();
        }).setNegativeButton("Cancelar",null).show();
    }
    private void deleteProfile(){
        if("Padrão".equals(selected)){Toast.makeText(this,"O perfil padrão não pode ser excluído.",Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setMessage("Excluir o perfil "+selected+"?").setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(d,w)->{ProfileStore.delete(this,selected);selected="Padrão";loadProfile();}).show();
    }
    private Button action(String text,View.OnClickListener l){Button b=new Button(this);b.setText(text);b.setOnClickListener(l);return b;}
    private GradientDrawable round(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(radius);return g;}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
}

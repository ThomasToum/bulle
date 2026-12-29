package fr.bulle.dictee;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

public final class Accueil extends Activity {
    private static final int INK=0xff133630, GREEN=0xff006956, SUB=0xff4a655e, MINT=0xffd5f7e3;
    private SharedPreferences prefs;
    private TextView status, info;
    private Button mic, service;
    private int dp(int d) { return Math.round(d*getResources().getDisplayMetrics().density); }
    private GradientDrawable bg(int color,int radius) {
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }
    private LinearLayout stack() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private void add(LinearLayout parent,View child,int gap) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        lp.topMargin=dp(gap);
        parent.addView(child,lp);
    }
    private LinearLayout card(LinearLayout root) {
        LinearLayout l=stack(); l.setPadding(dp(18),dp(17),dp(18),dp(18));
        l.setBackground(bg(Color.WHITE,23)); add(root,l,14); return l;
    }
    private TextView text(LinearLayout parent,String s,int size,int color,boolean bold,int gap) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setLineSpacing(0,1.08f); t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));
        add(parent,t,gap); return t;
    }
    private Button action(LinearLayout l,String label,View.OnClickListener onClick) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(15);
        b.setMinHeight(dp(50)); b.setElevation(0); b.setStateListAnimator(null);
        b.setPadding(dp(12),dp(8),dp(12),dp(8)); b.setOnClickListener(onClick);
        paint(b,false); add(l,b,10); return b;
    }
    private void paint(Button b,boolean done) {
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33002211),bg(done?MINT:GREEN,16),null));
        b.setTextColor(done?INK:Color.WHITE);
    }
    private void option(LinearLayout l,String label,String key,boolean fallback) {
        Switch s=new Switch(this); s.setText(label); s.setTextColor(INK); s.setTextSize(16);
        s.setMinHeight(dp(50)); s.setSwitchPadding(dp(10)); s.setChecked(prefs.getBoolean(key,fallback));
        s.setOnCheckedChangeListener((v,yes)->{prefs.edit().putBoolean(key,yes).apply(); refresh();});
        add(l,s,2);
    }
    private void settings() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
    }
    private boolean hasMic() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
    }
    private boolean hasService() {
        for (AccessibilityServiceInfo s:getSystemService(AccessibilityManager.class)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (getPackageName().equals(s.getResolveInfo().serviceInfo.packageName)) return true;
        }
        return false;
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs=getSharedPreferences("bulle",MODE_PRIVATE);
        ScrollView scroll=new ScrollView(this);
        scroll.setClipToPadding(false);
        getWindow().setDecorFitsSystemWindows(false);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(a.left,a.top,a.right,a.bottom); return WindowInsets.CONSUMED;
        });
        LinearLayout root=stack();
        root.setPadding(dp(18),dp(24),dp(18),dp(30));
        scroll.addView(root,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this); icon.setImageResource(getApplicationInfo().icon);
        row.addView(icon,dp(50),dp(50));
        LinearLayout titles=stack(); titles.setPadding(dp(12),0,0,0);
        text(titles,"Bulle",30,INK,true,0);
        text(titles,"Français  ·  TinyASR hors ligne",14,GREEN,false,0);
        row.addView(titles,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1)); add(root,row,0);

        LinearLayout test=card(root);
        status=text(test,"",20,INK,true,0);
        info=text(test,"",15,SUB,false,5);
        EditText field=new EditText(this);
        field.setHint("Touche ici pour essayer…"); field.setHintTextColor(SUB); field.setTextSize(17);
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setMinLines(2); field.setMaxLines(5); field.setSaveEnabled(false);
        field.setTextColor(INK); field.setBackground(bg(0xffeff5f1,15)); field.setGravity(Gravity.TOP);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        field.setPadding(dp(13),dp(14),dp(13),dp(14)); add(test,field,14);
        test.setFocusableInTouchMode(true); test.requestFocus();
        text(test,"Appuie sur le micro, parle, puis touche le carré rouge pour écrire. Maintiens le bouton pour annuler.",14,SUB,false,12);

        LinearLayout access=card(root);
        text(access,"Autorisations",19,INK,true,0);
        text(access,"Le micro ne s’active que sur ton geste. Le service d’accessibilité peut lire l’écran et écrire dans le champ actif. Bulle s’en sert pour repérer le clavier et insérer ta dictée.",15,SUB,false,7);
        mic=action(access,"Microphone",v->{
            if (hasMic()) settings(); else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10);
        });
        service=action(access,"Accessibilité",v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        text(access,"Dans Accessibilité, ouvre Applications installées, puis Bulle. Tu peux couper le service au même endroit.",14,SUB,false,11);

        LinearLayout options=card(root);
        text(options,"Bouton flottant",19,INK,true,0);
        option(options,"Afficher sur le clavier Samsung","show",true);
        option(options,"Arrêt après 2 s de silence","auto",false);
        text(options,"Fais glisser le micro pour le déplacer. Chaque dictée dure au maximum une minute.",14,SUB,false,6);
        paint(action(options,"Replacer le bouton",v->{
            prefs.edit().remove("x").remove("gap").apply();
            Toast.makeText(this,"Position réinitialisée",Toast.LENGTH_SHORT).show();
        }),true);
        text(root,"Bulle 0.1  ·  GPL v3+  ·  Silero VAD\nSans accès Internet ni historique audio.",13,SUB,false,19).setGravity(Gravity.CENTER);
        setContentView(scroll);
    }
    private void refresh() {
        boolean m=hasMic(), a=hasService(), k=Rules.samsung(Dictee.ime(this)), s=prefs.getBoolean("show",true);
        mic.setText(m ? "Micro autorisé · Gérer" : "1. Autoriser le micro");
        service.setText(a ? "Accessibilité activée · Gérer" : "2. Ouvrir l’accessibilité");
        paint(mic,m); paint(service,a);
        status.setText(!k ? "Clavier Samsung requis" : !s ? "Bulle en pause" : !m || !a ? "Préparer la dictée" : "Prêt pour un essai");
        info.setText(!k ? "Sélectionne le clavier Samsung comme clavier par défaut." : !s ? "Réactive le bouton dans les options ci-dessous." :
                !m || !a ? "Active les deux autorisations ci-dessous pour faire apparaître le micro." :
                "Ouvre le clavier dans ce brouillon. Rien ne sera envoyé.");
    }
    @Override protected void onResume() { super.onResume(); refresh(); }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] r) {
        super.onRequestPermissionsResult(code,p,r);
        refresh();
        if (code==10 && !hasMic()) new AlertDialog.Builder(this).setTitle("Micro désactivé")
            .setMessage("Pour dicter, autorise le microphone dans les paramètres de Bulle.")
            .setPositiveButton("Paramètres",(d,w)->settings()).setNegativeButton("Plus tard",null).show();
    }
}

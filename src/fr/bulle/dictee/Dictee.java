package fr.bulle.dictee;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.InputMethod;
import android.app.KeyguardManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.*;
import android.view.inputmethod.*;
import android.widget.Toast;
import java.util.concurrent.*;

public final class Dictee extends AccessibilityService {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private WindowManager windows;
    private WindowManager.LayoutParams layout;
    private Bouton button;
    private SharedPreferences prefs;
    private Record current;
    private EditorInfo target;
    private boolean attached, connected;
    private int keyboardTop, size, lastWindow=-1;
    private float dragX, dragY;
    private int startX, startY;
    private boolean moving;

    static String ime(Context c) {
        return Settings.Secure.getString(c.getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
    }

    private final Runnable refresh=this::update;
    private final Runnable afterAnimation=()->{ if (!attached && connected) update(); };
    private final ContentObserver observer=new ContentObserver(ui) {
        @Override public void onChange(boolean self) { hide(); schedule(); }
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(sp,key)->schedule();
    private final BroadcastReceiver screen=new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) hide(); else schedule();
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        if (connected) return;
        connected=true;
        prefs=getSharedPreferences("bulle",MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(changed);
        windows=getSystemService(WindowManager.class);
        size=dp(56);
        layout=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        layout.setFitInsetsTypes(0);
        layout.gravity=Gravity.TOP|Gravity.LEFT;
        layout.setTitle("Bulle");
        button=new Bouton(this);
        button.setOnClickListener(v->tap());
        button.setOnLongClickListener(v->{
            if (current!=null) { abort(); toast("Dictée annulée"); }
            return true;
        });
        button.setOnTouchListener(this::touch);
        getContentResolver().registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD),false,observer);
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);
        schedule();
    }

    @Override public InputMethod onCreateInputMethod() {
        return new InputMethod(this) {
            @Override public void onStartInput(EditorInfo info, boolean restarting) {
                super.onStartInput(info,restarting);
                abort();
                schedule();
            }
            @Override public void onFinishInput() {
                super.onFinishInput();
                hide();
                schedule();
            }
        };
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { schedule(); }
    private void schedule() {
        if (!connected) return;
        ui.removeCallbacks(refresh);
        ui.postDelayed(refresh,45);
        ui.removeCallbacks(afterAnimation);
        ui.postDelayed(afterAnimation,420);
    }
    private int dp(int d) { return Math.round(d*getResources().getDisplayMetrics().density); }
    private void update() {
        if (!connected) return;
        ui.removeCallbacks(refresh);
        try {
            InputMethod input=getInputMethod();
            EditorInfo info=input==null ? null : input.getCurrentInputEditorInfo();
            if (info==null || input.getCurrentInputConnection()==null) { hide(); return; }
            Rect max=windows.getCurrentWindowMetrics().getBounds();
            Rect keyboard=new Rect();
            int focus=-1;
            for (AccessibilityWindowInfo w:getWindows()) {
                if (w.isFocused() && w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION) focus=w.getId();
                if (w.getType()!=AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
                Rect b=new Rect();
                w.getBoundsInScreen(b);
                if (b.intersect(max) && b.height()>keyboard.height()) keyboard.set(b);
            }
            boolean unlocked=getSystemService(PowerManager.class).isInteractive()
                    && !getSystemService(KeyguardManager.class).isKeyguardLocked();
            if (focus<0 || !Rules.allow(ime(this),keyboard.height(),dp(80),unlocked,
                    prefs.getBoolean("show",true),
                    checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED,
                    info.inputType)) { hide(); return; }
            if (current!=null && (info!=target || focus!=lastWindow)) abort();
            lastWindow=focus;
            keyboardTop=keyboard.top;
            if (!moving) {
                int x=Math.round(prefs.getFloat("x",0.96f)*(max.width()-size));
                int y=keyboardTop-size-dp(prefs.getInt("gap",12));
                place(x,y);
            }
            if (!attached) {
                windows.addView(button,layout);
                attached=true;
            }
            // Extra check during capture, even if One UI drops a window event.
            ui.postDelayed(refresh,current==null ? 900 : 200);
        } catch (RuntimeException unavailable) { hide(); }
    }

    private void place(int x,int y) {
        Rect bounds=windows.getCurrentWindowMetrics().getBounds();
        x=Math.max(0,Math.min(x,bounds.width()-size));
        y=Math.max(dp(28),Math.min(y,keyboardTop-size-dp(4)));
        if (x==layout.x && y==layout.y) return;
        layout.x=x;
        layout.y=y;
        if (attached) windows.updateViewLayout(button,layout);
    }

    private boolean touch(View v,MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                moving=false;
                dragX=e.getRawX(); dragY=e.getRawY();
                startX=layout.x; startY=layout.y;
                break;
            case MotionEvent.ACTION_MOVE:
                int dx=Math.round(e.getRawX()-dragX), dy=Math.round(e.getRawY()-dragY);
                if (moving || Math.hypot(dx,dy)>ViewConfiguration.get(this).getScaledTouchSlop()) {
                    moving=true; v.cancelLongPress(); v.setPressed(false);
                    place(startX+dx,startY+dy);
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (moving) {
                    moving=false;
                    int width=windows.getCurrentWindowMetrics().getBounds().width();
                    prefs.edit().putFloat("x",layout.x/(float)Math.max(1,width-size))
                        .putInt("gap",Math.round((keyboardTop-size-layout.y)/getResources().getDisplayMetrics().density))
                        .apply();
                    return true;
                }
        }
        return false;
    }

    private void tap() {
        if (current!=null) {
            current.stop=true;
            button.setState(2);
            return;
        }
        update();
        if (!attached || !button.isAttachedToWindow()) return;
        target=getInputMethod().getCurrentInputEditorInfo();
        Record job=new Record(prefs.getBoolean("auto",false));
        current=job;
        button.setState(1);
        ui.post(pulse);
        ui.postDelayed(deadline,61000);
        worker.execute(()->{
            if (job.cancel) return;
            try {
                String text=job.run(this,()->ui.post(()->{if (job==current) button.setState(2);}));
                ui.post(()->finish(job,text,null));
            } catch (SecurityException e) {
                ui.post(()->finish(job,null,"Vérifie l’autorisation du micro."));
            } catch (Exception | LinkageError e) {
                ui.post(()->finish(job,null,"Dictée indisponible. Vérifie le micro et l’espace libre."));
            }
        });
    }
    private final Runnable pulse=new Runnable() {
        public void run() {
            if (current!=null && button.state==1) {
                button.level=current.level;
                button.invalidate();
                ui.postDelayed(this,85);
            }
        }
    };
    private final Runnable deadline=()->{ if (current!=null) current.stop=true; };

    private void finish(Record job,String text,String error) {
        if (job!=current) return;
        update();
        if (job!=current || !attached) return;
        abort();
        if (error!=null) { toast(error); return; }
        if (text.isEmpty()) { toast("Aucune voix détectée"); return; }
        try {
            InputMethod.AccessibilityInputConnection connection=getInputMethod().getCurrentInputConnection();
            if (connection==null) { toast("Champ de saisie fermé"); return; }
            SurroundingText around=null;
            try { around=connection.getSurroundingText(1,1,0); }
            catch (RuntimeException unsupported) { /* Spacing is optional. */ }
            if (around!=null) {
                CharSequence s=around.getText();
                int a=Math.min(around.getSelectionStart(),around.getSelectionEnd());
                int b=Math.max(around.getSelectionStart(),around.getSelectionEnd());
                if (a>=0 && b<=s.length()) text=Rules.spacing(text,
                        a>0 ? s.subSequence(a-1,a).toString() : "",
                        b<s.length() ? s.subSequence(b,b+1).toString() : "");
            }
            connection.commitText(text,1,null);
        } catch (RuntimeException e) { toast("Ce champ ne permet pas la dictée."); }
    }

    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_SHORT).show(); }
    private void abort() {
        if (current!=null) {
            current.cancel=true;
            current=null;
            ui.removeCallbacks(pulse);
            ui.removeCallbacks(deadline);
            button.setState(0);
        }
        target=null;
    }
    private void hide() {
        abort();
        moving=false;
        if (attached) {
            attached=false;
            button.cancelPendingInputEvents();
            try { windows.removeViewImmediate(button); }
            catch (IllegalArgumentException alreadyRemoved) { /* Service window already revoked. */ }
        }
    }
    @Override public void onInterrupt() { hide(); }
    @Override public boolean onUnbind(Intent intent) {
        disconnect();
        return super.onUnbind(intent);
    }
    private void disconnect() {
        if (connected) {
            connected=false;
            prefs.unregisterOnSharedPreferenceChangeListener(changed);
            getContentResolver().unregisterContentObserver(observer);
            unregisterReceiver(screen);
        }
        hide();
        ui.removeCallbacksAndMessages(null);
    }
    @Override public void onDestroy() {
        disconnect();
        worker.shutdownNow();
        super.onDestroy();
    }
}

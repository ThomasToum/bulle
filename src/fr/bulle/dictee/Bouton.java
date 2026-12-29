package fr.bulle.dictee;

import android.content.Context;
import android.view.View;
import android.graphics.*;

final class Bouton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    int state, level;
    Bouton(Context context) {
        super(context);
        setClickable(true);
        setLongClickable(true);
        setState(0);
        setOutlineProvider(new android.view.ViewOutlineProvider(){
            public void getOutline(View view, Outline o) { o.setOval(0,0,getWidth(),getHeight()); }
        });
        setElevation(5 * getResources().getDisplayMetrics().density);
    }
    void setState(int value) {
        state = value;
        setContentDescription(value==0 ? "Dicter en français" : value==1 ?
                "Arrêter et écrire. Appui long pour annuler" : "Transcription. Appui long pour annuler");
        invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth()/56f, getHeight()/56f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(state==0 ? 0xff006956 : state==1 ? 0xffb93140 : 0xff16312e);
        c.drawCircle(28,28,27,p);
        p.setColor(Color.WHITE);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.7f);
        c.drawCircle(28,28,26,p);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.6f);
        if (state==0) {
            c.drawRoundRect(23,14,33,31,5,5,p);
            c.drawArc(18,16,38,36,0,180,false,p);
            c.drawLine(28,36,28,41,p);
            c.drawLine(24,41,32,41,p);
        } else if (state==1) {
            float r = 13 + Math.min(level/180f,8);
            p.setColor(0x99ffffff);
            c.drawCircle(28,28,r,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawRoundRect(21,21,35,35,2,2,p);
        } else {
            c.drawArc(17,17,39,39,(android.os.SystemClock.uptimeMillis()%900)*0.4f,240,false,p);
            postInvalidateOnAnimation();
        }
    }
}
